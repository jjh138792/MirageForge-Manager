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
    val customProps: String? = null
)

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
    @SerialName("GL_VENDOR") val glVendor: String = "",
    @SerialName("GL_RENDERER") val glRenderer: String = "",
    @SerialName("GL_VERSION") val glVersion: String = "",
    @SerialName("VK_DEVICE_NAME") val vkDeviceName: String = "",
    @SerialName("VK_VENDOR_ID") val vkVendorId: String = "",
    @SerialName("VK_DEVICE_ID") val vkDeviceId: String = "",
    @SerialName("VK_API_VERSION") val vkApiVersion: String = "",
    @SerialName("VK_DRIVER_VERSION") val vkDriverVersion: String = "",
    @SerialName("VK_DRIVER_NAME") val vkDriverName: String = "",
    @SerialName("VK_DRIVER_INFO") val vkDriverInfo: String = "",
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
    val gl: Boolean = true,
    val vfs: Boolean = true,
    val cpu: Boolean = true,
    val mem: Boolean = true,
    val vfsNodes: Boolean = true,
    val probe: Boolean = false,
    val sdkSpoof: Boolean = false,
    val hdrSpoof: Boolean = false,
    val refreshRate: Int = 0,
    val mountNs: Boolean = false,
    val cowProp: Boolean = true,
    val processPolicy: String = "smart", // "smart" | "main_only" | "all" | "custom"
    val processRules: List<String> = emptyList(),
    val overrides: AppOverrides? = null
)

@Serializable
data class AutoSpoofConfig(
    val enabled: Boolean = false,
    val tplId: String = "",
    val build: Boolean = true,
    val propMode: String = "cow",
    val gl: Boolean = true,
    val cpu: Boolean = true,
    val mem: Boolean = true,
    val vfsNodes: Boolean = true,
    val mountNs: Boolean = false,
    val hdrSpoof: Boolean = false,
    val refreshRate: Int = 0,
    val processPolicy: String = "smart",
    val excludePackages: List<String> = emptyList()
)

@Serializable
data class StageResult(
    val stage: Int = 0,
    val name: String = "",
    val status: String = "skip", // "ok" | "warn" | "err" | "skip" | "info"
    val detail: String = "",
    val errno: Int = 0,
    val elapsedUs: Long = 0L
)

@Serializable
data class RuntimeStatusEntry(
    val timestamp: Long = 0L,
    val pid: Int = 0,
    val processName: String = "",
    val sid: String = "",
    val verdict: String = "",
    val propReq: String = "",
    val propEff: String = "",
    val propVerified: Int = 0,
    val propInserted: Int = 0,
    val vfsMounted: Int = 0,
    val vfsRequested: Int = 0,
    val liveNodes: Int = 0,
    val zeroResidence: Boolean = false,
    val elapsedUs: Long = 0L,
    val blockers: List<String> = emptyList(),
    val stages: List<StageResult> = emptyList(),
    val diag: String = ""
)

@Serializable
data class FlightEvent(
    val ts: Long = 0L,
    val sid: String = "",
    val pkg: String = "",
    val process: String = "",
    val pid: Int = 0,
    val stage: Int = 0,
    val status: String = "info",
    val domain: String = "",
    val target: String = "",
    val detail: String = "",
    val errno: Int = 0,
    val elapsedUs: Long = 0L,
    val count: Int = 1,
    val highValue: Boolean = false,
    val noisy: Boolean = false,
    val stack: String = ""
)

@Serializable
data class FlightSession(
    val sid: String = "",
    val pkg: String = "",
    val process: String = "",
    val pid: Int = 0,
    val ts: Long = 0L,
    val verdict: String = "",
    val elapsedUs: Long = 0L,
    val zeroResidence: Boolean = false,
    val blockers: List<String> = emptyList(),
    val stages: List<StageResult> = emptyList(),
    val events: List<FlightEvent> = emptyList(),
    val totalEvents: Int = 0,
    val noisyFolded: Int = 0,
    val highValueCount: Int = 0
)

@Serializable
data class SelfCheckItem(
    val id: String = "",
    val title: String = "",
    val status: String = "pass", // "pass" | "warn" | "fail"
    val detail: String = ""
)

@Serializable
data class SelfCheckResult(
    val score: Int = 0,
    val pass: Int = 0,
    val warn: Int = 0,
    val fail: Int = 0,
    val checks: List<SelfCheckItem> = emptyList()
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
    val id: Long = 0L,
    val ok: Boolean = false,
    val result: JsonElement? = null,
    val error: String? = null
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
    val lastError: String? = null
)
