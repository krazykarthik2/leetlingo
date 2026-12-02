package com.leetlingo.app.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object BackendSyncClient {
    const val BASE_URL = "https://leetlingo.onrender.com"

    suspend fun syncProgress(
        userId: String,
        displayName: String,
        xp: Int,
        streak: Int,
        completedProblems: List<String>
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$BASE_URL/api/progress/$userId/sync")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val body = JSONObject().apply {
                put("displayName", displayName)
                put("xp", xp)
                put("streak", streak)
                put("completedProblems", JSONArray(completedProblems))
            }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            conn.responseCode in 200..299
        }.getOrDefault(false)
    }

    suspend fun submitVaultSolve(
        userId: String,
        problemSlug: String,
        problemTitle: String,
        difficulty: String,
        pattern: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$BASE_URL/api/submissions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val body = JSONObject().apply {
                put("userId", userId)
                put("problemSlug", problemSlug)
                put("problemTitle", problemTitle)
                put("difficulty", difficulty)
                put("pattern", pattern)
                put("source", "android")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            conn.responseCode in 200..299
        }.getOrDefault(false)
    }

    suspend fun fetchReels(): String? = fetchGet("/api/reels")

    suspend fun fetchConcepts(): String? = fetchGet("/api/concepts")

    suspend fun fetchWeaknesses(): String? = fetchGet("/api/weaknesses")

    suspend fun openOnLaptop(
        userId: String,
        leetCodeSlug: String,
        problemTitle: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$BASE_URL/api/open-on-laptop")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val body = JSONObject().apply {
                put("userId", userId)
                put("leetCodeSlug", leetCodeSlug)
                put("problemTitle", problemTitle)
            }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            conn.responseCode in 200..299
        }.getOrDefault(false)
    }

    suspend fun submitVaultSolve(
        userId: String,
        problemSlug: String,
        problemTitle: String,
        difficulty: String,
        pattern: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$BASE_URL/api/submissions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val body = JSONObject().apply {
                put("userId", userId)
                put("problemSlug", problemSlug)
                put("problemTitle", problemTitle)
                put("difficulty", difficulty)
                put("pattern", pattern)
                put("source", "android")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            conn.responseCode in 200..299
        }.getOrDefault(false)
    }

    private suspend fun fetchGet(path: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$BASE_URL$path")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        }.getOrNull()
    }
}
