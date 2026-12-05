package com.mirageforge.manager.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.system.Os
import java.io.File
import kotlin.math.ceil
import com.mirageforge.manager.domain.AppRoute
import com.mirageforge.manager.domain.AutoSpoofConfig
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.domain.FlightEvent
import com.mirageforge.manager.domain.FlightSession
import com.mirageforge.manager.domain.HostDeviceInfo
import com.mirageforge.manager.domain.InstalledAppInfo
import com.mirageforge.manager.domain.IpcStatus
import com.mirageforge.manager.domain.LogQueryResult
import com.mirageforge.manager.domain.MirageJson
import com.mirageforge.manager.domain.SelfCheckResult
import com.mirageforge.manager.domain.StateSnapshot
import com.mirageforge.manager.ipc.MirageIpcClient
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import com.mirageforge.manager.domain.RuntimeStatusEntry
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

/**
 * Single source of truth for MirageForge state, templates, routes,
 * Flight Recorder sessions, Red-Team self-check, diagnostic bundles, and backup/restore.
 */
class MirageRepository(
    private val appContext: Context,
    private val ipc: MirageIpcClient
) {
    private val json = MirageJson.codec

    val ipcStatus: StateFlow<IpcStatus> = ipc.status
    val liveEvents: SharedFlow<FlightEvent> = ipc.liveEvents
    val isStreaming: StateFlow<Boolean> = ipc.isStreaming
    val streamChannel: StateFlow<String> = ipc.streamChannel

    suspend fun connect(): Boolean = ipc.connect()
    suspend fun refreshIpcStatus(): IpcStatus = ipc.refreshStatus()

    suspend fun loadState(): Result<StateSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            // Tier 1: Direct UDS RPC via AIDL RootService
            val rpcResp = ipc.rpc("state.get", "{}")
            if (rpcResp.ok && rpcResp.result != null) {
                runCatching {
                    return@runCatching json.decodeFromJsonElement(StateSnapshot.serializer(), rpcResp.result)
                }
            }
            // Tier 2: CLI `state` command
            val rawCli = ipc.execCli(listOf("state")).trim()
            if (rawCli.startsWith("{") && !rawCli.contains("\"ok\":false")) {
                runCatching {
                    return@runCatching json.decodeFromString(StateSnapshot.serializer(), rawCli)
                }
            }
            // Tier 3: Direct root disk read fallback (/data/adb/mirage_forge/*.json) so configs are NEVER missed
            val configText = readRootFile("/data/adb/mirage_forge/config.json")
            val autoSpoofText = readRootFile("/data/adb/mirage_forge/auto_spoof.json")
            val runtimeText = readRootFile("/data/adb/mirage_forge/runtime_status.json")
            if (configText.isNotBlank()) {
                val base = json.decodeFromString(StateSnapshot.serializer(), configText)
                val auto = autoSpoofText.takeIf { it.isNotBlank() }?.let {
                    runCatching { json.decodeFromString(AutoSpoofConfig.serializer(), it) }.getOrNull()
                } ?: base.autoSpoof
                val rt = runtimeText.takeIf { it.isNotBlank() }?.let {
                    runCatching {
                        json.decodeFromString(
                            MapSerializer(String.serializer(), RuntimeStatusEntry.serializer()),
                            it
                        )
                    }.getOrNull()
                } ?: base.runtimeStatus
                return@runCatching base.copy(autoSpoof = auto, runtimeStatus = rt)
            }
            throw IllegalStateException(
                rawCli.takeIf { it.isNotBlank() } ?: "无法读取 MirageForge 配置，请检查模块安装与 Root 授权"
            )
        }
    }

    /**
     * Reads device model, Android version, kernel version, SoC, CPU cores, RAM, and ABI
     * directly using standard non-root Android APIs (zero Root / IPC needed!).
     */
    fun loadLocalHostDeviceInfo(): HostDeviceInfo {
        val uname = runCatching { Os.uname() }.getOrNull()
        val kernelRelease = uname?.release?.trim().orEmpty().ifBlank {
            runCatching { File("/proc/version").readText().trim().substringBefore(" (") }.getOrDefault("")
        }
        val arch = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { uname?.machine.orEmpty() }
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                .joinToString(" ")
        } else {
            ""
        }
        val cpuHardware = readCpuHardwareFromProc().ifBlank { Build.HARDWARE.orEmpty() }
        val cores = Runtime.getRuntime().availableProcessors()
        val ramGb = runCatching {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            if (mi.totalMem > 0L) ceil(mi.totalMem / (1024.0 * 1024.0 * 1024.0)).toInt() else 0
        }.getOrDefault(0)

        val marketName = readSystemProp(
            "ro.product.marketname",
            "ro.product.vendor.marketname",
            "ro.oppo.market.name",
            "ro.vivo.market.name",
            "ro.config.marketing_name"
        )

        return HostDeviceInfo(
            model = Build.MODEL.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            marketName = marketName,
            device = Build.DEVICE.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT.toString(),
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty(),
            kernelRelease = kernelRelease,
            arch = arch,
            socModel = socModel.ifBlank { readSystemProp("ro.soc.model", "ro.board.platform") },
            cpuHardware = cpuHardware,
            cpuCores = cores,
            ramGb = ramGb
        )
    }

    /**
     * Only probes Root Manager & Zygisk implementation (the ONLY fields that actually need Root).
     */
    suspend fun loadHostDeviceInfo(): Result<HostDeviceInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val local = loadLocalHostDeviceInfo()
            val probeCmd = listOf(
                "RM=\"\"; RV=\"\"",
                "if command -v ksud >/dev/null 2>&1; then RM=\"KernelSU\"; RV=\$(ksud -V 2>/dev/null | head -n1); " +
                    "elif command -v apd >/dev/null 2>&1; then RM=\"APatch\"; RV=\$(apd -V 2>/dev/null | head -n1); " +
                    "elif command -v magisk >/dev/null 2>&1; then RM=\"Magisk\"; RV=\$(magisk -v 2>/dev/null | head -n1); fi",
                "ZI=\"\"; ZV=\"\"",
                "for p in /data/adb/modules/rezygisk/module.prop /data/adb/modules/zygisksu/module.prop /data/adb/modules/neozygisk/module.prop; do " +
                    "if [ -f \"\$p\" ]; then ZI=\$(grep '^name=' \"\$p\" | head -n1 | cut -d= -f2-); " +
                    "ZV=\$(grep '^version=' \"\$p\" | head -n1 | cut -d= -f2-); break; fi; done",
                "printf '%s|%s|%s|%s\n' \"\$RM\" \"\$RV\" \"\$ZI\" \"\$ZV\""
            ).joinToString("\n")
            val out = runCatching { Shell.cmd(probeCmd).exec().out.firstOrNull().orEmpty() }.getOrDefault("")
            val parts = out.split("|")
            local.copy(
                rootManager = parts.getOrNull(0).orEmpty().trim(),
                rootVersion = parts.getOrNull(1).orEmpty().trim(),
                zygiskImpl = parts.getOrNull(2).orEmpty().trim(),
                zygiskVersion = parts.getOrNull(3).orEmpty().trim()
            )
        }
    }

    private fun readRootFile(path: String): String {
        return runCatching {
            val res = Shell.cmd("cat '$path' 2>/dev/null").exec()
            if (res.isSuccess) res.out.joinToString("\n").trim() else ""
        }.getOrDefault("")
    }

    private fun readCpuHardwareFromProc(): String {
        return runCatching {
            File("/proc/cpuinfo").useLines { lines ->
                lines.firstOrNull {
                    it.startsWith("Hardware", ignoreCase = true) || it.startsWith("model name", ignoreCase = true)
                }?.substringAfter(":")?.trim().orEmpty()
            }
        }.getOrDefault("")
    }

    private fun readSystemProp(vararg keys: String): String {
        return runCatching {
            val sp = Class.forName("android.os.SystemProperties")
            val get = sp.getMethod("get", String::class.java, String::class.java)
            for (k in keys) {
                val v = (get.invoke(null, k, "") as? String)?.trim().orEmpty()
                if (v.isNotEmpty()) return@runCatching v
            }
            ""
        }.getOrDefault("")
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val pkgs = try {
            pm.getInstalledPackages(PackageManager.GET_META_DATA)
        } catch (_: Throwable) {
            emptyList()
        }
        pkgs.mapNotNull { pi ->
            val ai = pi.applicationInfo ?: return@mapNotNull null
            val label = try {
                pm.getApplicationLabel(ai).toString()
            } catch (_: Throwable) {
                pi.packageName
            }
            val isSys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            InstalledAppInfo(
                pkg = pi.packageName,
                label = label,
                isSystem = isSys,
                versionName = pi.versionName.orEmpty()
            )
        }.sortedWith(compareBy<InstalledAppInfo> { it.isSystem }.thenBy { it.label.lowercase() })
    }

    suspend fun saveRoute(pkg: String, route: AppRoute): Result<Unit> = runCatching {
        val normalized = route.copy(
            cowProp = route.build && route.propMode == "cow",
            vfs = route.cpu || route.mem || route.vfsNodes
        )
        val params = buildJsonObject {
            put("pkg", pkg)
            put("route", json.encodeToJsonElement(AppRoute.serializer(), normalized))
        }.toString()
        val rpcResp = ipc.rpc("route.set", params)
        if (rpcResp.ok) return@runCatching

        val args = mutableListOf(
            "route", "set", pkg, normalized.tplId,
            "--build", if (normalized.build) "1" else "0",
            "--prop-mode", normalized.propMode,
            "--cow-prop", if (normalized.cowProp) "1" else "0",
            "--gl", if (normalized.gl) "1" else "0",
            "--cpu", if (normalized.cpu) "1" else "0",
            "--mem", if (normalized.mem) "1" else "0",
            "--vfs-nodes", if (normalized.vfsNodes) "1" else "0",
            "--mount-ns", if (normalized.mountNs) "1" else "0",
            "--hdr", if (normalized.hdrSpoof) "1" else "0",
            "--probe", if (normalized.probe) "1" else "0",
            "--sdk", if (normalized.sdkSpoof) "1" else "0",
            "--fps", normalized.refreshRate.toString(),
            "--process-policy", normalized.processPolicy
        )
        if (normalized.processRules.isNotEmpty()) {
            args.add("--process-rules")
            args.add(normalized.processRules.joinToString(","))
        }
        val raw = ipc.execCli(args)
        ensureCliOk(raw)
    }

    suspend fun removeRoute(pkg: String): Result<Unit> = runCatching {
        val params = buildJsonObject { put("pkg", pkg) }.toString()
        val rpcResp = ipc.rpc("route.remove", params)
        if (rpcResp.ok) return@runCatching

        val raw = ipc.execCli(listOf("route", "remove", pkg))
        ensureCliOk(raw)
    }

    suspend fun forceStopApp(pkg: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val safe = pkg.replace("'", "")
            val res = Shell.cmd("am force-stop '$safe'").exec()
            if (!res.isSuccess) {
                throw IllegalStateException(res.err.joinToString("\n").ifBlank { "force-stop 失败" })
            }
        }
    }

    suspend fun saveTemplate(template: DeviceTemplate): Result<Unit> = runCatching {
        val params = buildJsonObject {
            put("template", json.encodeToJsonElement(DeviceTemplate.serializer(), template))
        }.toString()
        val rpcResp = ipc.rpc("template.set", params)
        if (rpcResp.ok) return@runCatching

        val body = json.encodeToString(DeviceTemplate.serializer(), template)
        val raw = ipc.execCli(listOf("template", "set-stdin"), stdinData = body)
        ensureCliOk(raw)
    }

    suspend fun deleteTemplate(templateId: String): Result<Unit> = runCatching {
        val params = buildJsonObject { put("id", templateId) }.toString()
        val rpcResp = ipc.rpc("template.delete", params)
        if (rpcResp.ok) return@runCatching

        val raw = ipc.execCli(listOf("template", "delete", templateId))
        ensureCliOk(raw)
    }

    suspend fun cloneHostAsTemplate(): Result<DeviceTemplate> = runCatching {
        val raw = ipc.execCli(listOf("clone-host"))
        json.decodeFromString(DeviceTemplate.serializer(), raw)
    }

    suspend fun parseBuildProp(propText: String): Result<DeviceTemplate> = runCatching {
        val raw = ipc.execCli(listOf("parse-prop", "-"), stdinData = propText)
        json.decodeFromString(DeviceTemplate.serializer(), raw)
    }

    suspend fun saveAutoSpoof(config: AutoSpoofConfig): Result<Unit> = runCatching {
        val params = buildJsonObject {
            put("autoSpoof", json.encodeToJsonElement(AutoSpoofConfig.serializer(), config))
        }.toString()
        val rpcResp = ipc.rpc("auto_spoof.set", params)
        if (rpcResp.ok) return@runCatching

        val body = json.encodeToString(AutoSpoofConfig.serializer(), config)
        val raw = ipc.execCli(listOf("auto-spoof", "set-stdin"), stdinData = body)
        ensureCliOk(raw)
    }

    suspend fun loadFlightData(
        pkgFilter: String = "",
        includeNoise: Boolean = false,
        limit: Int = 150
    ): Result<LogQueryResult> = runCatching {
        val params = buildJsonObject {
            if (pkgFilter.isNotBlank()) put("pkg", pkgFilter)
            put("includeNoise", includeNoise)
            put("limit", limit)
        }.toString()
        val rpcResp = ipc.rpc("log.query", params)
        if (rpcResp.ok && rpcResp.result != null) {
            return@runCatching json.decodeFromJsonElement(LogQueryResult.serializer(), rpcResp.result)
        }
        val sessionArgs = mutableListOf("probe", "sessions")
        if (pkgFilter.isNotBlank()) {
            sessionArgs.add("--pkg")
            sessionArgs.add(pkgFilter)
        }
        if (includeNoise) sessionArgs.add("--include-noise")
        val rawSessions = ipc.execCli(sessionArgs)
        val sessions = runCatching {
            json.decodeFromString(ListSerializer(FlightSession.serializer()), rawSessions)
        }.getOrDefault(emptyList())

        val logArgs = mutableListOf("logs", "--json", "--limit", limit.toString())
        if (pkgFilter.isNotBlank()) {
            logArgs.add("--pkg")
            logArgs.add(pkgFilter)
        }
        if (includeNoise) logArgs.add("--include-noise")
        val rawLogs = ipc.execCli(logArgs)
        val events = rawLogs.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("{") && it.endsWith("}") }
            .mapNotNull { line ->
                runCatching { json.decodeFromString(FlightEvent.serializer(), line) }.getOrNull()
            }
            .toList()
        LogQueryResult(sessions = sessions, events = events)
    }

    suspend fun clearFlightLogs(): Result<Unit> = runCatching {
        val rpcResp = ipc.rpc("log.clear", "{}")
        if (rpcResp.ok) return@runCatching
        val raw = ipc.execCli(listOf("probe", "clear"))
        ensureCliOk(raw)
    }

    suspend fun capturePropToTemplate(propKey: String, templateId: String, value: String): Result<Unit> = runCatching {
        val raw = ipc.execCli(listOf("probe", "capture", propKey, templateId, value))
        ensureCliOk(raw)
    }

    suspend fun exportDiagnosticBundle(): Result<String> = runCatching {
        ipc.execCli(listOf("probe", "bundle")).trim()
    }

    suspend fun runSelfCheck(): Result<SelfCheckResult> = runCatching {
        val raw = ipc.execCli(listOf("self-check"))
        json.decodeFromString(SelfCheckResult.serializer(), raw)
    }

    suspend fun exportBackupJson(): Result<String> = runCatching {
        val rpcResp = ipc.rpc("backup.export", "{}")
        if (rpcResp.ok && rpcResp.result != null) {
            return@runCatching rpcResp.result.toString()
        }
        ipc.execCli(listOf("backup", "export"))
    }

    suspend fun restoreBackupJson(backupJson: String): Result<Unit> = runCatching {
        val elem = json.parseToJsonElement(backupJson)
        val params = buildJsonObject { put("bundle", elem) }.toString()
        val rpcResp = ipc.rpc("backup.restore", params)
        if (rpcResp.ok) return@runCatching
        val raw = ipc.execCli(listOf("backup", "restore-stdin"), stdinData = backupJson)
        ensureCliOk(raw)
    }

    suspend fun reloadDaemonConfig(): Result<Unit> = runCatching {
        val rpcResp = ipc.rpc("config.reload", "{}")
        if (rpcResp.ok) return@runCatching
        val raw = ipc.execCli(listOf("init"))
        ensureCliOk(raw)
    }

    suspend fun startDaemon(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val res = Shell.cmd(
                "nohup /data/adb/modules/mirage_forge/bin/mirageforge_cli daemon >/dev/null 2>&1 &"
            ).exec()
            if (!res.isSuccess) {
                throw IllegalStateException("拉起守护进程失败")
            }
        }
    }

    suspend fun setLogStreamActive(active: Boolean, pkgFilter: String = "", includeNoise: Boolean = false) {
        ipc.setLogStreamActive(active, pkgFilter, includeNoise)
    }

    private fun ensureCliOk(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val elem: JsonElement = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return
        val obj = elem as? JsonObject ?: return
        val okVal = (obj["ok"] as? JsonPrimitive)?.content
        if (okVal == "false") {
            val err = (obj["error"] as? JsonPrimitive)?.content ?: "操作失败"
            throw IllegalStateException(err)
        }
    }
}
