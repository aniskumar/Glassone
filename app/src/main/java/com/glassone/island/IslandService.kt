package com.glassone.island

import android.app.*
import android.bluetooth.BluetoothDevice
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.*
import androidx.savedstate.*
import com.glassone.ui.theme.GlassOneTheme

/**
 * Overlay host (TYPE_APPLICATION_OVERLAY) for the island. Works over the home screen and third-party apps.
 * Android limit: normal apps cannot draw above the secure system lock screen; the island appears there
 * only on OEMs that allow overlays on keyguard, and in this app's own lock-screen editor/preview.
 */
class IslandService : Service(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lc = LifecycleRegistry(this)
    private val ssc = SavedStateRegistryController.create(this)
    private val vms = ViewModelStore()
    override val lifecycle: Lifecycle get() = lc
    override val savedStateRegistry: SavedStateRegistry get() = ssc.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = vms

    private var view: ComposeView? = null
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    val pct = getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    IslandState.put(IslandItem("charging", packageName, Kind.CHARGING, "Charging", "$pct%", progress = pct / 100f))
                }
                Intent.ACTION_POWER_DISCONNECTED -> IslandState.remove("charging")
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val name = runCatching { i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)?.name }.getOrNull() ?: "Bluetooth device"
                    IslandState.put(IslandItem("bt", packageName, Kind.BLUETOOTH, name, "Connected"))
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> IslandState.remove("bt")
            }
        }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ssc.performAttach(); ssc.performRestore(null)
        running = true
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("island", "Dynamic Island", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "island").setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("Dynamic Island is running").build()
        startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        registerReceiver(rx, IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED); addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }, Context.RECEIVER_EXPORTED)

        val v = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@IslandService)
            setViewTreeSavedStateRegistryOwner(this@IslandService)
            setViewTreeViewModelStoreOwner(this@IslandService)
            setContent { GlassOneTheme(surface = false) { IslandPill() } }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = (6 * resources.displayMetrics.density).toInt() }
        try { wm.addView(v, lp); view = v; lc.currentState = Lifecycle.State.RESUMED }
        catch (e: Exception) { stopSelf() }   // overlay permission missing
    }

    override fun onDestroy() {
        running = false
        runCatching { unregisterReceiver(rx) }
        view?.let { runCatching { wm.removeView(it) } }
        lc.currentState = Lifecycle.State.DESTROYED
        vms.clear()
        super.onDestroy()
    }
    companion object { @Volatile var running = false }
}
