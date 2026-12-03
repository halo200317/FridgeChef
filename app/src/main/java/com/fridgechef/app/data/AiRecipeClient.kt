package com.fridgechef.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AiRecipeClient {

    private fun buildEndpoint(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return when {
            trimmed.endsWith("/chat/completions") -> trimmed
            else -> "$trimmed/chat/completions"
        }
    }

    suspend fun testConnection(config: ApiConfig): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalArgumentException("请先填写 Base URL、API Key 和模型名称"))
        }
        callChatCompletions(
            config = config,
            systemPrompt = "你是一个测试助手。",
            userPrompt = "请只回复：连接成功",
            temperature = 0.2,
            maxTokens = 32
        ).map { reply ->
            "连接成功！模型回复：${reply.take(60)}"
        }
    }

    suspend fun generateRecipes(
        config: ApiConfig,
        ingredients: List<String>,
        stylePreference: String,
        recentDishes: List<String>,
        extraNote: String
    ): Result<List<Recipe>> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("还没有配置 API Key，请先到下方“API 设置”页面填写。")
            )
        }
        if (ingredients.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("请先至少添加一种手头食材"))
        }

        val avoidText = if (recentDishes.isEmpty()) {
            "无"
        } else {
            recentDishes.distinct().take(10).joinToString("、")
        }
        val styleText = if (stylePreference == "不限") "口味不限，家常好吃即可" else stylePreference
        val extraText = if (extraNote.isBlank()) "无特殊要求" else extraNote.trim()

        val systemPrompt = """
            你是一位擅长中餐家常菜和创意料理的家庭主厨。
            请严格只输出合法的 JSON 数组（不要输出任何 Markdown 代码块标记以外的多余解释文字），数组包含 3 道不重样、美味且家庭厨房可实操的菜谱。
            每个 JSON 对象必须包含以下字段：
            - "name": 字符串，菜名
            - "style": 字符串，从 ["家常快手", "下饭香辣", "清淡少油", "汤羹暖胃"] 中选一个最贴切的
            - "cookTime": 字符串，例如 "15分钟"
            - "difficulty": 字符串，例如 "简单" 或 "中等"
            - "ingredients": 字符串数组，主料和配菜（尽量以用户现有食材为主，可少量搭配常见葱姜蒜或配菜）
            - "seasonings": 字符串数组，常见调味料及大概用量，例如 ["生抽 2勺", "盐 少许"]
            - "steps": 字符串数组，详细清晰的分步烹饪方式（火候、时间、关键动作）
            - "tips": 字符串，一句实用的好吃秘诀
        """.trimIndent()

        val userPrompt = """
            我手头现有的食材：${ingredients.joinToString("、")}
            口味/风格偏好：$styleText
            额外需求：$extraText
            最近吃过（请避开这些菜名，给我点新花样）：$avoidText
            
            请基于这些食材生成 3 道风格各异、好吃下饭的菜谱，直接返回 JSON 数组。
        """.trimIndent()

        callChatCompletions(
            config = config,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            temperature = 0.85,
            maxTokens = 2000
        ).mapCatching { rawText ->
            parseRecipesFromModelOutput(rawText)
        }
    }

    private fun parseRecipesFromModelOutput(rawText: String): List<Recipe> {
        var cleaned = rawText.trim()
        if (cleaned.startsWith("```")) {
            cleaned = cleaned
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .trim()
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.removeSuffix("```").trim()
            }
        }
        val startIndex = cleaned.indexOf('[')
        val endIndex = cleaned.lastIndexOf(']')
        if (startIndex == -1 || endIndex <= startIndex) {
            throw IllegalStateException("AI 返回格式不是预期的 JSON 数组，请重试一次。")
        }
        val jsonSlice = cleaned.substring(startIndex, endIndex + 1)
        val array = JSONArray(jsonSlice)
        val recipes = ArrayList<Recipe>(array.length())
        val baseTime = System.currentTimeMillis()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val parsed = Recipe.fromJson(obj).copy(
                id = "ai_${baseTime}_$i",
                isAiGenerated = true
            )
            if (parsed.steps.isNotEmpty()) {
                recipes.add(parsed)
            }
        }
        if (recipes.isEmpty()) {
            throw IllegalStateException("未能解析出有效的菜谱内容，请再试一次。")
        }
        return recipes
    }

    private fun callChatCompletions(
        config: ApiConfig,
        systemPrompt: String,
        userPrompt: String,
        temperature: Double,
        maxTokens: Int
    ): Result<String> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(buildEndpoint(config.baseUrl))
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
            }

            val body = JSONObject().apply {
                put("model", config.model.trim())
                put("temperature", temperature)
                put("max_tokens", maxTokens)
                put(
                    "messages",
                    JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", systemPrompt)
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", userPrompt)
                        })
                    }
                )
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()

            if (code !in 200..299) {
                val errMsg = extractErrorMessage(responseText, code)
                return Result.failure(RuntimeException(errMsg))
            }

            val root = JSONObject(responseText)
            val choices = root.optJSONArray("choices")
            val content = choices
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()

            if (content.isNullOrEmpty()) {
                Result.failure(RuntimeException("接口返回内容为空"))
            } else {
                Result.success(content)
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("请求失败：${e.localizedMessage ?: e.javaClass.simpleName}", e))
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractErrorMessage(raw: String, httpCode: Int): String {
        val serverMsg = try {
            JSONObject(raw).optJSONObject("error")?.optString("message")
                ?: JSONObject(raw).optString("message")
        } catch (_: Exception) {
            ""
        }
        val hint = when (httpCode) {
            401 -> "API Key 无效或未填写正确 (401)"
            403 -> "没有权限访问该模型或账号受限 (403)"
            404 -> "接口地址或模型名称不正确 (404)"
            429 -> "请求太频繁或免费额度已用完 (429)"
            else -> "服务器返回错误 ($httpCode)"
        }
        return if (serverMsg.isNotBlank()) "$hint：$serverMsg" else hint
    }
}
