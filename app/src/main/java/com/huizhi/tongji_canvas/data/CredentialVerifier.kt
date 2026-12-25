package com.huizhi.tongji_canvas.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class VerifiedAccount(val name: String, val studentId: String) {
    val displayName: String get() = "$name($studentId)"
}

sealed interface VerificationResult {
    data class Verified(val account: VerifiedAccount) : VerificationResult
    data object Invalid : VerificationResult
    data object NetworkError : VerificationResult
}

object CredentialVerifier {
    private const val DUMMY_TOKEN =
        "00000000000000000000000000000000_NORMAL_00000000000000000000000000000000"
    const val PROBE_URL =
        "https://canvas.tongji.edu.cn/lms/mobile/forscan?courseCode=117029&rollCallToken=$DUMMY_TOKEN"

    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()
    private val namePattern = Regex("""签到人员\s*[:：]\s*([^\s<&"'，,;；]+)""")
    private val idPattern = Regex("""学号\s*/\s*工号\s*[:：]\s*([0-9A-Za-z]{4,20})""")

    suspend fun verifyDetailed(rawCookie: String): VerificationResult = withContext(Dispatchers.IO) {
        val cookie = rawCookie.trim().removePrefix("Cookie:").trim()
        if (cookie.isEmpty()) return@withContext VerificationResult.Invalid
        val request = Request.Builder()
            .url(PROBE_URL)
            .header("Cookie", if (cookie.contains("=")) cookie else "_canvas_middle_session=$cookie")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13; SM-G998B) AppleWebKit/537.36 Chrome/139.0.0.0 Mobile Safari/537.36")
            .get()
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.code in 300..399 || response.code == 401 || response.code == 403) {
                    return@withContext VerificationResult.Invalid
                }
                if (response.code == 404) return@withContext VerificationResult.Invalid
                if (!response.isSuccessful) return@withContext VerificationResult.NetworkError
                val body = response.body?.string().orEmpty()
                val text = body
                    .replace(Regex("<[^>]+>"), " ")
                    .replace("&nbsp;", " ")
                val name = namePattern.find(text)?.groupValues?.get(1)
                val id = idPattern.find(text)?.groupValues?.get(1)
                if (name != null && id != null) VerificationResult.Verified(VerifiedAccount(name, id))
                else VerificationResult.Invalid
            }
        } catch (e: IOException) {
            VerificationResult.NetworkError
        }
    }

    suspend fun verify(rawCookie: String): VerifiedAccount? =
        (verifyDetailed(rawCookie) as? VerificationResult.Verified)?.account
}
