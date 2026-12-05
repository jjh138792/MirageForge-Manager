package com.mirageforge.manager.data

import android.util.Base64
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.domain.MirageJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

@Serializable
data class OtaReleaseInfo(
    val version: String = "",
    val versionCode: Int = 0,
    val zipUrl: String = "",
    val changelog: String = ""
)

data class OnlineHubResult(
    val online: Boolean,
    val source: String,
    val templates: List<DeviceTemplate>,
    val error: String = ""
)

/**
 * Cloud Templates Hub client, mf:// share code codec, and OTA update checker.
 * Matches WebUI mirageStore.ts online hub & share code behavior 1:1.
 */
object MirageCloudService {

    private const val HUB_JSDELIVR = "https://cdn.jsdelivr.net/gh/jjh138792/MirageForge@main/templates-hub.json"
    private const val HUB_RAW = "https://raw.githubusercontent.com/jjh138792/MirageForge/main/templates-hub.json"
    private const val UPDATE_JSDELIVR = "https://cdn.jsdelivr.net/gh/jjh138792/MirageForge@main/update.json"
    private const val UPDATE_RAW = "https://raw.githubusercontent.com/jjh138792/MirageForge/main/update.json"

    fun encodeShareCode(template: DeviceTemplate): String {
        val raw = MirageJson.codec.encodeToString(DeviceTemplate.serializer(), template)
        val b64 = Base64.encodeToString(raw.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        return "mf://$b64"
    }

    fun decodeShareCode(input: String): Result<DeviceTemplate> = runCatching {
        val trimmed = input.trim()
        val jsonText = if (trimmed.startsWith("mf://", ignoreCase = true)) {
            val b64 = trimmed.substring(5).trim()
            String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8)
        } else {
            trimmed
        }
        MirageJson.codec.decodeFromString(DeviceTemplate.serializer(), jsonText)
    }

    suspend fun fetchOnlineHub(customUrl: String): OnlineHubResult = withContext(Dispatchers.IO) {
        val urls = buildList {
            if (customUrl.isNotBlank()) add(customUrl.trim() to "自定义源")
            add(HUB_JSDELIVR to "jsDelivr CDN")
            add(HUB_RAW to "GitHub Raw")
        }
        var lastErr = ""
        for ((url, label) in urls) {
            try {
                val body = httpGet(url)
                val parsed = parseHubPayload(body)
                if (parsed.isNotEmpty()) {
                    return@withContext OnlineHubResult(
                        online = true,
                        source = label,
                        templates = parsed
                    )
                }
            } catch (e: Throwable) {
                lastErr = e.message ?: "网络请求失败"
            }
        }
        OnlineHubResult(
            online = false,
            source = "本地离线兜底库",
            templates = builtinOfflineHub(),
            error = lastErr
        )
    }

