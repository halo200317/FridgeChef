package com.fridgechef.app.data

import org.json.JSONArray
import org.json.JSONObject

data class Recipe(
    val id: String,
    val name: String,
    val style: String,
    val cookTime: String,
    val difficulty: String,
    val ingredients: List<String>,
    val seasonings: List<String>,
    val steps: List<String>,
    val tips: String = "",
    val isAiGenerated: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("style", style)
        put("cookTime", cookTime)
        put("difficulty", difficulty)
        put("ingredients", JSONArray(ingredients))
        put("seasonings", JSONArray(seasonings))
        put("steps", JSONArray(steps))
        put("tips", tips)
        put("isAiGenerated", isAiGenerated)
    }

    companion object {
        fun fromJson(obj: JSONObject): Recipe {
            return Recipe(
                id = obj.optString("id", "custom_${System.currentTimeMillis()}"),
                name = obj.optString("name", "未命名菜谱"),
                style = obj.optString("style", "家常菜"),
                cookTime = obj.optString("cookTime", "15分钟"),
                difficulty = obj.optString("difficulty", "简单"),
                ingredients = obj.optJSONArray("ingredients").toStringList(),
                seasonings = obj.optJSONArray("seasonings").toStringList(),
                steps = obj.optJSONArray("steps").toStringList(),
                tips = obj.optString("tips", ""),
                isAiGenerated = obj.optBoolean("isAiGenerated", false)
            )
        }
    }
}

fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    val result = ArrayList<String>(length())
    for (i in 0 until length()) {
        val value = optString(i).trim()
        if (value.isNotEmpty()) result.add(value)
    }
    return result
}

data class MatchedRecipe(
    val recipe: Recipe,
    val matchedIngredients: List<String>,
    val missingIngredients: List<String>,
    val recentlyCooked: Boolean
) {
    val matchScore: Float
        get() = if (recipe.ingredients.isEmpty()) 0f
        else matchedIngredients.size.toFloat() / recipe.ingredients.size.toFloat()
}

data class CookingHistoryEntry(
    val recipeId: String,
    val recipeName: String,
    val cookedAtMillis: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("recipeId", recipeId)
        put("recipeName", recipeName)
        put("cookedAtMillis", cookedAtMillis)
    }

    companion object {
        fun fromJson(obj: JSONObject): CookingHistoryEntry = CookingHistoryEntry(
            recipeId = obj.optString("recipeId"),
            recipeName = obj.optString("recipeName"),
            cookedAtMillis = obj.optLong("cookedAtMillis", 0L)
        )
    }
}

data class ApiConfig(
    val baseUrl: String = "https://api.siliconflow.cn/v1",
    val apiKey: String = "",
    val model: String = "Qwen/Qwen2.5-7B-Instruct"
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

data class ApiPreset(
    val name: String,
    val badge: String,
    val baseUrl: String,
    val defaultModel: String,
    val note: String
)

val DEFAULT_API_PRESETS = listOf(
    ApiPreset(
        name = "硅基流动",
        badge = "有免费模型",
        baseUrl = "https://api.siliconflow.cn/v1",
        defaultModel = "Qwen/Qwen2.5-7B-Instruct",
        note = "注册送额度，且 Qwen2.5-7B-Instruct 等小模型长期免费调用，国内直连快"
    ),
    ApiPreset(
        name = "智谱 BigModel",
        badge = "有免费模型",
        baseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModel = "glm-4-flash",
        note = "glm-4-flash 免费使用，中文菜谱效果好，国内直连无需代理"
    ),
    ApiPreset(
        name = "Google Gemini",
        badge = "免费额度",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-2.0-flash",
        note = "Google AI Studio 申请免费 Key，需手机网络能访问 Google"
    ),
    ApiPreset(
        name = "DeepSeek",
        badge = "极低价/新用户送额度",
        baseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
        note = "中文理解和菜谱创作能力强，充几块钱能用很久"
    )
)

val QUICK_INGREDIENTS = listOf(
    "鸡蛋", "西红柿", "土豆", "青椒", "五花肉", "鸡胸肉",
    "鸡腿", "豆腐", "茄子", "洋葱", "火腿", "面条",
    "米饭", "白菜", "虾仁", "牛肉", "排骨", "黄瓜",
    "木耳", "香菇", "胡萝卜", "肥牛", "包菜", "金针菇"
)

val STYLE_FILTERS = listOf(
    "不限", "家常快手", "下饭香辣", "清淡少油", "汤羹暖胃"
)
