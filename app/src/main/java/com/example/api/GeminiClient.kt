package com.example.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Sends the Lua code to Gemini and retrieves a structured security review and key check integration.
     */
    suspend fun analyzeAndProtectLua(luaCode: String): AnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is not set in credentials.")
            return@withContext AnalysisResult(
                error = "API key missing. Please insert your GEMINI_API_KEY in the Secrets panel."
            )
        }

        val systemPrompt = """
            You are an expert security engineer and Roblox Lua developer.
            Analyze the provided Lua script for vulnerabilities, backdoors, or unauthorized logic, and generate a secure wrapper integrating simulated whitelisting.
            Provide your response strictly in the following JSON format:
            {
              "vulnerabilities": ["vulnerability 1", "vulnerability 2"],
              "riskLevel": "Low" or "Medium" or "High",
              "protectionAdvise": "A paragraph explaining advice on how to secure this code.",
              "securedCode": "The fully formatted obfuscated and protected Luarmor/Aurora-style wrapped Roblox Lua code. Add comments showing security check, anti-temper, and custom encryption strings."
            }
            Do not include any markdown backticks outside of the JSON. Return only the raw JSON.
        """.trimIndent()

        val requestJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "Please analyze this Lua script:\n\n$luaCode")
                        })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemPrompt)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.2)
            })
        }

        val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
        val url = "$BASE_URL?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errMsg = response.body?.string() ?: "Unknown network error"
                    Log.e(TAG, "Gemini API Request Failed: $response - $errMsg")
                    return@withContext AnalysisResult(
                        error = "API Request failed (HTTP ${response.code}): $errMsg"
                    )
                }

                val bodyStr = response.body?.string() ?: ""
                val responseJson = JSONObject(bodyStr)
                val candidatesJson = responseJson.optJSONArray("candidates")
                val textResponse = candidatesJson?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")

                if (textResponse.isNullOrEmpty()) {
                    return@withContext AnalysisResult(error = "No output returned from AI.")
                }

                try {
                    val parsed = JSONObject(textResponse)
                    val vulnsArray = parsed.optJSONArray("vulnerabilities")
                    val vulns = valList(vulnsArray)

                    AnalysisResult(
                        vulnerabilities = vulns,
                        riskLevel = parsed.optString("riskLevel", "Medium"),
                        protectionAdvise = parsed.optString("protectionAdvise", "Obfuscation highly recommended."),
                        securedCode = parsed.optString("securedCode", luaCode)
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing JSON from Gemini: ${e.message}. Raw output: $textResponse")
                    // Fallback parse if Gemini did not strictly return JSON format
                    AnalysisResult(
                        vulnerabilities = listOf("Vulnerability check failed: Output parsing error."),
                        riskLevel = "Medium",
                        protectionAdvise = "Raw text output: $textResponse",
                        securedCode = luaCode
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network request error: ${e.message}", e)
            AnalysisResult(error = "Network error: ${e.message}")
        }
    }

    private fun valList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) {
            list.add(array.getString(i))
        }
        return list
    }
}

data class AnalysisResult(
    val vulnerabilities: List<String> = emptyList(),
    val riskLevel: String = "",
    val protectionAdvise: String = "",
    val securedCode: String = "",
    val error: String? = null
)
