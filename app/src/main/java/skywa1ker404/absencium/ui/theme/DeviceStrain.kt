package skywa1ker404.absencium.ui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** True when Android's Battery Saver is on or the phone is running hot, so the app can calm its motion. */
fun isDeviceStrained(power: PowerManager): Boolean {
    if (power.isPowerSaveMode) return true
    return Build.VERSION.SDK_INT >= 29 && power.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
}

/** Follows Battery Saver and the thermal state while the app is shown. Nothing is stored or sent. */
@Composable
fun rememberDeviceStrained(): Boolean {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var strained by remember { mutableStateOf(isDeviceStrained(power)) }
    DisposableEffect(power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { strained = isDeviceStrained(power) }
        }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        val thermal = if (Build.VERSION.SDK_INT >= 29) PowerManager.OnThermalStatusChangedListener { strained = isDeviceStrained(power) } else null
        if (thermal != null && Build.VERSION.SDK_INT >= 29) power.addThermalStatusListener(thermal)
        strained = isDeviceStrained(power)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            if (thermal != null && Build.VERSION.SDK_INT >= 29) power.removeThermalStatusListener(thermal)
        }
    }
    return strained
}
