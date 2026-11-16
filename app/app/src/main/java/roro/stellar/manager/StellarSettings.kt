package roro.stellar.manager

import android.content.Context
import android.content.SharedPreferences

/** Minimal settings surface used by the ported pairing service. */
object StellarSettings {
    const val TCPIP_PORT = "tcpip_port"
    const val TCPIP_PORT_ENABLED = "tcpip_port_enabled"

    lateinit var appContext: Context

    fun getPreferences(): SharedPreferences =
        appContext.getSharedPreferences("stellar_compat", Context.MODE_PRIVATE)
}