    suspend fun checkOtaUpdate(): Result<OtaReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val urls = listOf(UPDATE_JSDELIVR, UPDATE_RAW)
            var lastErr: Throwable? = null
            for (u in urls) {
                try {
                    val body = httpGet(u)
                    return@runCatching MirageJson.codec.decodeFromString(OtaReleaseInfo.serializer(), body)
                } catch (e: Throwable) {
                    lastErr = e
                }
            }
            throw (lastErr ?: IllegalStateException("无法连接更新服务器"))
        }
    }

    private fun parseHubPayload(raw: String): List<DeviceTemplate> {
        val elem = MirageJson.codec.parseToJsonElement(raw)
        return when (elem) {
            is JsonArray -> MirageJson.codec.decodeFromJsonElement(
                ListSerializer(DeviceTemplate.serializer()),
                elem
            )
            is JsonObject -> {
                val arr = elem["templates"]
                if (arr is JsonArray) {
                    MirageJson.codec.decodeFromJsonElement(
                        ListSerializer(DeviceTemplate.serializer()),
                        arr
                    )
                } else {
                    emptyList()
                }
            }
            else -> emptyList()
        }
    }

    private fun httpGet(urlStr: String): String {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 7_000
        conn.readTimeout = 8_000
        conn.setRequestProperty("User-Agent", "MirageForge-Manager/2.0")
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun builtinOfflineHub(): List<DeviceTemplate> = listOf(
        DeviceTemplate(
            id = "hub_xiaomi_15_ultra",
            name = "Xiaomi 15 Ultra (骁龙 8 Elite)",
            brand = "Xiaomi", manufacturer = "Xiaomi", model = "25010PN30C",
            device = "xuanyuan", product = "xuanyuan", board = "sun", hardware = "qcom",
            socManufacturer = "Qualcomm", socModel = "SM8750", release = "15", sdkInt = "35",
            glVendor = "Qualcomm", glRenderer = "Adreno (TM) 830", glVersion = "OpenGL ES 3.2 V@0800.0",
            vkDeviceName = "Adreno (TM) 830", vkVendorId = "0x5143", vkDeviceId = "0x43050a01",
            vkApiVersion = "1.3.283", vkDriverName = "Qualcomm Technologies Inc. Adreno Vulkan Driver",
            maxRefreshRate = 120, cpuCores = 8, cpuMaxFreq = 4320000,
            cpuClusters = "0-5:384000:3532800,6-7:384000:4320000", ramGb = 16, ddrType = "LPDDR5X"
        ),
        DeviceTemplate(
            id = "hub_redmagic_10_pro",
            name = "红魔 10 Pro+ (144Hz 电竞旗舰)",
            brand = "nubia", manufacturer = "ZTE", model = "NX789J",
            device = "NX789J", product = "NX789J", board = "sun", hardware = "qcom",
            socManufacturer = "Qualcomm", socModel = "SM8750", release = "15", sdkInt = "35",
            glVendor = "Qualcomm", glRenderer = "Adreno (TM) 830", glVersion = "OpenGL ES 3.2 V@0800.0",
            vkDeviceName = "Adreno (TM) 830", vkVendorId = "0x5143", vkDeviceId = "0x43050a01",
            vkApiVersion = "1.3.283", vkDriverName = "Qualcomm Technologies Inc. Adreno Vulkan Driver",
            maxRefreshRate = 144, cpuCores = 8, cpuMaxFreq = 4320000,
            cpuClusters = "0-5:384000:3532800,6-7:384000:4320000", ramGb = 24, ddrType = "LPDDR5X"
        ),
        DeviceTemplate(
            id = "hub_rog_phone_9_pro",
            name = "ROG Phone 9 Pro (165Hz 满血版)",
            brand = "asus", manufacturer = "asus", model = "ASUS_AI2501",
            device = "ASUS_AI2501", product = "WW_AI2501", board = "sun", hardware = "qcom",
            socManufacturer = "Qualcomm", socModel = "SM8750", release = "15", sdkInt = "35",
            glVendor = "Qualcomm", glRenderer = "Adreno (TM) 830", glVersion = "OpenGL ES 3.2 V@0800.0",
            vkDeviceName = "Adreno (TM) 830", vkVendorId = "0x5143", vkDeviceId = "0x43050a01",
            vkApiVersion = "1.3.283", vkDriverName = "Qualcomm Technologies Inc. Adreno Vulkan Driver",
            maxRefreshRate = 165, cpuCores = 8, cpuMaxFreq = 4320000,
            cpuClusters = "0-5:384000:3532800,6-7:384000:4320000", ramGb = 24, ddrType = "LPDDR5X"
        ),
        DeviceTemplate(
            id = "hub_oneplus_13",
            name = "OnePlus 13 (ColorOS 15)",
            brand = "OnePlus", manufacturer = "OnePlus", model = "PJZ110",
            device = "OP5D0DL1", product = "PJZ110", board = "sun", hardware = "qcom",
            socManufacturer = "Qualcomm", socModel = "SM8750", release = "15", sdkInt = "35",
            glVendor = "Qualcomm", glRenderer = "Adreno (TM) 830", glVersion = "OpenGL ES 3.2 V@0800.0",
            vkDeviceName = "Adreno (TM) 830", vkVendorId = "0x5143", vkDeviceId = "0x43050a01",
            vkApiVersion = "1.3.283", vkDriverName = "Qualcomm Technologies Inc. Adreno Vulkan Driver",
            maxRefreshRate = 120, cpuCores = 8, cpuMaxFreq = 4320000,
            cpuClusters = "0-5:384000:3532800,6-7:384000:4320000", ramGb = 16, ddrType = "LPDDR5X"
        )
    )
}
