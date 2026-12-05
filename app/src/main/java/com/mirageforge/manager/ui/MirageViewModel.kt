package com.mirageforge.manager.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mirageforge.manager.data.AppPreferences
import com.mirageforge.manager.data.MirageCloudService
import com.mirageforge.manager.data.MirageRepository
import com.mirageforge.manager.data.OtaReleaseInfo
import com.mirageforge.manager.data.UiPreferences
import com.mirageforge.manager.domain.AppRoute
import com.mirageforge.manager.domain.AutoSpoofConfig
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.domain.FlightEvent
import com.mirageforge.manager.domain.FlightSession
import com.mirageforge.manager.domain.HostDeviceInfo
import com.mirageforge.manager.domain.InstalledAppInfo
import com.mirageforge.manager.domain.IpcStatus
import com.mirageforge.manager.domain.RuntimeStatusEntry
import com.mirageforge.manager.domain.SelfCheckResult
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MirageUiState(
    val isLoading: Boolean = true,
    val prefs: UiPreferences = UiPreferences(),
    val ipcStatus: IpcStatus = IpcStatus(),
    val hostInfo: HostDeviceInfo = HostDeviceInfo(),
    val templates: Map<String, DeviceTemplate> = emptyMap(),
    val appRoutes: Map<String, AppRoute> = emptyMap(),
    val autoSpoof: AutoSpoofConfig = AutoSpoofConfig(),
    val runtimeStatus: Map<String, RuntimeStatusEntry> = emptyMap(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val sessions: List<FlightSession> = emptyList(),
    val liveLogs: List<FlightEvent> = emptyList(),
    val isStreaming: Boolean = false,
    val streamChannel: String = "IDLE",
    val includeNoise: Boolean = false,
    val logPkgFilter: String = "",
    val selfCheck: SelfCheckResult? = null,
    val isSelfChecking: Boolean = false,
    val backupPreview: String = "",
    val hubLoading: Boolean = false,
    val hubOnline: Boolean = false,
    val hubSource: String = "",
    val hubError: String = "",
    val hubTemplates: List<DeviceTemplate> = emptyList(),
    val otaChecking: Boolean = false,
    val otaInfo: OtaReleaseInfo? = null,
    val otaError: String = ""
) {
    val templateList: List<DeviceTemplate>
        get() = templates.values.sortedBy { it.name.lowercase() }
}

class MirageViewModel(
    private val repo: MirageRepository,
    private val appPrefs: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(MirageUiState(prefs = appPrefs.state.value, hostInfo = repo.loadLocalHostDeviceInfo()))
    val uiState: StateFlow<MirageUiState> = _uiState.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val crashGuard = CoroutineExceptionHandler { _, throwable ->
        _toast.tryEmit("操作异常已拦截：${throwable.message ?: throwable.javaClass.simpleName}")
    }

    companion object {
        private const val MAX_LIVE_LOG_BUFFER = 400
    }

    init {
        observeStreams()
        bootstrap()
    }

    private fun observeStreams() {
        viewModelScope.launch(crashGuard) {
            appPrefs.state.collect { p ->
                _uiState.update { it.copy(prefs = p) }
            }
        }
        viewModelScope.launch(crashGuard) {
            repo.ipcStatus.collect { st ->
                _uiState.update { it.copy(ipcStatus = st) }
            }
        }
        viewModelScope.launch(crashGuard) {
            repo.isStreaming.collect { streaming ->
                _uiState.update { it.copy(isStreaming = streaming) }
            }
        }
        viewModelScope.launch(crashGuard) {
            repo.streamChannel.collect { ch ->
                _uiState.update { it.copy(streamChannel = ch) }
            }
        }
        viewModelScope.launch(crashGuard) {
            repo.liveEvents.collect { ev ->
                _uiState.update { state ->
                    val next = (listOf(ev) + state.liveLogs).take(MAX_LIVE_LOG_BUFFER)
                    state.copy(liveLogs = next)
                }
            }
        }
    }

    fun updatePrefs(transform: (UiPreferences) -> UiPreferences) {
        appPrefs.update(transform)
    }

    fun syncEnginePolicyToAllRoutes() {
        viewModelScope.launch(crashGuard) {
            val prefs = _uiState.value.prefs
            val routes = _uiState.value.appRoutes
            if (routes.isEmpty()) {
                emitToast("暂无已配置应用可同步")
                return@launch
            }
            var ok = 0
            for ((pkg, route) in routes) {
                val updated = route.copy(
                    propMode = prefs.defaultPropMode,
                    cowProp = route.build && prefs.defaultPropMode == "cow",
                    mountNs = prefs.defaultMountNs
                )
                if (repo.saveRoute(pkg, updated).isSuccess) ok++
            }
            emitToast("已同步默认引擎策略至 $ok / ${routes.size} 款应用")
            refreshCoreState()
        }
    }

    fun syncOnlineHub(customUrl: String? = null) {
        viewModelScope.launch(crashGuard) {
            val targetUrl = if (customUrl != null) {
                appPrefs.update { it.copy(customHubUrl = customUrl.trim()) }
                customUrl.trim()
            } else {
                _uiState.value.prefs.customHubUrl
            }
            _uiState.update { it.copy(hubLoading = true, hubError = "") }
            val res = MirageCloudService.fetchOnlineHub(targetUrl)
            _uiState.update {
                it.copy(
                    hubLoading = false,
                    hubOnline = res.online,
                    hubSource = res.source,
                    hubError = res.error,
                    hubTemplates = res.templates
                )
            }
        }
    }

    fun encodeShareCode(template: DeviceTemplate): String =
        MirageCloudService.encodeShareCode(template)

    fun decodeShareCode(input: String, onReady: (DeviceTemplate) -> Unit) {
        val res = MirageCloudService.decodeShareCode(input)
        val parsed = res.getOrNull()
        if (parsed != null) {
            onReady(parsed)
            emitToast("分享码解析成功，可继续分类微调")
        } else {
            emitToast("解析失败：请检查 mf:// 分享码或 JSON 格式")
        }
    }

    fun checkOtaUpdate() {
        viewModelScope.launch(crashGuard) {
            _uiState.update { it.copy(otaChecking = true, otaError = "") }
            val res = MirageCloudService.checkOtaUpdate()
            val info = res.getOrNull()
            if (info != null) {
                _uiState.update { it.copy(otaChecking = false, otaInfo = info, otaError = "") }
                emitToast("云端最新版本：${info.version} (code ${info.versionCode})")
            } else {
                val msg = res.exceptionOrNull()?.message ?: "检查更新失败"
                _uiState.update { it.copy(otaChecking = false, otaError = msg) }
                emitToast("检查更新失败：$msg")
            }
        }
    }

    fun bootstrap() {
        viewModelScope.launch(crashGuard) {
            _uiState.update { it.copy(isLoading = true) }
            repo.connect()
            refreshAll()
        }
    }

    fun refreshAll() {
        viewModelScope.launch(crashGuard) {
            _uiState.update { it.copy(isLoading = true) }
            val stateDeferred = async { repo.loadState() }
            val hostDeferred = async { repo.loadHostDeviceInfo() }
            val appsDeferred = async { repo.loadInstalledApps() }
            val flightDeferred = async {
                repo.loadFlightData(
                    pkgFilter = _uiState.value.logPkgFilter,
                    includeNoise = _uiState.value.includeNoise,
                    limit = 150
                )
            }

            repo.refreshIpcStatus()
            val stateRes = stateDeferred.await()
            val hostRes = hostDeferred.await()
            val apps = appsDeferred.await()
            val flightRes = flightDeferred.await()

            _uiState.update { cur ->
                val snap = stateRes.getOrNull()
                val flight = flightRes.getOrNull()
                cur.copy(
                    isLoading = false,
                    hostInfo = hostRes.getOrElse { cur.hostInfo },
                    templates = snap?.templates ?: cur.templates,
                    appRoutes = snap?.appRoutes ?: cur.appRoutes,
                    autoSpoof = snap?.autoSpoof ?: cur.autoSpoof,
                    runtimeStatus = snap?.runtimeStatus ?: cur.runtimeStatus,
                    installedApps = apps,
                    sessions = flight?.sessions ?: cur.sessions,
                    liveLogs = flight?.events ?: cur.liveLogs
                )
            }
            if (stateRes.isFailure) {
                emitToast("同步状态失败：${stateRes.exceptionOrNull()?.message ?: "未知错误"}")
            }
        }
    }

    fun startDaemon() {
        viewModelScope.launch(crashGuard) {
            val res = repo.startDaemon()
            if (res.isSuccess) {
                emitToast("正在拉起 Rust 守护进程...")
                delay(800)
                repo.refreshIpcStatus()
                refreshAll()
            } else {
                emitToast("启动守护失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun reloadDaemon() {
        viewModelScope.launch(crashGuard) {
            val res = repo.reloadDaemonConfig()
            if (res.isSuccess) {
                emitToast("已触发守护进程配置热重载")
                refreshAll()
            } else {
                emitToast("重载失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun saveRoute(pkg: String, route: AppRoute) {
        viewModelScope.launch(crashGuard) {
            val res = repo.saveRoute(pkg, route)
            if (res.isSuccess) {
                if (_uiState.value.prefs.autoRestartOnSave) {
                    repo.forceStopApp(pkg)
                    emitToast("已保存并重启 $pkg")
                } else {
                    emitToast("已保存 $pkg 伪装配置")
                }
                refreshCoreState()
            } else {
                emitToast("保存失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun removeRoute(pkg: String) {
        viewModelScope.launch(crashGuard) {
            val res = repo.removeRoute(pkg)
            if (res.isSuccess) {
                if (_uiState.value.prefs.autoRestartOnSave) {
                    repo.forceStopApp(pkg)
                }
                emitToast("已恢复原生环境：$pkg")
                refreshCoreState()
            } else {
                emitToast("移除失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun forceStopApp(pkg: String) {
        viewModelScope.launch(crashGuard) {
            val res = repo.forceStopApp(pkg)
            if (res.isSuccess) {
                emitToast("已强制停止 $pkg，下次冷启动立即生效")
            } else {
                emitToast("重启应用失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun batchApplyTemplate(pkgs: Set<String>, templateId: String) {
        viewModelScope.launch(crashGuard) {
            val prefs = _uiState.value.prefs
            val existing = _uiState.value.appRoutes
            var ok = 0
            for (pkg in pkgs) {
                val base = existing[pkg] ?: AppRoute(
                    tplId = templateId,
                    propMode = prefs.defaultPropMode,
                    mountNs = prefs.defaultMountNs
                )
                if (repo.saveRoute(pkg, base.copy(tplId = templateId)).isSuccess) ok++
            }
            emitToast("批量绑定完成：$ok / ${pkgs.size}")
            refreshCoreState()
        }
    }

    fun batchRemoveRoutes(pkgs: Set<String>) {
        viewModelScope.launch(crashGuard) {
            var ok = 0
            for (pkg in pkgs) {
                if (repo.removeRoute(pkg).isSuccess) ok++
            }
            emitToast("已批量还原原生环境：$ok 款")
            refreshCoreState()
        }
    }

    fun saveTemplate(template: DeviceTemplate) {
        viewModelScope.launch(crashGuard) {
            val res = repo.saveTemplate(template)
            if (res.isSuccess) {
                emitToast("模板「${template.name}」已保存并零延迟编译")
                refreshCoreState()
            } else {
                emitToast("模板保存失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch(crashGuard) {
            val res = repo.deleteTemplate(templateId)
            if (res.isSuccess) {
                emitToast("已删除模板 $templateId")
                refreshCoreState()
            } else {
                emitToast("删除失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun cloneHostTemplate(onReady: (DeviceTemplate) -> Unit) {
        viewModelScope.launch(crashGuard) {
            val res = repo.cloneHostAsTemplate()
            val tpl = res.getOrNull()
            if (tpl != null) {
                onReady(tpl)
                emitToast("已克隆本机硬件拓扑，请按分类微调并保存")
            } else {
                emitToast("本机克隆失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun parseBuildProp(rawProp: String, onReady: (DeviceTemplate) -> Unit) {
        viewModelScope.launch(crashGuard) {
            val res = repo.parseBuildProp(rawProp)
            val tpl = res.getOrNull()
            if (tpl != null) {
                onReady(tpl)
                emitToast("属性炼金解析完成")
            } else {
                emitToast("解析失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun saveAutoSpoof(config: AutoSpoofConfig) {
        viewModelScope.launch(crashGuard) {
            val res = repo.saveAutoSpoof(config)
            if (res.isSuccess) {
                _uiState.update { it.copy(autoSpoof = config) }
                emitToast("新应用自动托管配置已更新")
            } else {
                emitToast("更新失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun toggleNoiseFilter(includeNoise: Boolean) {
        _uiState.update { it.copy(includeNoise = includeNoise) }
        refreshRadar()
        if (_uiState.value.isStreaming) {
            viewModelScope.launch(crashGuard) {
                repo.setLogStreamActive(true, _uiState.value.logPkgFilter, includeNoise)
            }
        }
    }

    fun refreshRadar() {
        viewModelScope.launch(crashGuard) {
            val res = repo.loadFlightData(_uiState.value.logPkgFilter, _uiState.value.includeNoise, 200)
            res.getOrNull()?.let { data ->
                _uiState.update { it.copy(sessions = data.sessions, liveLogs = data.events) }
            }
        }
    }

    fun toggleLiveStream() {
        viewModelScope.launch(crashGuard) {
            val next = !_uiState.value.isStreaming
            repo.setLogStreamActive(next, _uiState.value.logPkgFilter, _uiState.value.includeNoise)
            emitToast(if (next) "已接入 AIDL 实时探针流" else "已暂停实时探针流")
        }
    }

    fun clearLogs() {
        viewModelScope.launch(crashGuard) {
            val res = repo.clearFlightLogs()
            if (res.isSuccess) {
                _uiState.update { it.copy(sessions = emptyList(), liveLogs = emptyList()) }
                emitToast("幻境探针与飞行记录已清空")
            } else {
                emitToast("清空失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun captureHighValueProp(propKey: String, templateId: String, value: String) {
        viewModelScope.launch(crashGuard) {
            val res = repo.capturePropToTemplate(propKey, templateId, value)
            if (res.isSuccess) {
                emitToast("已将 $propKey 捕获入库")
                refreshCoreState()
            } else {
                emitToast("捕获入库失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun exportDiagnosticBundle() {
        viewModelScope.launch(crashGuard) {
            val res = repo.exportDiagnosticBundle()
            val out = res.getOrNull()
            if (out != null) {
                emitToast("诊断包已导出：${out.take(60)}")
            } else {
                emitToast("导出诊断包失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun runSelfCheck() {
        viewModelScope.launch(crashGuard) {
            _uiState.update { it.copy(isSelfChecking = true) }
            val res = repo.runSelfCheck()
            _uiState.update { cur ->
                cur.copy(
                    isSelfChecking = false,
                    selfCheck = res.getOrElse { cur.selfCheck }
                )
            }
            if (res.isFailure) {
                emitToast("红队自检失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun exportBackup() {
        viewModelScope.launch(crashGuard) {
            val res = repo.exportBackupJson()
            val raw = res.getOrNull()
            if (raw != null) {
                _uiState.update { it.copy(backupPreview = raw) }
                emitToast("已生成全量配置备份快照")
            } else {
                emitToast("导出失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun restoreBackup(rawJson: String) {
        viewModelScope.launch(crashGuard) {
            val res = repo.restoreBackupJson(rawJson)
            if (res.isSuccess) {
                emitToast("全量配置已还原")
                refreshAll()
            } else {
                emitToast("还原失败：${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun showToast(msg: String) = emitToast(msg)

    private fun refreshCoreState() {
        viewModelScope.launch(crashGuard) {
            val snap = repo.loadState().getOrNull() ?: return@launch
            _uiState.update { cur ->
                cur.copy(
                    templates = snap.templates,
                    appRoutes = snap.appRoutes,
                    autoSpoof = snap.autoSpoof,
                    runtimeStatus = snap.runtimeStatus
                )
            }
        }
    }

    private fun emitToast(msg: String) {
        _toast.tryEmit(msg)
    }

    class Factory(
        private val repo: MirageRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MirageViewModel(repo, prefs) as T
        }
    }
}
