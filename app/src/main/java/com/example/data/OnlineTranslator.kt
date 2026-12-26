package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class OnlineTranslator {

    suspend fun translate(text: String, fromLang: String, toLang: String): String =
        withContext(Dispatchers.IO) {
            val q = text.trim()
            if (q.isEmpty()) return@withContext ""

            // Primary: Google Translate GTX endpoint
            try {
                val encodedQ = URLEncoder.encode(q, "UTF-8")
                val encodedFrom = URLEncoder.encode(fromLang, "UTF-8")
                val encodedTo = URLEncoder.encode(toLang, "UTF-8")
                val url = "https://translate.googleapis.com/translate_a/single?client=gtx" +
                    "&sl=$encodedFrom&tl=$encodedTo&dt=t&q=$encodedQ"
                val body = httpGet(url)
                if (body != null) {
                    val root = JSONArray(body)
                    val first = root.optJSONArray(0)
                    if (first != null) {
                        val sb = StringBuilder()
                        for (i in 0 until first.length()) {
                            val part = first.optJSONArray(i)
                            if (part != null) {
                                sb.append(part.optString(0, ""))
                            }
                        }
                        val joined = sb.toString().trim()
                        if (joined.isNotEmpty()) return@withContext joined
                    }
                }
            } catch (_: Exception) {
            }

            // Fallback: MyMemory API
            try {
                val encodedQ = URLEncoder.encode(q, "UTF-8")
                val encodedPair = URLEncoder.encode("$fromLang|$toLang", "UTF-8")
                val url = "https://api.mymemory.translated.net/get?q=$encodedQ&langpair=$encodedPair"
                val body = httpGet(url)
                if (body != null) {
                    val root = JSONObject(body)
                    val txt = root.optJSONObject("responseData")
                        ?.optString("translatedText", "")
                        ?.trim()
                        .orEmpty()
                    if (txt.isNotEmpty() && !txt.startsWith("MYMEMORY WARNING")) {
                        return@withContext txt
                    }
                }
            } catch (_: Exception) {
            }

            ""
        }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
