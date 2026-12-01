package me.kavishdevar.librepods.repository

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.database.app.AppSettingsDao
import me.kavishdevar.librepods.database.app.AppSettingsEntity
import me.kavishdevar.librepods.database.app.AppStateDao
import me.kavishdevar.librepods.database.app.AppStateEntity

class AppDataRepository(
    private val settingsDaoProvider: () -> AppSettingsDao,
    private val stateDaoProvider: () -> AppStateDao,
    skipInitialLoad: Boolean = false,
) {
    private val initialized = CompletableDeferred<Unit>()

    suspend fun awaitInitialized() {
        initialized.await()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private val _settings = MutableStateFlow(AppSettingsEntity())
    val settings: StateFlow<AppSettingsEntity> = _settings.asStateFlow()

    private val _state = MutableStateFlow(AppStateEntity())
    val state: StateFlow<AppStateEntity> = _state.asStateFlow()

    init {
        if (skipInitialLoad) {
            initialized.complete(Unit)
        } else {
            scope.launch {
                _settings.value = settingsDaoProvider().get() ?: AppSettingsEntity()
                _state.value = stateDaoProvider().get() ?: AppStateEntity()
                initialized.complete(Unit)
            }
        }
    }

    fun updateSettings(
        transform: (AppSettingsEntity) -> AppSettingsEntity
    ) {
        val newSettings = transform(_settings.value)

        _settings.value = newSettings

        scope.launch {
            settingsDaoProvider().upsert(newSettings)
        }
    }

    fun updateState(
        transform: (AppStateEntity) -> AppStateEntity
    ) {
        val newState = transform(_state.value)

        _state.value = newState

        scope.launch {
            stateDaoProvider().upsert(newState)
        }
    }

    fun resetAppSettings() {
        updateSettings { AppSettingsEntity() }
    }
}
