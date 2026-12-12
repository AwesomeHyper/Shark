# W61258 持久写链移植（目标 <1s）

## 已验证
- gdf8d34 profile 由 kernel_b.elf 生成（BTF+IKCONFIG），符号全 VERIFIED，
  KCFI 0xb87c5ccb/0x76675260、cred 站点 0x19b1fc、结构尺寸全对；
  存档 cve-2026-99491/tools/realcred/pd2505-gdf8d34-cve99491-profile.json
- 参考引擎在 vivo 的 tracefs oracle/self-cell bootstrap 不成立，整链不可照搬
- 当前 W61258 安全版 6.46s；写原语 12×~400ms 是瓶颈

## 关键设计：持久 pad 链（不需要 uinput，也避开 spray 异步释放）
- 常驻 anchor A：input_buf（内联，data@86）承载 H/P/D 假结构，可随时 UHID_INPUT2 重写
- 首次 UAF：touch/pad 对（等 wacom 绑定就绪）→ 销毁 touch → spray 假 input_dev：
  evbit=EV_SW、swbit=SW_MUTE、grab=A+86+512(H)、vals=A+86+2400(E)、num=1、max=2
- pad 的 MUTE 上报 → input_pass_values → handle_events(input_handle_events_default)
  → handler->event=input_inject_event(D=A+86+800) → 把 E 处预填的 8B 写到 D->vals
- 之后每次写：UHID_INPUT2 重写 A 的 H/P/D（换 target/etype/ecode/evalue）+ 再报 pad
  → 两三个 syscall，无 spray/无固定 sleep；实测重喷 0~7ms，此路径预期 ~1ms
- 零值写：etype=EV_SYN(0) 且 D->evbit|=1<<0；开关字：etype=EV_SW(5),code=14,value=0

## 6.12 常量（gdf8d34）
UHID_DATA_OFF=86；C_OFF_H/P/D/E=512/640/800/2400；waitq_self=4472；
input_dev: evbit@0x28 swbit@0xc8 grab@0x1e8 event@0x1e0 event_lock@0x1f0
hlist@0x5c0 num@0x5e0 max@0x5e4 vals@0x5e8 inhibited@0x610 absinfo@0x148 size=1592；
handle: dev@24 handler@32 events@40；handler.event@8；
sym_ihe=0xffffffc080d38f54、sym_inject=0xffffffc080d34298（+slide）

## 2026-12-12 实施纪录（W61258_CHAIN=1，源码未提交）
- 6.12 input.c 语义实测校准：append 即写；flush 仅当 num_vals>=2 才 pass；
  max_vals=4 时第 2 次 append 触发（append sync 记录 + pass [E,SW,SYNC]）
- pad 报告值语义（gdf8d34 实测）：{0x02,0x02} → SW_MUTE=0；{0x02,0x00} → 1；
  MUTE=bit0（value=1 才翻转 is_touch_on），TOUCHONOFF=bit1；{0x02,0x03} 会双 append，禁用
- anchor 识别：wacom 输入设备 phys 为空、device/name 在部分 boot 被 SELinux 拒读，
  /dev/input 节点名与 ueventd 清理竞态；最终用 evdev 内容判定（发一次 serial
  报告，谁的节点吐 MSC_SERIAL 就是 anchor），彻底摆脱 sysfs 与节点名
- spray 必须按 CPU 绑核分批（同直写路径），否则打不中被释放的 kmem-2k 槽
- push 后必须 sha256 校验再执行（曾被重启截断的损坏二进制引发后续异象）
- V2（max=2/单报告 pass）与 V3（vals 直指目标 append）探针均通过：
  grab→events→inject→D→absinfo 4B 写链成立；待验：完整两报告 ring 自检
- 所有写最终 = ch_store4（4B 任意值，prime 0x5a5a5a5a 规避 defuzz）的组合；
  syn=1→8B 零（st、gates、uid…），syn=0→{05 00 0e 00 00 00 00 00}（mls、euid、caps）

## 2026-12-12 崩溃机理定位（dmesg 实证）
- 崩溃不是 kernel panic，是“SystemUI/init 故障 → 用户态重启”：
  自检把 selinux_state.initialized 清 0 后，init/binder 的 SID 转换进入
  "called before initial load_policy" 全失败（getpeercon EINVAL）→ 系统自重启
  **修复**：链的“下马”改单笔 4B store 0x100 = {enforcing=0, checkreqprot=0,
  initialized=1}，initialized 永不清零（ch_permissive_off）
- 处女 boot（vendor 守护/看门狗活着）上，链的 arm 后会随即重启；但同一二进制
  在“已经做过直写运行的脏 boot”（vr 已清、gates 已清零）上整链跑通（step=mls-post,
  1635ms 流程）。直写路径在处女 boot 上全程无碰撞 → 守护对链的特定行为有反应，
  对照实验进行中（SKIPGATES 保留 gates 活体 + root agent 的 kmsg 抓取）
- 现场取证手段：dmesg_restrict=0 的 boot 上 permissive 后 shell 可 `dmesg -w`；
  或直写拿到 root agent 后 agent `cat /dev/kmsg` 到 res 文件、宿主 tail 流式取
  （pstore/last_kmsg 在这台机器上不可用）

