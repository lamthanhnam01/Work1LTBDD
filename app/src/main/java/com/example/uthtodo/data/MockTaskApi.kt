package com.example.uthtodo.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class MockTaskApi {
    private val client = OkHttpClient.Builder()
        .callTimeout(12, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun list(token: String): List<Task> = TaskJson.decodeRemote(request(token, "GET"))

    suspend fun detail(token: String, id: Long): Task =
        TaskJson.readRemote(JSONObject(request(token, "GET", id)))

    suspend fun update(token: String, id: Long, task: Task) {
        val body = TaskJson.encodeUpdate(task).toRequestBody("application/json".toMediaType())
        request(token, "PATCH", id, body)
    }

    suspend fun delete(token: String, id: Long) {
        request(token, "DELETE", id)
    }

    private suspend fun request(
        token: String,
        method: String,
        id: Long? = null,
        body: RequestBody? = null
    ): String = withContext(Dispatchers.IO) {
        val url = "https://share.tryapps.store/mock/teach/tasks" + (id?.let { "/$it" } ?: "")
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .method(method, body)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw MockHttpException(response.code)
            response.body?.string().orEmpty()
        }
    }
}

class MockHttpException(val statusCode: Int) : IOException("HTTP $statusCode")
