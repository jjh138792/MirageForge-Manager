package com.mirageforge.manager.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

object MirageJson {
    val codec: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }
}

@Serializable
data class AppOverrides(
    val ramGb: Int? = null,
    val cpuCores: Int? = null,
    val customProps: String = ""
) {
    fun isEmpty(): Boolean = ramGb == null && cpuCores == null && customProps.isBlank()
}

@Serializable
data class DeviceTemplate(
    val id: String = "",
    val name: String = "",
    @SerialName("MODEL") val model: String = "",
    @SerialName("BRAND") val brand: String = "",
    @SerialName("MANUFACTURER") val manufacturer: String = "",
    @SerialName("DEVICE") val device: String = "",
    @SerialName("PRODUCT") val product: String = "",
    @SerialName("BOARD") val board: String = "",
    @SerialName("HARDWARE") val hardware: String = "",
    @SerialName("BOOTLOADER") val bootloader: String = "",
    @SerialName("SOC_MANUFACTURER") val socManufacturer: String = "",
    @SerialName("SOC_MODEL") val socModel: String = "",
    @SerialName("SUPPORTED_ABIS") val supportedAbis: String = "arm64-v8a,armeabi-v7a,armeabi",
    @SerialName("BUILD_ID") val buildId: String = "",
    @SerialName("DISPLAY_ID") val displayId: String = "",
    @SerialName("INCREMENTAL") val incremental: String = "",
    @SerialName("BUILD_HOST") val buildHost: String = "",
    @SerialName("BUILD_USER") val buildUser: String = "",
    @SerialName("BUILD_TIME") val buildTime: String = "",
    @SerialName("RELEASE") val release: String = "",
    @SerialName("SDK_INT") val sdkInt: String = "",
    @SerialName("SECURITY_PATCH") val securityPatch: String = "",
    @SerialName("FINGERPRINT") val fingerprint: String = "",
    // OpenGL ES
    @SerialName("GL_VENDOR") val glVendor: String = "",
    @SerialName("GL_RENDERER") val glRenderer: String = "",
    @SerialName("GL_VERSION") val glVersion: String = "",
    // Vulkan
    @SerialName("VK_DEVICE_NAME") val vkDeviceName: String = "",
    @SerialName("VK_VENDOR_ID") val vkVendorId: String = "",
    @SerialName("VK_DEVICE_ID") val vkDeviceId: String = "",
    @SerialName("VK_API_VERSION") val vkApiVersion: String = "",
    @SerialName("VK_DRIVER_VERSION") val vkDriverVersion: String = "",
    @SerialName("VK_DRIVER_NAME") val vkDriverName: String = "",
    @SerialName("VK_DRIVER_INFO") val vkDriverInfo: String = "",
    // OpenCL 独立计算层（全空 / 0 即透传原生且不挂钩）
    @SerialName("OCL_DEVICE_NAME") val oclDeviceName: String = "",
    @SerialName("OCL_VENDOR") val oclVendor: String = "",
    @SerialName("OCL_PLATFORM_NAME") val oclPlatformName: String = "",
    @SerialName("OCL_VERSION") val oclVersion: String = "",
    @SerialName("OCL_DRIVER_VERSION") val oclDriverVersion: String = "",
    @SerialName("OCL_VENDOR_ID") val oclVendorId: String = "",
    @SerialName("OCL_COMPUTE_UNITS") val oclComputeUnits: Int = 0,
    @SerialName("OCL_MAX_CLOCK_MHZ") val oclMaxClockMhz: Int = 0,
    // Refresh / CPU / Memory / Kernel / Custom
    @SerialName("MAX_REFRESH_RATE") val maxRefreshRate: Int = 120,
    @SerialName("CPU_HARDWARE") val cpuHardware: String = "",
    @SerialName("CPU_CORES") val cpuCores: Int = 8,
    @SerialName("CPU_MAX_FREQ") val cpuMaxFreq: Int = 3200000,
    @SerialName("CPU_CLUSTERS") val cpuClusters: String = "",
    @SerialName("RAM_GB") val ramGb: Int = 16,
    @SerialName("DDR_TYPE") val ddrType: String = "LPDDR5X",
    @SerialName("DDR_VENDOR") val ddrVendor: String = "Samsung",
    @SerialName("SOC_ID") val socId: String = "",
    @SerialName("SOC_MACHINE") val socMachine: String = "",
    @SerialName("KERNEL_RELEASE") val kernelRelease: String = "",
    @SerialName("KERNEL_VERSION") val kernelVersion: String = "",
    @SerialName("CUSTOM_PROPS") val customProps: String = ""
)

