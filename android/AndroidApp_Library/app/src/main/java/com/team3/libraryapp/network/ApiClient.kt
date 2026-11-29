package com.team3.libraryapp.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object ApiClient {
    // 에뮬레이터용 기본 주소 (실기기 연결 시 PC의 로컬 IPv4로 변경)
    var BASE_URL = "http://10.0.2.2:8000"

    suspend fun getArray(path: String, params: Map<String, String?> = emptyMap()): JSONArray = withContext(Dispatchers.IO) {
        val raw = request("GET", buildUrl(path, params), null)
        JSONArray(raw)
    }

    suspend fun getObject(path: String, params: Map<String, String?> = emptyMap()): JSONObject = withContext(Dispatchers.IO) {
        val raw = request("GET", buildUrl(path, params), null)
        JSONObject(raw)
    }

    suspend fun postObject(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val raw = request("POST", BASE_URL + path, body.toString())
        JSONObject(raw)
    }

    private fun buildUrl(path: String, params: Map<String, String?>): String {
        val valid = params.filterValues { !it.isNullOrBlank() }
        if (valid.isEmpty()) return BASE_URL + path
        val q = valid.entries.joinToString("&") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value!!, "UTF-8")}"
        }
        return "$BASE_URL$path?$q"
    }

    private fun request(method: String, urlStr: String, jsonBody: String?): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("Accept", "application/json")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        if (jsonBody != null) {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        if (code !in 200..299) {
            val detail = try { JSONObject(text).optString("detail", text) } catch (_: Exception) { text }
            throw RuntimeException(detail.ifBlank { "서버 오류 ($code)" })
        }
        return text
    }
}
