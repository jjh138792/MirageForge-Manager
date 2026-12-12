package com.mirageforge.manager.ui.theme

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.mirageforge.manager.data.UiPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 100% 兼容 FinaSU / FolkPatch 主题包 (.fpt) 格式的导入与导出编解码器：
 * - 容器格式：16 字节随机 IV + AES-256-CBC (PKCS5Padding, Key = SHA-256("FolkPatchThemeSecretKey2025")) + 扁平 ZIP
 * - 完整支持 theme.json 全部字段：finasu_keyColor / folksu_keyColor / customColor (20色) / colorStyle / colorStandard / colorContrast /
 *   isBackgroundEnabled / isMultiBackgroundEnabled / backgroundOpacity / backgroundBlur / backgroundDim / backgroundDayDim / backgroundNightDim /
 *   cardAlpha / wallpaperCardOpacity / wallpaperLightText / wallpaperUseColor / statsTopLayout / showSystemMonitor / isListWorkingCardModeHidden /
 *   prismShaderEnabled / prismParallaxEnabled
 * - 完整支持主壁纸 (background.*) + 多页面独立壁纸 (background_home.* / background_superuser.* / background_system_module.* / background_settings.*)
 * - 完整支持自定义字体资源 (font.ttf / font.otf)
 * - 同时兼容未加密的明文 .zip 或 .json 主题文件导入
 */
object FptThemeCodec {
    private const val SECRET_KEY_STR = "FolkPatchThemeSecretKey2025"

    private val FINASU_NAMED_COLORS: Map<String, Int> = mapOf(
        "indigo" to 0xFF4355B9.toInt(),
        "blue" to 0xFF0061A4.toInt(),
        "light_blue" to 0xFF006493.toInt(),
        "cyan" to 0xFF006876.toInt(),
        "teal" to 0xFF006A60.toInt(),
        "green" to 0xFF006E1A.toInt(),
        "light_green" to 0xFF006C48.toInt(),
        "lime" to 0xFF5B6300.toInt(),
        "yellow" to 0xFF695F00.toInt(),
        "amber" to 0xFF785900.toInt(),
        "orange" to 0xFF8B5000.toInt(),
        "deep_orange" to 0xFFB02F00.toInt(),
        "red" to 0xFFBB1614.toInt(),
        "pink" to 0xFFBC004B.toInt(),
        "purple" to 0xFF9A25AE.toInt(),
        "deep_purple" to 0xFF6F43C0.toInt(),
        "brown" to 0xFF9A4522.toInt(),
        "blue_grey" to 0xFF00668A.toInt(),
        "sakura" to 0xFF9B404F.toInt(),
        "ink_wash" to 0xFF424242.toInt()
    )

