package io.github.owner.ocaps.core.overlay.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes strictly offline device events (Wi-Fi, Bluetooth headphones + battery, ringer mode,
 * Do Not Disturb, airplane mode, USB device, and optional phone call state) and emits concise
 * event pulses into [IslandStateMachine] according to user feature toggles.
 */
@Singleton
class SystemEventsMonitor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val stateMachine: IslandStateMachine,
        private val settingsRepository: OverlaySettingsRepository,
    ) : FeatureMonitor {
        private var registered = false
        private var networkCallbackRegistered = false
        private var lastRingerMode: Int? = null
        private var lastDndActive: Boolean? = null
        private var wifiInitialized = false

        private val networkCallback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (!wifiInitialized) {
                        wifiInitialized = true
                        return
                    }
                    if (!settingsRepository.settings.value.features.eventWifi) return
                    emitSystemEvent(
                        id = "sys_wifi",
                        title = "Wi-Fi Connected",
                        subtitle = "Wireless network active",
                        icon = ActionIconKey.WIFI,
                        color = 0xFF38BDF8L,
                    )
                }

                override fun onLost(network: Network) {
                    if (!wifiInitialized) return
                    if (!settingsRepository.settings.value.features.eventWifi) return
                    emitSystemEvent(
                        id = "sys_wifi",
                        title = "Wi-Fi Disconnected",
                        subtitle = "No wireless connection",
                        icon = ActionIconKey.WIFI,
                        color = 0xFF94A3B8L,
                    )
                }
            }

        private val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    ctx: Context?,
                    intent: Intent?,
                ) {
                    val action = intent?.action ?: return
                    when (action) {
                        AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerChanged()
                        NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> handleDndChanged()
                        Intent.ACTION_AIRPLANE_MODE_CHANGED -> handleAirplaneChanged(intent)
                        BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetoothChanged(intent, connected = true)
                        BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetoothChanged(intent, connected = false)
                        UsbManager.ACTION_USB_DEVICE_ATTACHED -> handleUsbChanged(connected = true)
                        UsbManager.ACTION_USB_DEVICE_DETACHED -> handleUsbChanged(connected = false)
                        TelephonyManager.ACTION_PHONE_STATE_CHANGED -> handleCallStateChanged(intent)
                    }
                }
            }

        override fun start() {
            if (!registered) {
                lastRingerMode = context.getSystemService(AudioManager::class.java)?.ringerMode
                lastDndActive = isDndActive()
                val filter =
                    IntentFilter().apply {
                        addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                        addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
                        addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                        addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                        addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                        addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                        addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
                        addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
                    }
                ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
                registered = true
            }
            registerWifiCallback()
        }

        override fun stop() {
            if (registered) {
                runCatching { context.unregisterReceiver(receiver) }
                registered = false
            }
            if (networkCallbackRegistered) {
                runCatching {
                    context
                        .getSystemService(
                            ConnectivityManager::class.java,
                        )?.unregisterNetworkCallback(networkCallback)
                }
                networkCallbackRegistered = false
                wifiInitialized = false
            }
        }

        private fun registerWifiCallback() {
            if (networkCallbackRegistered) return
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
            val request =
                NetworkRequest
                    .Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .build()
            runCatching {
                cm.registerNetworkCallback(request, networkCallback)
                networkCallbackRegistered = true
            }
        }

        private fun handleRingerChanged() {
            val mode = context.getSystemService(AudioManager::class.java)?.ringerMode ?: return
            if (lastRingerMode == mode) return
            lastRingerMode = mode
            if (!settingsRepository.settings.value.features.eventRinger) return
            val (title, icon, color) =
                when (mode) {
                    AudioManager.RINGER_MODE_SILENT -> Triple("Silent", ActionIconKey.VOLUME_OFF, 0xFFEF4444L)
                    AudioManager.RINGER_MODE_VIBRATE -> Triple("Vibrate", ActionIconKey.VOLUME_OFF, 0xFFF59E0BL)
                    else -> Triple("Ring", ActionIconKey.VOLUME_UP, 0xFF22C55EL)
                }
            emitSystemEvent(
                id = "sys_ringer",
                title = title,
                subtitle = "Sound profile changed",
                icon = icon,
                color = color,
                shake = true,
            )
        }

        private fun handleDndChanged() {
            val dnd = isDndActive()
            if (lastDndActive == dnd) return
            lastDndActive = dnd
            if (!settingsRepository.settings.value.features.eventDnd) return
            emitSystemEvent(
                id = "sys_dnd",
                title = if (dnd) "Do Not Disturb" else "DND Off",
                subtitle = if (dnd) "Interruptions silenced" else "Notifications resumed",
                icon = ActionIconKey.DND,
                color = 0xFF818CF8L,
            )
        }

        private fun handleAirplaneChanged(intent: Intent) {
            if (!settingsRepository.settings.value.features.eventAirplane) return
            val enabled =
                intent.getBooleanExtra("state", false) ||
                    Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
            emitSystemEvent(
                id = "sys_airplane",
                title = if (enabled) "Airplane Mode On" else "Airplane Mode Off",
                subtitle = if (enabled) "Radios disabled" else "Radios reconnecting",
                icon = ActionIconKey.AIRPLANE,
                color = 0xFFF97316L,
            )
        }

        @SuppressLint("MissingPermission")
        private fun handleBluetoothChanged(
            intent: Intent,
            connected: Boolean,
        ) {
            if (!settingsRepository.settings.value.features.eventBluetooth) return
            val device =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
            val canReadName =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                    PackageManager.PERMISSION_GRANTED
            val deviceName =
                if (canReadName) {
                    runCatching { device?.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
                } else {
                    "Bluetooth Device"
                }
            val batteryLevel = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
            val badge = if (connected && batteryLevel in 0..100) "$batteryLevel%" else null
            emitSystemEvent(
                id = "sys_bluetooth",
                title = deviceName,
                subtitle = if (connected) "Connected" else "Disconnected",
                badge = badge,
                icon = ActionIconKey.BLUETOOTH,
                color = if (connected) 0xFF3B82F6L else 0xFF94A3B8L,
            )
        }

        private fun handleUsbChanged(connected: Boolean) {
            if (!settingsRepository.settings.value.features.eventUsb) return
            emitSystemEvent(
                id = "sys_usb",
                title = if (connected) "USB Connected" else "USB Disconnected",
                subtitle = if (connected) "External accessory ready" else "Accessory removed",
                icon = ActionIconKey.USB,
                color = 0xFF14B8A6L,
            )
        }

        private fun handleCallStateChanged(intent: Intent) {
            if (!settingsRepository.settings.value.features.callsCard) return
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
            when (state) {
                TelephonyManager.EXTRA_STATE_RINGING -> {
                    stateMachine.submit(
                        IslandEvent(
                            id = CALL_EVENT_ID,
                            type = IslandEventType.CALL,
                            ttlMs = null,
                            payload =
                                IslandPayload.Call(
                                    callerName = "Incoming Call",
                                    isIncoming = true,
                                    subtitle = "Tap to open dialer",
                                ),
                            actions =
                                listOf(
                                    IslandAction(
                                        IslandStateMachine.ACTION_DISMISS,
                                        "Dismiss",
                                        ActionIconKey.PHONE_END,
                                    ),
                                ),
                        ),
                    )
                }

                TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                    stateMachine.submit(
                        IslandEvent(
                            id = CALL_EVENT_ID,
                            type = IslandEventType.CALL,
                            ttlMs = null,
                            payload =
                                IslandPayload.Call(
                                    callerName = "Active Call",
                                    isIncoming = false,
                                    subtitle = "In progress",
                                    badgeText = "LIVE",
                                ),
                            actions =
                                listOf(
                                    IslandAction(
                                        IslandStateMachine.ACTION_DISMISS,
                                        "Hide",
                                        ActionIconKey.DISMISS,
                                    ),
                                ),
                        ),
                    )
                }

                TelephonyManager.EXTRA_STATE_IDLE -> stateMachine.remove(CALL_EVENT_ID)
            }
        }

        private fun emitSystemEvent(
            id: String,
            title: String,
            subtitle: String,
            icon: ActionIconKey,
            color: Long,
            badge: String? = null,
            shake: Boolean = false,
        ) {
            stateMachine.submit(
                IslandEvent(
                    id = id,
                    type = IslandEventType.SYSTEM_EVENT,
                    ttlMs = SYSTEM_EVENT_TTL_MS,
                    payload =
                        IslandPayload.SystemNotice(
                            title = title,
                            subtitle = subtitle,
                            badgeText = badge,
                            iconKey = icon,
                            accentColorArgb = color,
                            shakeCapsule = shake,
                        ),
                ),
            )
        }

        private fun isDndActive(): Boolean {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return false
            return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }

        companion object {
            const val CALL_EVENT_ID = "active_phone_call"
            private const val SYSTEM_EVENT_TTL_MS = 3_200L
        }
    }
