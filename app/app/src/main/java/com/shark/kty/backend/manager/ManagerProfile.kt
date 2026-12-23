package com.shark.kty.backend.manager

data class ManagerProfile(
    val id: ManagerId,
    val family: ManagerFamily,
    val displayName: String,
    val packageName: String,
    val legacyToken: String,
    val moduleName: String = "kernelsu",
    val ksudNames: List<String> = listOf(
        "libksud.so",
        "libksud_lib.so",
        "libksud64.so",
        "libksu.so",
    ),
    val userSelectable: Boolean = true,
)

object ManagerCatalog {
    val profiles: List<ManagerProfile> = listOf(
        ManagerProfile(
            id = ManagerId("ksu"),
            family = ManagerFamily.KSU,
            displayName = "KernelSU",
            packageName = "me.weishu.kernelsu",
            legacyToken = "kernelsu",
        ),
        ManagerProfile(
            id = ManagerId("ksu.fina"),
            family = ManagerFamily.KSU,
            displayName = "FinaSU",
            packageName = "me.yuki.fina",
            legacyToken = "finasu",
        ),
        ManagerProfile(
            id = ManagerId("ksu.next"),
            family = ManagerFamily.KSU,
            displayName = "KernelSU Next",
            packageName = "com.rifsxd.ksunext",
            legacyToken = "next",
        ),
        ManagerProfile(
            id = ManagerId("ksu.baka"),
            family = ManagerFamily.KSU,
            displayName = "BakaSU",
            packageName = "com.resukisu.resukisu",
            legacyToken = "bakasu",
        ),
        ManagerProfile(
            id = ManagerId("ksu.sukisu"),
            family = ManagerFamily.KSU,
            displayName = "SukiSU Ultra",
            packageName = "com.sukisu.ultra",
            legacyToken = "sukisu",
        ),
        ManagerProfile(
            id = ManagerId("ksu.yuki"),
            family = ManagerFamily.KSU,
            displayName = "YukiSU",
            packageName = "org.rouyashiki.yukisu",
            legacyToken = "yukisu",
        ),
        ManagerProfile(
            id = ManagerId("ksu.sukisu_nova"),
            family = ManagerFamily.KSU,
            displayName = "SukiSU Nova",
            packageName = "com.sukisu.nova",
            legacyToken = "sukisu_nova",
        ),
    )

    fun byId(id: String): ManagerProfile? = profiles.firstOrNull { it.id.value == id }
    fun selectable(): List<ManagerProfile> = profiles.filter { it.userSelectable }
}
