package com.mirageforge.manager.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.system.Os
import android.util.Base64
import com.mirageforge.manager.domain.AppRoute
import com.mirageforge.manager.domain.AuditReport
import com.mirageforge.manager.domain.AutoSpoofConfig
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.domain.FlightEvent
import com.mirageforge.manager.domain.FlightSession
import com.mirageforge.manager.domain.HostDeviceInfo
import com.mirageforge.manager.domain.InstalledAppInfo
import com.mirageforge.manager.domain.IpcStatus
import com.mirageforge.manager.domain.LogQueryResult
import com.mirageforge.manager.domain.MirageJson
import com.mirageforge.manager.domain.RuntimeStatusEntry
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.nio.charset.StandardCharsets
import kotlin.math.ceil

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
            val rawCli = ipc.execCli(listOf("state")).trim()
            if (rawCli.startsWith("{") && !rawCli.contains("\"ok\":false")) {
                val parsed = runCatching {
                    json.decodeFromString(StateSnapshot.serializer(), rawCli)
                }.getOrNull()
                if (parsed != null) {
                    val norm = parsed.normalizeTemplateIds()
                    val liveRt = fetchLiveRuntimeStatus()
                    return@runCatching if (liveRt != null) norm.copy(runtimeStatus = liveRt) else norm
                }
            }
            val configText = readRootFile("/data/adb/mirage_forge/config.json")
            val autoSpoofText = readRootFile("/data/adb/mirage_forge/auto_spoof.json")
            val runtimeText = readRootFile("/data/adb/mirage_forge/runtime_status.json")
            if (configText.isNotBlank()) {
                val base = json.decodeFromString(StateSnapshot.serializer(), configText)
                val auto = autoSpoofText.takeIf { it.isNotBlank() }?.let {
                    runCatching { json.decodeFromString(AutoSpoofConfig.serializer(), it) }.getOrNull()
                } ?: base.autoSpoof
                val rt = fetchLiveRuntimeStatus() ?: runtimeText.takeIf { it.isNotBlank() }?.let {
                    runCatching {
                        json.decodeFromString(
                            MapSerializer(String.serializer(), RuntimeStatusEntry.serializer()),
                            it
                        )
                    }.getOrNull()
                } ?: base.runtimeStatus
                return@runCatching base.normalizeTemplateIds().copy(autoSpoof = auto, runtimeStatus = rt)
            }
            throw IllegalStateException(
                rawCli.takeIf { it.isNotBlank() } ?: "无法读取 MirageForge 配置，请检查模块安装与 Root 授权"
            )
        }
    }


    private fun StateSnapshot.normalizeTemplateIds(): StateSnapshot =
        copy(
            templates = templates.mapValues { (key, tpl) ->
                if (tpl.id.isBlank()) tpl.copy(id = key) else tpl
            }
        )

    private suspend fun fetchLiveRuntimeStatus(): Map<String, RuntimeStatusEntry>? {
        val resp = ipc.rpc("status.get", "{}")
        if (resp.ok && resp.data != null) {
            return runCatching {
                json.decodeFromJsonElement(
                    MapSerializer(String.serializer(), RuntimeStatusEntry.serializer()),
                    resp.data
                )
            }.getOrNull()
        }
        return null
    }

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

    suspend fun saveRoute(pkg: String, route: AppRoute, restart: Boolean = false): Result<Unit> = runCatching {
        val normalized = route.copy(
            cowProp = route.build && route.propMode == "cow",
            vfs = route.cpu || route.mem || route.vfsNodes
        )
        val args = mutableListOf(
            "route", "set", pkg, normalized.tplId,
            "--build", if (normalized.build) "1" else "0",
            "--prop-mode", normalized.propMode,
            "--cow-prop", if (normalized.cowProp) "1" else "0",
            "--gl", if (normalized.gl) "1" else "0",
            "--gpu-mode", normalized.gpuMode,
            "--cpu", if (normalized.cpu) "1" else "0",
            "--mem", if (normalized.mem) "1" else "0",
            "--vfs-nodes", if (normalized.vfsNodes) "1" else "0",
            "--mount-ns", if (normalized.mountNs) "1" else "0",
            "--hdr", if (normalized.hdrSpoof) "1" else "0",
            "--probe", if (normalized.probe) "1" else "0",
            "--sdk", if (normalized.sdkSpoof) "1" else "0",
            "--fps", normalized.refreshRate.toString(),
            "--process-scope", normalized.processScope
        )
        if (normalized.processRules.isNotBlank()) {
            args.add("--process-rules-b64")
            args.add(toBase64Url(normalized.processRules))
        }
        val ov = normalized.overrides
        if (ov != null && !ov.isEmpty()) {
            ov.ramGb?.let {
                args.add("--ram-override")
                args.add(it.toString())
            }
            ov.cpuCores?.let {
                args.add("--cores-override")
                args.add(it.toString())
            }
            if (ov.customProps.isNotBlank()) {
                args.add("--custom-props-b64")
                args.add(toBase64Url(ov.customProps))
            }
        }
        if (restart) args.add("--restart")
        val raw = ipc.execCli(args)
        ensureCliOk(raw)
    }

    suspend fun removeRoute(pkg: String, restart: Boolean = false): Result<Unit> = runCatching {
        val args = mutableListOf("route", "remove", pkg)
        if (restart) args.add("--restart")
        val raw = ipc.execCli(args)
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
        val body = json.encodeToString(DeviceTemplate.serializer(), template)
        val raw = ipc.execCli(listOf("template", "set-stdin"), stdinData = body)
        ensureCliOk(raw)
    }

    suspend fun deleteTemplate(templateId: String): Result<Unit> = runCatching {
        val raw = ipc.execCli(listOf("template", "delete", templateId))
        ensureCliOk(raw)
    }

    suspend fun cloneHostAsTemplate(): Result<DeviceTemplate> = runCatching {
        val raw = ipc.execCli(listOf("clone-device"))
        json.decodeFromString(DeviceTemplate.serializer(), raw)
    }

    suspend fun parseBuildProp(propText: String): Result<DeviceTemplate> = runCatching {
        val raw = ipc.execCli(listOf("parse-prop", "-"), stdinData = propText)
        json.decodeFromString(DeviceTemplate.serializer(), raw)
    }

    suspend fun saveAutoSpoof(config: AutoSpoofConfig): Result<Unit> = runCatching {
        val body = json.encodeToString(AutoSpoofConfig.serializer(), config)
        val raw = ipc.execCli(listOf("auto-spoof", "set-stdin"), stdinData = body)
        ensureCliOk(raw)
    }

    suspend fun loadFlightData(
        pkgFilter: String = "",
        limit: Int = 150
    ): Result<LogQueryResult> = runCatching {
        val sessionArgs = mutableListOf("probe", "sessions", "--json", "--limit", "30")
        if (pkgFilter.isNotBlank()) {
            sessionArgs.add("--pkg")
            sessionArgs.add(pkgFilter)
        }
        val rawSessions = ipc.execCli(sessionArgs)
        val sessions = runCatching {
            json.decodeFromString(ListSerializer(FlightSession.serializer()), rawSessions)
        }.getOrDefault(emptyList())

        val params = buildJsonObject {
            put("pkg", pkgFilter)
            put("sid", "")
            put("limit", limit)
        }.toString()
        val rpcResp = ipc.rpc("log.query", params)
        val events = if (rpcResp.ok && rpcResp.data != null) {
            runCatching {
                json.decodeFromJsonElement(ListSerializer(FlightEvent.serializer()), rpcResp.data)
            }.getOrDefault(emptyList())
        } else {
            val logArgs = mutableListOf("daemon", "logs", "--json", "--limit", limit.toString())
            if (pkgFilter.isNotBlank()) {
                logArgs.add("--pkg")
                logArgs.add(pkgFilter)
            }
            val rawLogs = ipc.execCli(logArgs)
            runCatching {
                json.decodeFromString(ListSerializer(FlightEvent.serializer()), rawLogs)
            }.getOrDefault(emptyList())
        }
        LogQueryResult(sessions = sessions, events = events)
    }

    suspend fun clearFlightLogs(): Result<Unit> = runCatching {
        val rpcResp = ipc.rpc("log.clear", "{}")
        if (!rpcResp.ok) {
            ipc.execCli(listOf("daemon", "clear-logs"))
        }
        ipc.execCli(listOf("probe", "clear"))
    }

    suspend fun capturePropToTemplate(pkg: String, propKey: String, value: String): Result<Unit> = runCatching {
        val raw = ipc.execCli(listOf("probe", "capture", pkg, propKey, value))
        ensureCliOk(raw)
    }

    suspend fun exportDiagnosticBundle(): Result<String> = runCatching {
        val outPath = "/sdcard/Download/MirageForge_Diag_${System.currentTimeMillis()}.json"
        val raw = ipc.execCli(listOf("probe", "bundle", outPath))
        ensureCliOk(raw)
        outPath
    }

    suspend fun runRedTeamAudit(pkg: String): Result<AuditReport> = runCatching {
        val params = buildJsonObject { put("pkg", pkg) }.toString()
        val rpcResp = ipc.rpc("audit.process", params)
        if (rpcResp.ok && rpcResp.data != null) {
            return@runCatching json.decodeFromJsonElement(AuditReport.serializer(), rpcResp.data)
        }
        val raw = ipc.execCli(listOf("audit", pkg, "--json"))
        json.decodeFromString(AuditReport.serializer(), raw)
    }

    suspend fun exportBackupJson(): Result<String> = runCatching {
        ipc.execCli(listOf("backup", "export"))
    }

    suspend fun restoreBackupJson(backupJson: String, mode: String = "merge"): Result<Unit> = runCatching {
        val raw = ipc.execCli(listOf("backup", "import", "--mode", mode), stdinData = backupJson)
        ensureCliOk(raw)
    }

    suspend fun reloadDaemonConfig(): Result<Unit> = runCatching {
        val rpcResp = ipc.rpc("config.reload", "{}")
        if (rpcResp.ok) return@runCatching
        val raw = ipc.execCli(listOf("daemon", "reload"))
        ensureCliOk(raw)
    }

    suspend fun startDaemon(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val res = Shell.cmd(
                "nohup /data/adb/modules/mirage_forge/bin/mirageforge_cli daemon start >/dev/null 2>&1 &"
            ).exec()
            if (!res.isSuccess) {
                throw IllegalStateException("拉起守护进程失败")
            }
        }
    }

    suspend fun setLogStreamActive(active: Boolean, pkgFilter: String = "", includeNoise: Boolean = false) {
        ipc.setLogStreamActive(active, pkgFilter, includeNoise)
    }

    private fun toBase64Url(text: String): String {
        return Base64.encodeToString(
            text.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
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

    private fun ensureCliOk(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val elem: JsonElement = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return
        val obj = elem as? JsonObject ?: return
        val okVal = (obj["ok"] as? JsonPrimitive)?.content
        if (okVal == "false") {
            val err = (obj["error"] as? JsonPrimitive)?.content
                ?: (obj["err"] as? JsonPrimitive)?.content
                ?: "操作失败"
            throw IllegalStateException(err)
        }
    }
}
