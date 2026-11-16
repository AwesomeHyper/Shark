package com.shark.kty

import android.content.Context
import java.io.File

/**
 * OPPO/ColorOS only: at every unlock its accessibility controller disables
 * sideloaded apps unless they sit in a cloud whitelist that lives in
 * com.oplus.romupdate's RUS DB. OTA refreshes replace that XML, so add our
 * package back when it goes missing.
 */
object OplusA11yHeal {
    private const val DB = "/data/user_de/0/com.oplus.romupdate/databases/rom_update.db"

    /* Used only if the whitelist XML lost its switch tag entirely: turn the
     * auto-off policy itself off rather than leaving accessibility doomed. */
    private const val SWITCH_OFF_XML =
        "<filter-conf><version>2026111600</version><isOpen>1</isOpen>" +
            "<filter-name>safe_accessibility_turn_off_whitelist</filter-name>" +
            "<accessibility_turn_off_switch>0</accessibility_turn_off_switch></filter-conf>"

    /** Returns true when a repair was performed (caller re-enables the service). */
    fun ensure(context: Context, log: (String) -> Unit): Boolean {
        if (!JailbreakCore.isOplusDevice()) return false
        if (PrivService.pick() == null) return false
        if (runCatching {
                PrivService.newProcess(
                    arrayOf("sh", "-c", "su -c 'grep -a -q com.shark.kty $DB'"),
                    env(), "/"
                ).waitFor() == 0
            }.getOrDefault(false)
        ) {
            return false
        }
        log("whitelist missing, repairing")
        val healed = repair(context, log)
        log("repair result=$healed")
        return healed
    }

    private fun repair(context: Context, log: (String) -> Unit): Boolean = runCatching {
        val script = File(context.filesDir, "a11y_heal.sh")
        val tmp = "/data/local/tmp/shark_a11y_rus.xml"
        script.writeText(
            """
            #!/system/bin/sh
            ROW="filterName='safe_accessibility_turn_off_whitelist'"
            TMP="$tmp"
            content query --uri content://com.oplus.romupdate.provider.db/update_list \
                --projection xml --where "${'$'}ROW" 2>/dev/null \
                | sed '1s/^Row: [0-9]* xml=//' > "${'$'}TMP"
            if ! grep -q com.shark.kty "${'$'}TMP"; then
                awk '{print} /<\/accessibility_turn_off_switch>/{print "    <accessibility_turn_off_skip_package>com.shark.kty</accessibility_turn_off_skip_package>"}' \
                    "${'$'}TMP" > "${'$'}TMP.new"
                if grep -q com.shark.kty "${'$'}TMP.new"; then
                    content update --uri content://com.oplus.romupdate.provider.db/update_list \
                        --bind "xml:s:${'$'}(cat ${'$'}TMP.new)" --where "${'$'}ROW" >/dev/null 2>&1
                else
                    content update --uri content://com.oplus.romupdate.provider.db/update_list \
                        --bind "xml:s:$SWITCH_OFF_XML" --where "${'$'}ROW" >/dev/null 2>&1
                fi
            fi
            rm -f "${'$'}TMP" "${'$'}TMP.new"
            content query --uri content://com.oplus.romupdate.provider.db/update_list \
                --projection xml --where "${'$'}ROW" 2>/dev/null \
                | grep -q -e com.shark.kty -e '<accessibility_turn_off_switch>0<'
            """.trimIndent()
        )
        val process = PrivService.newProcess(
            arrayOf("sh", "-c", "su -c 'sh ${script.absolutePath}'"),
            env(), "/"
        )
        val rc = process.waitFor()
        Diag.log(context, "a11y heal rc=$rc")
        rc == 0
    }.onFailure { Diag.log(context, "a11y heal failed: ${it.message}") }.getOrDefault(false)

    private fun env() = arrayOf("PATH=/system/bin:/system/xbin:/data/adb/ksu/bin", "HOME=/")
}