@Serializable
data class AppRoute(
    val tplId: String = "",
    val build: Boolean = true,
    val propMode: String = "cow", // "hook" | "cow" | "mount_ns"
    val cowProp: Boolean = true,
    val gl: Boolean = true,
    val gpuMode: String = "safe", // "safe" | "full"
    val vfs: Boolean = true,
    val cpu: Boolean = true,
    val mem: Boolean = true,
    val vfsNodes: Boolean = true,
    val probe: Boolean = false,
    val sdkSpoof: Boolean = false,
    val hdrSpoof: Boolean = false,
    val refreshRate: Int = 0,
    val mountNs: Boolean = false,
    val processScope: String = "smart", // "smart" | "main_only" | "all" | "custom"
    val processRules: String = "",
    val overrides: AppOverrides? = null
)

@Serializable
data class AutoSpoofConfig(
    val enabled: Boolean = false,
    val tplId: String = "",
    val build: Boolean = true,
    val propMode: String = "cow",
    val gl: Boolean = true,
    val gpuMode: String = "safe",
    val cpu: Boolean = true,
    val mem: Boolean = true,
    val vfsNodes: Boolean = true,
    val mountNs: Boolean = false,
    val hdrSpoof: Boolean = false,
    val refreshRate: Int = 0,
    val processScope: String = "smart",
    val excludePackages: List<String> = emptyList()
)

@Serializable
data class RuntimeStatusEntry(
    val timestamp: Long = 0L,
    val pid: Int = 0,
    val propReq: String = "",
    val propEff: String = "",
    val propVerified: Int = 0,
    val propInserted: Int = 0,
    val vfsMounted: Int = 0,
    val vfsRequested: Int = 0,
    val liveNodes: Int = 0,
    val zeroResidence: Boolean = false,
    val diag: String = ""
)

@Serializable
data class FlightStageSummary(
    val phase: String = "",
    val label: String = "",
    val status: String = "pending", // "ok" | "warn" | "err" | "info" | "pending"
    val result: String = "",
    val errno: Int = 0,
    val dtMs: Int = 0,
    val target: String = "",
    val detail: String = ""
)

@Serializable
data class FlightEvent(
    val ts: Long = 0L,
    @SerialName("dt_ms") val dtMsSnake: Int = 0,
    val dtMs: Int = 0,
    val sid: String = "",
    val pid: Int = 0,
    val pkg: String = "",
    val proc: String = "",
    val phase: String = "",
    val level: String = "info",
    val domain: String = "",
    val action: String = "",
    val target: String = "",
    val result: String = "",
    val errno: Int = 0,
    val detail: String = "",
    val stack: String = "",
    val count: Int = 1,
    val noise: Boolean = false,
    val highValue: Boolean = false
) {
    val effectiveDtMs: Int get() = if (dtMs > 0) dtMs else dtMsSnake
}

@Serializable
data class FlightSession(
    val sid: String = "",
    val pkg: String = "",
    val proc: String = "",
    val pid: Int = 0,
    val startedAt: Long = 0L,
    val updatedAt: Long = 0L,
    val totalMs: Int = 0,
    val zeroResidence: Boolean = false,
    val blockers: List<String> = emptyList(),
    val hasWarnings: Boolean = false,
    val hasErrors: Boolean = false,
    val stages: List<FlightStageSummary> = emptyList(),
    val warnings: List<FlightEvent> = emptyList(),
    val unmappedHigh: List<FlightEvent> = emptyList(),
    val unmappedOther: List<FlightEvent> = emptyList(),
    val noiseCount: Int = 0,
    val runtimeEvents: List<FlightEvent> = emptyList()
)