## 2026-12-12 里程碑：全链处女 boot 稳定通过（1502ms，原直写 6396ms）
- 顺序定型：**vr_clear 必须先用直写清看门狗**，之后链才能 arm（处女 boot 上
  "活看门狗+链 arm 后链写"会触发整机重启；vr 直写先行后两次处女 boot 全绿）
- 自检/下马：selinux_state 用单笔 4B store 0x100（enforcing=0/initialized=1），
  initialized 永不清零；try_permissive 链路径 = ch_permissive_off 惰性 arm
- gate 清零后 agent peek 校验 + 5 轮阶梯重试（raw×2 → primed → 直写兜底）；
  gate 高位半字 defuzz 会按 (old+0)/2 收敛（e9→f5→fb→fe），primed 轮可清
- 处女 boot 时序：leak 37 / vr 449（直写）/ calib+arm 300 / perm 0 / mls 7 /
  trace 97 / creds 152 / patch 1ms（链）/ gatescan 233 / gate+peek 104 / 总 1502ms
- 调试开关：W61258_STEPS（fsync 步进）、W61258_SKIPGATES、W61258_NOVR、
  W61258_CHAIN_V2/V3/V6/V7 探针、W61258_CHAIN_NODISARM

## 2026-12-12 目标达成：FinaSU v2.0.2 全链加载（处女 boot 2/2）
- 流程：链越狱 → agent root → gates 清零（peek 校验阶梯重试）→ 从 me.yuki.fina
  APK 提取 libksud/libkernelsu → loadksu → `/proc/modules: kernelsu ... Live`
- KO 侧确认：`matched: 1, trusted: 1` → `manager pkg: me.yuki.fina` →
  `Crowning manager: me.yuki.fina(uid=10367)`；`su -c id` = uid=0 u:r:ksu:s0
- 时序（处女 boot）：run26 1822ms / run27 2142ms（差异为 gate[2] 半个字的
  defuzz 阶梯重试轮数；peek 收敛到 0）；vr 直写 ~445ms 仍是最大头
- 设备全程存活，无重启

## 2026-12-12 第二轮压缩（默认开启：NOCHAIN/NOPAIR 反向开关）
- 直写原语 pair 阶段改事件驱动（等 056A:1101/1102 新设备目录出现+20ms，
  替代 90+90ms 固定 pump；**不读 driver 链接**——enforcing boot 上会被 SELinux 拒）
- **spray 阶段不能等设备计数**：worker 在 settle 窗口内摊开分配才能覆盖
  input_dev 释放点；等全部出现反而全 miss（run29/35 实证）。恢复固定 settle
  （W61258_FP_SETTLE_MS，默认 150）
- creds 的 usleep(150ms) 改共享内存轮询 npairs>0（实测 3-5ms）；trace 自检
  60→30ms；gatescan 轮询 20→5ms
- gate 阶梯定为 raw 链写 → 直写（原子 8B，无 defuzz）→ 直写重试；
  **primed 轮已删**——垃圾 fuzz 下会把 gate 高位涂成 defuzz 中间值（run34）
- 实测（处女 boot，FinaSU）：earlyperm 450-658ms，module_live 1.4-1.7s，
  sepolicy 收尾后 1.7-1.9s（总时长随 boot 波动：gatescan 260-315ms、
  sepolicy 340-470ms、vr 250-350ms）
- 剩余候选：agent gatescan 批读（~-150ms）、sepolicy 绕 ksud 直发 KSU ioctl
  （~-300ms，需验证 driver 权限）、vr 持 evdev 观察释放（引擎 evdev-close-watch，~-100ms）

## 2026-12-12: KSU 晚载后全网断（packet/unlabeled 拒绌）

症状：越狱完成后所有出站包被 SELinux 拒绝（QQ 发不出消息、Shark 联网失败），dmesg 刷
`avc: denied { send/recv } ... tcontext=u:object_r:unlabeled:s0 tclass=packet`；重载策略前
一切正常，重启（KSU 消失）即恢复。

根因：ksud 的 `sepolicy patch` 每次都会重载策略，重载后原厂策略里让
`<domain> -> unlabeled : packet { send recv }` 放行的规则丢失；内核 6.12
`selinux_ip_postroute` 在 netpeer 模式下对这些流做 avc 检查，主体是 socket 域、客体是
`unlabeled`，缺失 allow 即全量丢包（`selinux_secmark_enabled()` 由 policycap
`always_check_network` 或 secmark 引用计数控制，现场两者皆 0，说明是 vivo 内核侧恒查
+ 策略缺 allow）。

修法（已进 sepolicy 静态段，随 permissive 域并行下发）：
```
ksud sepolicy patch 'allow domain unlabeled packet send'
ksud sepolicy patch 'allow domain unlabeled packet recv'
ksud sepolicy patch 'allow kernel unlabeled packet send'
ksud sepolicy patch 'allow kernel unlabeled packet recv'
```
注意 ksud 的规则语法是 `allow <src> <tgt> <class> <perm>`（class 独立 token，无冒号），
一个语句只吃一个 perm（`send recv` 连写会被静默丢第二个）；`kernel` 不在 `domain`
属性里需单列。

验证（全新 boot、无 KSU、App 路径）：链路 module_live=1 后 `dmesg | grep tclass=packet`
计 0，ping IP/DNS 全通，su 正常。

runner .so 迭代不再全量 Gradle：`shark-work/tools/fastlane_so.py`
（zip -0 换库 + zipalign + apksigner 用发布密钥重签，证书 sha256 与 binding pin 一致）。
