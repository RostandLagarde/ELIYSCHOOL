package com.eliyschool.data.remote

import com.eliyschool.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Error returned by the ELIYSCHOOL server, e.g. status 404 with code "invalid_code". */
class ApiException(val status: Int, val code: String) : IOException("HTTP $status: $code")

/**
 * Minimal JSON client for the ELIYSCHOOL server API (HTTPS only).
 * Uses HttpURLConnection, which also unpacks gzip responses transparently.
 */
class ApiClient(private val baseUrl: String = BuildConfig.API_BASE_URL) {

    suspend fun get(path: String, token: String? = null): JSONObject = request("GET", path, null, token)

    suspend fun post(path: String, body: JSONObject = JSONObject(), token: String? = null): JSONObject =
        request("POST", path, body, token)

    suspend fun delete(path: String, token: String? = null): JSONObject = request("DELETE", path, null, token)

    private suspend fun request(method: String, path: String, body: JSONObject?, token: String?): JSONObject =
        withContext(Dispatchers.IO) {
            val url = URL(baseUrl + path.trimStart('/'))
            require(url.protocol == "https") { "The API must use HTTPS" }
            val conn = url.openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 15_000
                conn.readTimeout = 45_000
                conn.useCaches = false
                conn.setRequestProperty("Accept", "application/json")
                if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                val status = conn.responseCode
                val stream = if (status in 200..299) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = if (raw.isBlank()) JSONObject() else runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                if (status !in 200..299) throw ApiException(status, json.optString("error", "http_$status"))
                json
            } finally {
                conn.disconnect()
            }
        }
}