@Serializable
data class AuditProcessEntry(
    val pid: Int = 0,
    val uid: Int = 0,
    val proc: String = "",
    val isMain: Boolean = false,
    val isIsolated: Boolean = false,
    val soMapsCount: Int = 0,
    val anonPropCount: Int = 0,
    val propVmaTotal: Int = 0,
    val propVmaShared: Int = 0,
    val propVmaPrivate: Int = 0,
    val propDirtyKb: Int = 0,
    val procMounts: Int = 0,
    val sysMounts: Int = 0,
    val propMounts: Int = 0
)

@Serializable
data class AuditCheckItem(
    val id: String = "",
    val title: String = "",
    val status: String = "pass", // "pass" | "warn" | "fail" | "info"
    val summary: String = "",
    val detail: String = ""
)

@Serializable
data class AuditReport(
    val pkg: String = "",
    val timestamp: Long = 0L,
    val configured: Boolean = false,
    val tplId: String = "",
    val propMode: String = "",
    val gpuMode: String = "",
    val mountNs: Boolean = false,
    val processScope: String = "",
    val probe: Boolean = false,
    val running: Boolean = false,
    val overall: String = "PASS", // "PASS" | "WARN" | "FAIL"
    val processes: List<AuditProcessEntry> = emptyList(),
    val hostLeakedMounts: Int = 0,
    val stageDirResidue: Int = 0,
    val checks: List<AuditCheckItem> = emptyList(),
    val suggestions: List<String> = emptyList()
)

@Serializable
data class HostDeviceInfo(
    val model: String = "",
    val brand: String = "",
    val marketName: String = "",
    val device: String = "",
    val androidRelease: String = "",
    val sdkInt: String = "",
    val securityPatch: String = "",
    val kernelRelease: String = "",
    val arch: String = "",
    val socModel: String = "",
    val cpuHardware: String = "",
    val cpuCores: Int = 0,
    val cpuMaxFreq: Int = 0,
    val cpuClusters: String = "",
    val gpuRenderer: String = "",
    val ramGb: Int = 0,
    val rootManager: String = "",
    val rootVersion: String = "",
    val zygiskImpl: String = "",
    val zygiskVersion: String = ""
)

@Serializable
data class StateSnapshot(
    val version: String = "",
    val versionCode: Int = 0,
    val templates: Map<String, DeviceTemplate> = emptyMap(),
    val appRoutes: Map<String, AppRoute> = emptyMap(),
    val autoSpoof: AutoSpoofConfig = AutoSpoofConfig(),
    val runtimeStatus: Map<String, RuntimeStatusEntry> = emptyMap()
)

@Serializable
data class LogQueryResult(
    val sessions: List<FlightSession> = emptyList(),
    val events: List<FlightEvent> = emptyList()
)

@Serializable
data class RpcResponse(
    val v: Int = 1,
    val id: Long = 0L,
    val ok: Boolean = false,
    val data: JsonElement? = null,
    val err: String? = null
)

data class InstalledAppInfo(
    val pkg: String,
    val label: String,
    val isSystem: Boolean,
    val versionName: String
)

enum class IpcTransport {
    AIDL_UDS,
    AIDL_CLI,
    SHELL_FALLBACK,
    DISCONNECTED
}

data class IpcStatus(
    val connected: Boolean = false,
    val transport: IpcTransport = IpcTransport.DISCONNECTED,
    val rootServicePid: Int = 0,
    val daemonAlive: Boolean = false,
    val daemonPid: Int = 0,
    val daemonVersion: String = "",
    val lastError: String? = null
)
