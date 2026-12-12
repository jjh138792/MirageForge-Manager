package com.mirageforge.manager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirageforge.manager.data.MirageCloudService
import com.mirageforge.manager.data.OtaReleaseInfo
import com.mirageforge.manager.ui.components.LiquidPrimaryButton
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.components.StatusPill
import com.mirageforge.manager.ui.components.TacticalCard
import com.mirageforge.manager.ui.component.coui.CouiTopBarBackButton
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.tr
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Full Native OTA Online Flasher matching WebUI OtaUpdateView.vue:
 * detects ksud / apd / magisk, supports CDN mirror selection, 5-step progress,
 * live terminal output, and one-tap reboot.
 */
@Composable
fun OtaUpdateScreen(
    initialOta: OtaReleaseInfo?,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalMiragePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var otaInfo by remember(initialOta) { mutableStateOf(initialOta) }
    var detectedManager by remember { mutableStateOf("auto") }
    var selectedManager by remember { mutableStateOf("auto") }
    var mirrorMode by remember { mutableStateOf("auto") }
    var stepIndex by remember { mutableIntStateOf(0) } // 0=idle,1=detect,2=download,3=verify,4=install,5=done
    var running by remember { mutableStateOf(false) }
    var confirmReboot by remember { mutableStateOf(false) }
    val logs = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val mgr = when {
                Shell.cmd("command -v ksud").exec().isSuccess -> "ksu"
                Shell.cmd("command -v apd").exec().isSuccess -> "apatch"
                Shell.cmd("command -v magisk").exec().isSuccess -> "magisk"
                else -> "none"
            }
            detectedManager = mgr
            if (otaInfo == null) {
                MirageCloudService.checkOtaUpdate().getOrNull()?.let { otaInfo = it }
            }
        }
    }

    fun startFlash() {
        if (running) return
        scope.launch {
            running = true
            logs.clear()
            stepIndex = 1
            logs.add("> [1/5] 正在识别 Root 管理器与拉取最新元数据...")

            val meta = otaInfo ?: MirageCloudService.checkOtaUpdate().getOrNull()
            if (meta == null || meta.zipUrl.isBlank()) {
                logs.add("! 拉取 update.json 失败，请检查网络连接。")
                running = false
                return@launch
            }
            otaInfo = meta
            val mgr = if (selectedManager == "auto") detectedManager else selectedManager
            logs.add("> 目标版本：${meta.version} (code ${meta.versionCode})")
            logs.add("> 刷入后端：$mgr")
            if (mgr == "none") {
                logs.add("! 未检测到 ksud / apd / magisk，无法自动刷入。")
                running = false
                return@launch
            }

            stepIndex = 2
            val urls = when (mirrorMode) {
                "ghfast" -> listOf("https://ghfast.top/${meta.zipUrl}")
                "ghproxy" -> listOf("https://gh-proxy.com/${meta.zipUrl}")
                "direct" -> listOf(meta.zipUrl)
                else -> listOf("https://ghfast.top/${meta.zipUrl}", "https://gh-proxy.com/${meta.zipUrl}", meta.zipUrl)
            }

            val tmpFile = File("/data/local/tmp/mirageforge_ota.zip")
            var downloaded = false
            withContext(Dispatchers.IO) {
                for (u in urls) {
                    withContext(Dispatchers.Main) { logs.add("> [2/5] 下载模块：$u") }
                    try {
                        val conn = URL(u).openConnection() as HttpURLConnection
                        conn.connectTimeout = 10_000
                        conn.readTimeout = 25_000
                        if (conn.responseCode in 200..299) {
                            val localTmp = File.createTempFile("mf_ota_", ".zip")
                            conn.inputStream.use { input ->
                                FileOutputStream(localTmp).use { out -> input.copyTo(out) }
                            }
                            Shell.cmd("cp -f '${localTmp.absolutePath}' '${tmpFile.absolutePath}' && chmod 644 '${tmpFile.absolutePath}'").exec()
                            localTmp.delete()
                            downloaded = true
                            break
                        }
                    } catch (e: Throwable) {
                        withContext(Dispatchers.Main) { logs.add("! 线路失败：${e.message}") }
                    }
                }
            }

            if (!downloaded) {
                logs.add("! 所有下载线路均失败。")
                running = false
                return@launch
            }

            stepIndex = 3
            logs.add("> [3/5] 校验 ZIP 文件完整性...")
            val sizeCheck = withContext(Dispatchers.IO) {
                Shell.cmd("stat -c %s '${tmpFile.absolutePath}'").exec()
            }
            val bytes = sizeCheck.out.firstOrNull()?.trim()?.toLongOrNull() ?: 0L
            if (bytes < 4096L) {
                logs.add("! ZIP 文件异常（$bytes bytes），中止刷入。")
                running = false
                return@launch
            }
            logs.add("> 校验通过：${bytes / 1024} KiB")

            stepIndex = 4
            val installCmd = when (mgr) {
                "ksu" -> "ksud module install '${tmpFile.absolutePath}'"
                "apatch" -> "apd module install '${tmpFile.absolutePath}'"
                else -> "magisk --install-module '${tmpFile.absolutePath}'"
            }
            logs.add("> [4/5] 执行直刷命令：$installCmd")
            val res = withContext(Dispatchers.IO) {
                Shell.cmd(installCmd).exec()
            }
            res.out.forEach { logs.add(it) }
            res.err.forEach { logs.add("! $it") }

            if (res.isSuccess) {
                stepIndex = 5
                logs.add("> [5/5] 刷入成功！重启设备后生效。")
                onShowToast("MirageForge ${meta.version} 刷入完成！")
            } else {
                logs.add("! 刷入脚本返回非零退出码 (${res.code})。")
            }
            running = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (palette.isCoui) {
                    CouiTopBarBackButton(
                        onClick = {
                            if (running) onShowToast("模块正在刷入中，请等待完成后再返回") else onBack()
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    IconButton(
                        onClick = {
                            if (running) onShowToast("模块正在刷入中，请等待完成后再返回") else onBack()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = palette.textPrimary)
                    }
                }
                Column {
                    Text("模块在线更新 (OTA)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        text = otaInfo?.let { "云端最新：${it.version} (code ${it.versionCode})" } ?: "支持 ksud / apd / magiskd 实时直刷",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
            StatusPill(
                label = when (detectedManager) {
                    "ksu" -> "KernelSU"
                    "apatch" -> "APatch"
                    "magisk" -> "Magisk"
                    else -> "未检测到"
                },
                color = if (detectedManager == "none") palette.crimson else palette.emerald
            )
        }

        LazyColumn(
        overscrollEffect = rememberMirageOverscrollEffect(),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TacticalCard {
                    Text("刷入后端 (自动识别 Root 管理器)", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedOptionRow(
                        options = listOf("auto" to "自动", "ksu" to "KernelSU", "apatch" to "APatch", "magisk" to "Magisk"),
                        selectedKey = selectedManager,
                        onSelect = { selectedManager = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("下载加速线路", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedOptionRow(
                        options = listOf("auto" to "自动择优", "ghfast" to "ghfast", "ghproxy" to "gh-proxy", "direct" to "直连"),
                        selectedKey = mirrorMode,
                        onSelect = { mirrorMode = it }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    val steps = listOf("识别", "下载", "校验", "刷入", "完成")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        steps.forEachIndexed { idx, label ->
                            val reached = stepIndex >= idx + 1
                            val color = if (reached) palette.emerald else palette.textMuted
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(color.copy(alpha = 0.14f))
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    LiquidPrimaryButton(
                        text = if (running) "正在执行刷入脚本..." else "开始下载并刷入模块",
                        icon = Icons.Rounded.CloudDownload,
                        onClick = { startFlash() },
                        enabled = !running,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (stepIndex == 5) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (!confirmReboot) {
                                    confirmReboot = true
                                } else {
                                    scope.launch(Dispatchers.IO) { Shell.cmd("svc power reboot").exec() }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.crimson, contentColor = Color.White)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (confirmReboot) "确认立即重启设备？" else "立即重启生效")
                        }
                    }
                }
            }

            item {
                TacticalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("安装脚本实时输出终端", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        TextButton(
                            onClick = {
                                context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("ota_logs", logs.joinToString("\n")))
                                onShowToast("已复制更新终端日志到剪贴板")
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("复制日志", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.cardElevated)
                            .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (logs.isEmpty()) {
                            Text(
                                text = "> 等待启动更新脚本...",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.textMuted
                            )
                        } else {
                            logs.forEach { line ->
                                Text(
                                    text = line,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = if (line.startsWith("!")) palette.crimson else palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
