package app.sajapadaria.manuschat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val p=context.getSharedPreferences("overlay_state",Context.MODE_PRIVATE)
        if(p.getBoolean("enabled",false) && (intent.action==Intent.ACTION_BOOT_COMPLETED || intent.action==Intent.ACTION_MY_PACKAGE_REPLACED)) {
            val i=Intent(context,OverlayService::class.java)
            if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.O) context.startForegroundService(i) else context.startService(i)
        }
    }
}
