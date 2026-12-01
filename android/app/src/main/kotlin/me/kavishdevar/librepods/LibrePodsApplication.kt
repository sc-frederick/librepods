package me.kavishdevar.librepods

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.os.ParcelUuid
import android.os.StrictMode
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.room3.Room
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kavishdevar.librepods.billing.BillingManager
import me.kavishdevar.librepods.billing.BillingProviderFactory
import me.kavishdevar.librepods.core.bluetooth.MacAddress
import me.kavishdevar.librepods.core.devices.AppleDevice
import me.kavishdevar.librepods.core.devices.AppleState
import me.kavishdevar.librepods.core.devices.ConnectionState
import me.kavishdevar.librepods.core.devices.Device
import me.kavishdevar.librepods.core.utils.GestureFeedback
import me.kavishdevar.librepods.database.LibrePodsDatabase
import me.kavishdevar.librepods.presentation.overlays.IslandWindow
import me.kavishdevar.librepods.presentation.overlays.ProximityCardWindow
import me.kavishdevar.librepods.repository.AppDataRepository
import me.kavishdevar.librepods.repository.AppleRepository
import me.kavishdevar.librepods.repository.HeartRateRepository
import me.kavishdevar.librepods.repository.RecordingRepository
import me.kavishdevar.librepods.repository.WidgetConfigRepository
import me.kavishdevar.librepods.services.LibrePodsAccessibilityService
import me.kavishdevar.librepods.utils.DemoDevice
import me.kavishdevar.librepods.utils.XposedServiceHolder
import me.kavishdevar.librepods.utils.XposedState

class LibrePodsApplication: Application(), XposedServiceHelper.OnServiceListener, DefaultLifecycleObserver {
    val database: LibrePodsDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            LibrePodsDatabase::class.java,
            "librepods.db"
        ).build()
    }

    private val hasExistingDatabase by lazy {
        getDatabasePath("librepods.db").exists()
    }

    val appleRepository by lazy { AppleRepository(database.appleDao()) }
    val appDataRepository by lazy {
        AppDataRepository(
            settingsDaoProvider = { database.appSettingsDao() },
            stateDaoProvider = { database.appStateDao() },
            skipInitialLoad = !hasExistingDatabase,
        )
    }
    val widgetConfigRepository by lazy { WidgetConfigRepository(database.widgetConfigDao()) }

    val recordingRepository by lazy { RecordingRepository(applicationContext) }
    val heartRateRepository by lazy { HeartRateRepository(database.heartRateDao()) }

    val healthConnectClient: HealthConnectClient? by lazy {
        val status = HealthConnectClient.getSdkStatus(this)
        if (status == HealthConnectClient.SDK_AVAILABLE) {
            HealthConnectClient.getOrCreate(this)
        } else {
            null
        }
    }

    lateinit var islandWindow: IslandWindow
        private set

    lateinit var proximityCardWindow: ProximityCardWindow
        private set

    internal val devicesFlow = MutableStateFlow<Map<MacAddress, Device<*, *, *>>>(emptyMap())
    val devices: StateFlow<Map<MacAddress, Device<*, *, *>>> = devicesFlow.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @SuppressLint("MissingPermission")
    private suspend fun preloadBondedDevices() {
        if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        val bluetoothAdapter = getSystemService(BluetoothManager::class.java)?.adapter ?: return
        val aacpUuid = ParcelUuid.fromString("74ec2172-0bad-4d01-8f77-997b2be0722a")
        val isConnectedMethod = runCatching {
            BluetoothDevice::class.java.getMethod("isConnected").apply { isAccessible = true }
        }.getOrNull()

        val loaded = linkedMapOf<MacAddress, Device<*, *, *>>()
        val bonded = runCatching { bluetoothAdapter.bondedDevices }.getOrNull().orEmpty()
        for (bluetoothDevice in bonded) {
            if (bluetoothDevice.uuids?.contains(aacpUuid) == true) {
                val connectNow = runCatching {
                    isConnectedMethod?.invoke(bluetoothDevice) as? Boolean
                }.getOrNull() ?: false
                val device = AppleDevice(
                    context = applicationContext,
                    bluetoothAdapter = bluetoothAdapter,
                    bluetoothDevice = bluetoothDevice,
                    currentState = if (connectNow) ConnectionState.AVAILABLE else ConnectionState.DISCONNECTED
                )
                appleRepository.load(device.macAddress)?.let { entity ->
                    val cache = entity.cache
                    device.loadInitialState(
                        state = AppleState().copy(
                            capabilities = cache.capabilities,
                            magicKeys = cache.magicKeys,
                            controlStates = cache.controlStates,
                        ),
                        settings = entity.settings,
                        metadata = entity.metadata,
                    )
                }
                loaded[device.macAddress] = device
            }
        }

        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        if (DemoDevice.isEnabled(prefs)) {
            val demo = DemoDevice.create(applicationContext, bluetoothAdapter)
            loaded[demo.macAddress] = demo
        }

        if (loaded.isNotEmpty()) {
            devicesFlow.update { existing -> loaded + existing }
        }
    }

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            // Log main-thread disk, network and slow calls so UI hangs show up in logcat
            // under the StrictMode tag. Debug builds only.
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build()
            )
        }

        System.loadLibrary("hiddenapi")

        XposedServiceHelper.registerListener(this)

        if (hasExistingDatabase) {
            runBlocking {
                val preloadJob = launch(Dispatchers.IO) { preloadBondedDevices() }
                // Creating the repository starts its reads on IO. SoundPool needs no device
                // or settings state and keeps its callbacks on the main looper.
                val repository = appDataRepository
                GestureFeedback.init(this@LibrePodsApplication)
                repository.awaitInitialized()
                preloadJob.join()
            }
        } else {
            GestureFeedback.init(this)
        }

        islandWindow = IslandWindow(applicationContext, appDataRepository.settings.value)
        proximityCardWindow = ProximityCardWindow(applicationContext, appDataRepository.settings.value)

        scope.launch {
            LibrePodsAccessibilityService.instance.collect {
                Log.d("LibrePodsApplication", "LibrePodsAccessibilityService instance: $it")
                islandWindow.updateContext(it?: applicationContext)
                proximityCardWindow.updateContext(it?: applicationContext)
            }
        }

        scope.launch {
            appDataRepository.settings.collect {
                islandWindow.updateSettings(it)
                proximityCardWindow.updateSettings(it)
            }
        }

        BillingManager.provider = BillingProviderFactory.create(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        super<Application>.onCreate()

    }

    override fun onResume(owner: LifecycleOwner) {
        BillingManager.provider.queryPurchases()
        XposedState.isAvailable = XposedServiceHolder.service != null
        XposedState.bluetoothScopeEnabled = XposedServiceHolder.service?.scope?.contains("com.google.android.bluetooth") == true || XposedServiceHolder.service?.scope?.contains("com.android.bluetooth") == true
    }

    override fun onServiceBind(service: XposedService) {
        XposedServiceHolder.service = service
        XposedState.isAvailable = true
        XposedState.bluetoothScopeEnabled = XposedServiceHolder.service?.scope?.contains("com.google.android.bluetooth") == true || XposedServiceHolder.service?.scope?.contains("com.android.bluetooth") == true
    }

    override fun onServiceDied(p0: XposedService) {
        XposedServiceHolder.service = null
        XposedState.isAvailable = false
    }
}
