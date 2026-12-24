package com.mutiarawrt.cekpakettv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class TvCheckerClient {
    companion object {
        private const val UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private const val NEX_URL = "https://api2.nexparabola.id/webcheckpaket/checkpaket"
        private const val KVISION_CHAT_URL = "https://chat.k-vision.tv"
    }

    suspend fun check(
        rawId: String,
        mode: CheckMode,
        onStatus: (String) -> Unit = {}
    ): Result<TvPackageResult> = withContext(Dispatchers.IO) {
        val id = rawId.trim()
        if (id.isEmpty()) {
            return@withContext Result.failure(Exception("ID Pelanggan / SMCID tidak boleh kosong"))
        }

        when (mode) {
            CheckMode.NEX -> {
                onStatus("Mengecek Nex Parabola...")
                checkNex(id)
            }
            CheckMode.KVISION -> {
                onStatus("Menghubungi bot K-Vision...")
                checkKvision(id, onStatus)
            }
            CheckMode.AUTO -> {
                val is16Digits = id.length == 16 && id.all { it.isDigit() }
                if (is16Digits) {
                    onStatus("Mengecek Nex Parabola...")
                    val nexRes = checkNex(id)
                    if (nexRes.isSuccess) return@withContext nexRes
                    onStatus("Tidak ditemukan di Nex, beralih ke K-Vision...")
                } else {
                    onStatus("Menghubungi bot K-Vision...")
                }
                checkKvision(id, onStatus)
            }
        }
    }

    private fun checkNex(smcid: String): Result<TvPackageResult> {
        return try {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()

            val payload = JSONObject().put("smcid", smcid).toString()
            val req = Request.Builder()
                .url(NEX_URL)
                .header("Origin", "https://cekpaket.mynex.id")
                .header("Referer", "https://cekpaket.mynex.id/")
                .header("User-Agent", UA)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                if (json.optBoolean("success", false)) {
                    val data = json.optJSONObject("data") ?: JSONObject()
                    val activation = data.optString("activation", "-").ifBlank { "-" }
                    val paketList = parseNexPakets(data.opt("paket"))
                    Result.success(
                        TvPackageResult(
                            provider = "NEX PARABOLA",
                            id = smcid,
                            activation = activation,
                            pakets = paketList
                        )
                    )
                } else {
                    val msg = json.optString("message", "Data tidak ditemukan").ifBlank { "Data tidak ditemukan" }
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal cek Nex Parabola: ${e.message ?: "Error jaringan"}"))
        }
    }

    private fun parseNexPakets(raw: Any?): List<PaketItem> {
        val result = mutableListOf<PaketItem>()
        when (raw) {
            is JSONArray -> {
                for (i in 0 until raw.length()) {
                    val item = raw.opt(i)
                    when (item) {
                        is JSONObject -> {
                            val name = item.optString("nama_paket")
                                .ifBlank { item.optString("paket") }
                                .ifBlank { item.optString("name") }
                                .ifBlank { item.optString("package") }
                            val start = item.optString("tgl_mulai")
                                .ifBlank { item.optString("start") }
                                .ifBlank { item.optString("aktif") }
                            val end = item.optString("tgl_akhir")
                                .ifBlank { item.optString("end") }
                                .ifBlank { item.optString("expired") }
                                .ifBlank { item.optString("exp") }

                            val detail = when {
                                start.isNotBlank() && end.isNotBlank() -> "$start sd $end"
                                end.isNotBlank() -> "Exp: $end"
                                start.isNotBlank() -> "Mulai: $start"
                                else -> {
                                    val extra = mutableListOf<String>()
                                    val keys = item.keys()
                                    while (keys.hasNext()) {
                                        val k = keys.next()
                                        val v = item.optString(k)
                                        if (v.isNotBlank() && v != name) {
                                            extra.add("$k: $v")
                                        }
                                    }
                                    extra.joinToString(" • ").ifBlank { null }
                                }
                            }
                            result.add(PaketItem(name.ifBlank { item.toString() }, detail))
                        }
                        is String -> if (item.isNotBlank()) result.add(PaketItem(item.trim()))
                        else -> if (item != null && item != JSONObject.NULL) result.add(PaketItem(item.toString()))
                    }
                }
            }
            is String -> if (raw.isNotBlank()) result.add(PaketItem(raw.trim()))
        }
        return result
    }

    private suspend fun checkKvision(
        idPel: String,
        onStatus: (String) -> Unit
    ): Result<TvPackageResult> {
        return try {
            val cookieJar = object : CookieJar {
                private val store = HashMap<String, List<Cookie>>()
                override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                    val existing = store[url.host].orEmpty().associateBy { it.name }.toMutableMap()
                    cookies.forEach { existing[it.name] = it }
                    store[url.host] = existing.values.toList()
                }
                override fun loadForRequest(url: HttpUrl): List<Cookie> {
                    return store[url.host].orEmpty()
                }
            }

            val client = OkHttpClient.Builder()
                .cookieJar(cookieJar)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()

            // 1. Ambil halaman utama untuk CSRF token
            onStatus("Mengambil token K-Vision...")
            val html = client.newCall(
                Request.Builder()
                    .url(KVISION_CHAT_URL)
                    .header("User-Agent", UA)
                    .get()
                    .build()
            ).execute().use { it.body?.string().orEmpty() }

            val csrfRegex = Regex("meta name=\"csrf-token\" content=\"([^\"]+)\"")
            val csrfToken = csrfRegex.find(html)?.groupValues?.getOrNull(1)
                ?: return Result.failure(Exception("Gagal mengambil CSRF Token K-Vision"))

            // 2. Kirim perintah CEKPAKET
            onStatus("Mengirim permintaan CEKPAKET...")
            val formBody = FormBody.Builder()
                .add("message", "CEKPAKET $idPel")
                .build()

            val sendBody = client.newCall(
                Request.Builder()
                    .url("$KVISION_CHAT_URL/api/chat/sent")
                    .header("User-Agent", UA)
                    .header("X-CSRF-TOKEN", csrfToken)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .post(formBody)
                    .build()
            ).execute().use { it.body?.string().orEmpty() }

            val sendJson = JSONObject(sendBody)
            if (sendJson.optString("status") != "success") {
                return Result.failure(Exception("Gagal mengirim pesan ke bot: $sendBody"))
            }

            val reBr = Regex("(?i)<br\\s*/?>")
            val reTags = Regex("<[^>]+>")

            // 3. Polling /api/chat/history maksimal 10 kali (20 detik)
            for (attempt in 1..10) {
                onStatus("Menunggu balasan bot K-Vision ($attempt/10)...")
                delay(2000)

                val histBody = try {
                    client.newCall(
                        Request.Builder()
                            .url("$KVISION_CHAT_URL/api/chat/history")
                            .header("User-Agent", UA)
                            .get()
                            .build()
                    ).execute().use { it.body?.string().orEmpty() }
                } catch (_: Exception) {
                    continue
                }

                val histJson = try {
                    JSONObject(histBody)
                } catch (_: Exception) {
                    continue
                }

                val items = histJson.optJSONArray("data") ?: continue
                var reqIdx: Int? = null
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    if (item.optString("type") == "request" &&
                        item.optString("content").uppercase().contains("CEKPAKET")
                    ) {
                        reqIdx = i
                    }
                }

                val startIdx = if (reqIdx != null) reqIdx + 1 else 0
                var lastRaw: String? = null
                for (i in startIdx until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    if (item.optString("type") == "reply") {
                        lastRaw = item.optString("content")
                    }
                }

                if (lastRaw != null) {
                    val withNewlines = reBr.replace(lastRaw, "\n")
                    val cleanHtml = reTags.replace(withNewlines, "")
                    val text = decodeHtmlEntities(cleanHtml).trim()

                    if (text.contains("INFOPAKET") && text.contains("CARITEKNISI")) {
                        continue
                    }

                    val upper = text.uppercase()
                    if (upper.contains("GAGAL") || upper.contains("ERROR")) {
                        val rePrefix = Regex("(?i)^Pelanggan\\s+\\S+,\\s*")
                        val reCs = Regex("(?i)\\s*CS\\s*:.*$")
                        val errMsg = reCs.replace(rePrefix.replace(text, ""), "").trim()
                        return Result.failure(Exception(errMsg.ifBlank { text }))
                    }

                    return Result.success(parseKvisionOutput(idPel, text))
                }
            }

            Result.failure(Exception("Timeout: Bot K-Vision belum membalas dalam 20 detik"))
        } catch (e: Exception) {
            Result.failure(Exception("Gagal cek K-Vision: ${e.message ?: "Error jaringan"}"))
        }
    }

    private fun parseKvisionOutput(idPel: String, text: String): TvPackageResult {
        val nama = Regex("(?i)Nama\\s*:\\s*([^\\n]+)").find(text)?.groupValues?.getOrNull(1)?.trim()
        val saldo = Regex("(?i)Saldo\\s*:\\s*([^\\n]+)").find(text)?.groupValues?.getOrNull(1)?.trim()
        val activation = Regex("(?i)Tgl aktivasi\\s*:\\s*([^\\n]+)").find(text)?.groupValues?.getOrNull(1)?.trim()
            ?.ifBlank { "-" } ?: "-"

        val rePaket = Regex("^\\d+\\.\\s*(.+)$")
        val pakets = text.lines()
            .map { it.trim() }
            .mapNotNull { line -> rePaket.find(line)?.groupValues?.getOrNull(1)?.trim() }
            .map { raw ->
                val colonIdx = raw.indexOf(':')
                if (colonIdx != -1) {
                    PaketItem(
                        name = raw.substring(0, colonIdx).trim(),
                        detail = raw.substring(colonIdx + 1).trim().ifBlank { null }
                    )
                } else {
                    PaketItem(name = raw)
                }
            }

        return TvPackageResult(
            provider = "K-VISION",
            id = idPel,
            nama = nama?.ifBlank { null },
            saldo = saldo?.ifBlank { null },
            activation = activation,
            pakets = pakets
        )
    }

    private fun decodeHtmlEntities(s: String): String {
        return s.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
    }
}