    private fun secretKey(): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(SECRET_KEY_STR.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    data class ImportResult(
        val prefs: UiPreferences,
        val themeName: String,
        val hasWallpaper: Boolean,
        val hasFont: Boolean
    )

    private fun copyStageAsset(
        context: Context,
        entry: File?,
        prefix: String,
        oldPath: String
    ): String {
        if (entry == null || !entry.isFile || entry.length() <= 0L) return oldPath
        val ext = entry.extension.ifBlank { "jpg" }
        val target = File(context.filesDir, "${prefix}_${System.currentTimeMillis()}.$ext")
        entry.copyTo(target, overwrite = true)
        if (oldPath.isNotBlank() && oldPath != target.absolutePath) {
            runCatching { File(oldPath).delete() }
        }
        return target.absolutePath
    }

    suspend fun importFpt(
        context: Context,
        uri: Uri,
        current: UiPreferences
    ): Result<ImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("无法读取主题文件")
            if (rawBytes.isEmpty()) error("主题文件为空")

            val stageDir = File(context.cacheDir, "fpt_import_${System.currentTimeMillis()}").apply { mkdirs() }
            try {
                val (json, entries) = parseContainer(rawBytes, stageDir)

                fun findByPrefix(vararg prefixes: String): File? =
                    entries.entries.firstOrNull { (name, _) ->
                        val lower = name.lowercase()
                        prefixes.any { lower.startsWith(it) }
                    }?.value

                val mainWpEntry = findByPrefix("background.")
                val homeWpEntry = findByPrefix("background_home.")
                val appsWpEntry = findByPrefix("background_superuser.", "background_apps.")
                val tplWpEntry = findByPrefix("background_system_module.", "background_module.", "background_templates.")
                val settingsWpEntry = findByPrefix("background_settings.")
                val fontEntry = entries.entries.firstOrNull { (name, _) ->
                    val lower = name.lowercase()
                    lower.endsWith(".ttf") || lower.endsWith(".otf")
                }?.value

                val newMainWp = copyStageAsset(context, mainWpEntry ?: homeWpEntry, "mirage_wp_main", current.wallpaperPath)
                val newHomeWp = copyStageAsset(context, homeWpEntry, "mirage_wp_home", current.wallpaperHomePath)
                val newAppsWp = copyStageAsset(context, appsWpEntry, "mirage_wp_apps", current.wallpaperAppsPath)
                val newTplWp = copyStageAsset(context, tplWpEntry, "mirage_wp_tpl", current.wallpaperTemplatesPath)
                val newSettingsWp = copyStageAsset(context, settingsWpEntry, "mirage_wp_settings", current.wallpaperSettingsPath)
                val newFontPath = copyStageAsset(context, fontEntry, "mirage_font", current.customFontPath)

                val hasMultiAssets = homeWpEntry != null || appsWpEntry != null || tplWpEntry != null || settingsWpEntry != null
                val hasWp = mainWpEntry != null || hasMultiAssets

                val multiWpEnabled = if (json.has("isMultiBackgroundEnabled")) {
                    json.optBoolean("isMultiBackgroundEnabled", hasMultiAssets)
                } else {
                    hasMultiAssets || current.multiWallpaperEnabled
                }

                val wpEnabled = if (json.has("isBackgroundEnabled")) {
                    json.optBoolean("isBackgroundEnabled", hasWp)
                } else {
                    hasWp || current.wallpaperEnabled
                }

                val uiStyle = when (json.optString("uiStyle", "").lowercase()) {
                    "native", "coui" -> "coui"
                    "material" -> "material"
                    "miuix" -> "miuix"
                    else -> current.uiStyle
                }

                val themeMode = when {
                    json.has("nightModeFollowSys") && json.optBoolean("nightModeFollowSys", true) -> "auto"
                    json.has("nightModeEnabled") -> if (json.optBoolean("nightModeEnabled", false)) "dark" else "light"
                    else -> current.themeMode
                }

                val paletteStyle = when (json.optString("colorStyle", "").uppercase()) {
                    "TONAL_SPOT" -> "tonal_spot"
                    "VIBRANT" -> "vibrant"
                    "EXPRESSIVE" -> "expressive"
                    "NEUTRAL" -> "neutral"
                    "MONOCHROME" -> "monochrome"
                    "FIDELITY" -> "fidelity"
                    "CONTENT" -> "content"
                    "RAINBOW" -> "rainbow"
                    "FRUIT_SALAD", "FRUITSALAD" -> "fruitsalad"
                    else -> current.paletteStyle
                }

                val colorSpec = when (json.optString("colorStandard", "").uppercase()) {
                    "M3E_2025", "SPEC_2025", "2025" -> "2025"
                    "MD3_2021", "SPEC_2021", "2021" -> "2021"
                    else -> current.colorSpec
                }

                val colorContrast = when (json.optString("colorContrast", "").uppercase()) {
                    "MEDIUM" -> "medium"
                    "HIGH" -> "high"
                    "STANDARD" -> "standard"
                    else -> current.colorContrast
                }

                val bgDim = json.optDouble("backgroundDim", current.wallpaperDim.toDouble()).toFloat().coerceIn(0f, 0.85f)
                val bgDayDim = json.optDouble("backgroundDayDim", bgDim.toDouble()).toFloat().coerceIn(0f, 0.85f)
                val bgNightDim = json.optDouble("backgroundNightDim", bgDim.toDouble()).toFloat().coerceIn(0f, 0.85f)
                val dualDim = if (json.has("backgroundDayDim") || json.has("backgroundNightDim")) {
                    kotlin.math.abs(bgDayDim - bgNightDim) > 0.01f
                } else {
                    current.wallpaperDualDim
                }

                val bgOpacity = json.optDouble("backgroundOpacity", current.wallpaperOpacity.toDouble()).toFloat().coerceIn(0.15f, 1.0f)
                val bgBlur = json.optDouble("backgroundBlur", current.wallpaperBlur.toDouble()).toFloat().coerceIn(0f, 40f)
                val cardOpacity = when {
                    json.has("wallpaperCardOpacity") -> json.optDouble("wallpaperCardOpacity", 0.22).toFloat()
                    json.has("cardAlpha") -> json.optDouble("cardAlpha", 0.22).toFloat()
                    else -> current.wallpaperCardOpacity
                }.coerceIn(0f, 1f)

                var nextHue = current.customHue
                var nextSat = current.customSaturation
                var nextLight = current.customLightness
                var nextAccent = current.accentColor
                var nextDynamic = json.optBoolean("useSystemDynamicColor", current.dynamicColor)

                val keyColorArgb = when {
                    json.has("finasu_keyColor") && json.optInt("finasu_keyColor", 0) != 0 -> json.optInt("finasu_keyColor", 0)
                    json.has("folksu_keyColor") && json.optInt("folksu_keyColor", 0) != 0 -> json.optInt("folksu_keyColor", 0)
                    json.has("keyColor") && json.optInt("keyColor", 0) != 0 -> json.optInt("keyColor", 0)
                    json.has("customColor") -> FINASU_NAMED_COLORS[json.optString("customColor", "").lowercase()] ?: 0
                    else -> 0
                }
                if (keyColorArgb != 0) {
                    val hsl = FloatArray(3)
                    ColorUtils.colorToHSL(keyColorArgb, hsl)
                    nextHue = hsl[0].coerceIn(0f, 360f)
                    nextSat = hsl[1].coerceIn(0.2f, 1.0f)
                    nextLight = hsl[2].coerceIn(0.35f, 0.75f)
                    nextAccent = "custom"
                    nextDynamic = true
                }

                val statsLayout = when (json.optString("statsTopLayout", "").lowercase()) {
                    "studio" -> "studio"
                    "grid" -> "grid"
                    "list" -> "list"
                    else -> current.statsLayout
                }
                val showMonitor = json.optBoolean("showSystemMonitor", current.showSystemMonitor)
                val hideHeroBadge = json.optBoolean("isListWorkingCardModeHidden", current.hideHeroBadge)
                val wpAutoColor = json.optBoolean("wallpaperUseColor", current.wallpaperAutoColor)
                val prismShader = json.optBoolean("prismShaderEnabled", current.prismShaderEnabled)
                val prismParallax = json.optBoolean("prismParallaxEnabled", current.prismParallaxEnabled)

                val updated = current.copy(
                    uiStyle = uiStyle,
                    themeMode = themeMode,
                    dynamicColor = nextDynamic,
                    paletteStyle = paletteStyle,
                    colorSpec = colorSpec,
                    colorContrast = colorContrast,
                    accentColor = nextAccent,
                    customHue = nextHue,
                    customSaturation = nextSat,
                    customLightness = nextLight,
                    prismShaderEnabled = prismShader,
                    prismParallaxEnabled = prismParallax,
                    wallpaperEnabled = wpEnabled && (newMainWp.isNotBlank() || newHomeWp.isNotBlank() || newAppsWp.isNotBlank() || newTplWp.isNotBlank() || newSettingsWp.isNotBlank()),
                    wallpaperPath = newMainWp,
                    multiWallpaperEnabled = multiWpEnabled,
                    wallpaperHomePath = newHomeWp,
                    wallpaperAppsPath = newAppsWp,
                    wallpaperTemplatesPath = newTplWp,
                    wallpaperSettingsPath = newSettingsWp,
                    wallpaperAutoColor = wpAutoColor,
                    wallpaperOpacity = bgOpacity,
                    wallpaperBlur = bgBlur,
                    wallpaperDim = bgDim,
                    wallpaperDualDim = dualDim,
                    wallpaperDayDim = bgDayDim,
                    wallpaperNightDim = bgNightDim,
                    wallpaperCardOpacity = cardOpacity,
                    wallpaperLightText = json.optBoolean("wallpaperLightText", current.wallpaperLightText),
                    customFontPath = newFontPath,
                    statsLayout = statsLayout,
                    showSystemMonitor = showMonitor,
                    hideHeroBadge = hideHeroBadge
                )
                val themeName = json.optString("themeName", "").ifBlank {
                    json.optString("name", "FinaSU 主题")
                }
                ImportResult(
                    prefs = updated,
                    themeName = themeName,
                    hasWallpaper = hasWp,
                    hasFont = fontEntry != null
                )
            } finally {
                runCatching { stageDir.deleteRecursively() }
            }
        }
    }

    suspend fun exportFpt(
        context: Context,
        targetUri: Uri,
        prefs: UiPreferences,
        themeName: String = "MirageForge Theme"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val seedColor = if (prefs.accentColor == "custom") {
                hslToColor(prefs.customHue, prefs.customSaturation, prefs.customLightness).toArgb()
            } else {
                (MirageAccents.find { it.key == prefs.accentColor } ?: MirageAccents.first()).lightPrimary.toArgb()
            }
            val json = JSONObject().apply {
                put("themeName", themeName)
                put("name", themeName)
                put("uiStyle", when (prefs.uiStyle) {
                    "coui" -> "native"
                    "material" -> "material"
                    else -> "miuix"
                })
                put("nightModeFollowSys", prefs.themeMode == "auto")
                put("nightModeEnabled", prefs.themeMode == "dark")
                put("useSystemDynamicColor", prefs.dynamicColor)
                put("finasu_keyColor", seedColor)
                put("folksu_keyColor", seedColor)
                put("keyColor", seedColor)
                if (FINASU_NAMED_COLORS.containsKey(prefs.accentColor)) {
                    put("customColor", prefs.accentColor)
                }
                put("colorStyle", prefs.paletteStyle.uppercase())
                put("colorStandard", if (prefs.colorSpec == "2025") "M3E_2025" else "MD3_2021")
                put("colorContrast", prefs.colorContrast.uppercase())
                put("prismShaderEnabled", prefs.prismShaderEnabled)
                put("prismParallaxEnabled", prefs.prismParallaxEnabled)
                put("isBackgroundEnabled", prefs.wallpaperEnabled && prefs.hasAnyWallpaper())
                put("isMultiBackgroundEnabled", prefs.multiWallpaperEnabled)
                put("wallpaperUseColor", prefs.wallpaperAutoColor)
                put("backgroundOpacity", prefs.wallpaperOpacity.toDouble())
                put("backgroundBlur", prefs.wallpaperBlur.toDouble())
                put("backgroundDim", prefs.wallpaperDim.toDouble())
                put("backgroundDayDim", prefs.wallpaperDayDim.toDouble())
                put("backgroundNightDim", prefs.wallpaperNightDim.toDouble())
                put("cardAlpha", prefs.wallpaperCardOpacity.toDouble())
                put("wallpaperCardOpacity", prefs.wallpaperCardOpacity.toDouble())
                put("wallpaperLightText", prefs.wallpaperLightText)
                put("statsTopLayout", prefs.statsLayout)
                put("showSystemMonitor", prefs.showSystemMonitor)
                put("isListWorkingCardModeHidden", prefs.hideHeroBadge)
            }

            val configBytes = json.toString(2).toByteArray(Charsets.UTF_8)

            fun writeAssetIfExists(zip: ZipOutputStream, path: String, baseName: String, fallbackExt: String = "jpg") {
                val f = path.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.isFile && it.length() > 0L } ?: return
                val ext = f.extension.ifBlank { fallbackExt }
                zip.putNextEntry(ZipEntry("$baseName.$ext"))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }

            val iv = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding").apply {
                init(Cipher.ENCRYPT_MODE, secretKey(), IvParameterSpec(iv))
            }

            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(iv)
                CipherOutputStream(out, cipher).use { encrypted ->
                    ZipOutputStream(BufferedOutputStream(encrypted)).use { zip ->
                        zip.putNextEntry(ZipEntry("theme.json"))
                        zip.write(configBytes)
                        zip.closeEntry()
                        writeAssetIfExists(zip, prefs.wallpaperPath, "background")
                        if (prefs.multiWallpaperEnabled) {
                            writeAssetIfExists(zip, prefs.wallpaperHomePath, "background_home")
                            writeAssetIfExists(zip, prefs.wallpaperAppsPath, "background_superuser")
                            writeAssetIfExists(zip, prefs.wallpaperTemplatesPath, "background_system_module")
                            writeAssetIfExists(zip, prefs.wallpaperSettingsPath, "background_settings")
                        }
                        writeAssetIfExists(zip, prefs.customFontPath, "font", fallbackExt = "ttf")
                    }
                }
            } ?: error("无法写入目标主题文件")
        }
    }

    private fun parseContainer(rawBytes: ByteArray, stageDir: File): Pair<JSONObject, Map<String, File>> {
        val trimmed = rawBytes.toString(Charsets.UTF_8).trimStart()
        if (trimmed.startsWith("{")) {
            return JSONObject(trimmed) to emptyMap()
        }
        if (rawBytes.size >= 4 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()) {
            return readZipEntries(ByteArrayInputStream(rawBytes), stageDir)
        }
        if (rawBytes.size <= 16) error("无效的 .fpt 主题文件")
        val iv = rawBytes.copyOfRange(0, 16)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding").apply {
            init(Cipher.DECRYPT_MODE, secretKey(), IvParameterSpec(iv))
        }
        val decryptedStream = CipherInputStream(ByteArrayInputStream(rawBytes, 16, rawBytes.size - 16), cipher)
        return readZipEntries(decryptedStream, stageDir)
    }

    private fun readZipEntries(input: java.io.InputStream, stageDir: File): Pair<JSONObject, Map<String, File>> {
        val entries = linkedMapOf<String, File>()
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val safeName = File(entry.name).name
                if (!entry.isDirectory && safeName.isNotBlank() && safeName != "." && safeName != "..") {
                    val outFile = File(stageDir, safeName)
                    outFile.outputStream().use { zip.copyTo(it) }
                    entries[safeName] = outFile
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val configFile = entries.remove("theme.json")
            ?: entries.remove("config.json")
            ?: entries.remove("metadata.json")
            ?: error("主题包内缺少 theme.json")
        return JSONObject(configFile.readText(Charsets.UTF_8)) to entries
    }
}
