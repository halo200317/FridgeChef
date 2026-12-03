package com.fridgechef.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

class RecipeRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("fridge_chef_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_FAVORITES = "favorite_recipes_json"
        private const val KEY_HISTORY = "cooking_history_json"
        private const val KEY_API_BASE_URL = "api_base_url"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_API_MODEL = "api_model"
        private const val THREE_DAYS_MILLIS = 3L * 24 * 60 * 60 * 1000
    }

    private val ingredientAliases = mapOf(
        "番茄" to "西红柿",
        "西红柿" to "西红柿",
        "马铃薯" to "土豆",
        "洋芋" to "土豆",
        "猪肉" to "五花肉",
        "瘦肉" to "五花肉",
        "五花肉" to "五花肉",
        "大白菜" to "白菜",
        "小白菜" to "白菜",
        "卷心菜" to "包菜",
        "圆白菜" to "包菜",
        "甘蓝" to "包菜",
        "鸡肉" to "鸡胸肉",
        "鸡翅中" to "鸡翅",
        "大虾" to "虾仁",
        "鲜虾" to "虾仁",
        "牛腩" to "牛肉",
        "肥牛卷" to "肥牛",
        "火腿肠" to "火腿",
        "午餐肉" to "火腿",
        "挂面" to "面条",
        "鲜面条" to "面条",
        "剩饭" to "米饭"
    )

    private fun normalizeIngredient(raw: String): String {
        val cleaned = raw.trim().lowercase()
        return ingredientAliases[cleaned] ?: cleaned
    }

    private fun ingredientMatches(userIngredient: String, recipeIngredient: String): Boolean {
        val u = normalizeIngredient(userIngredient)
        val r = normalizeIngredient(recipeIngredient)
        if (u.isEmpty() || r.isEmpty()) return false
        return u == r || r.contains(u) || u.contains(r)
    }

    fun loadBuiltInRecipes(): List<Recipe> {
        return try {
            val jsonText = context.assets.open("recipes.json").bufferedReader().use { it.readText() }
            val array = JSONArray(jsonText)
            buildList {
                for (i in 0 until array.length()) {
                    add(Recipe.fromJson(array.getJSONObject(i)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadFavorites(): List<Recipe> {
        val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    add(Recipe.fromJson(array.getJSONObject(i)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveFavorite(recipe: Recipe) {
        val current = loadFavorites().toMutableList()
        if (current.none { it.id == recipe.id || it.name == recipe.name }) {
            current.add(0, recipe)
            persistFavorites(current)
        }
    }

    fun removeFavorite(recipeId: String) {
        val updated = loadFavorites().filterNot { it.id == recipeId }
        persistFavorites(updated)
    }

    private fun persistFavorites(list: List<Recipe>) {
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_FAVORITES, array.toString()).apply()
    }

    fun loadHistory(): List<CookingHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    add(CookingHistoryEntry.fromJson(array.getJSONObject(i)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun recordCooked(recipe: Recipe) {
        val current = loadHistory().toMutableList()
        current.add(
            0,
            CookingHistoryEntry(
                recipeId = recipe.id,
                recipeName = recipe.name,
                cookedAtMillis = System.currentTimeMillis()
            )
        )
        val trimmed = current.take(30)
        val array = JSONArray()
        trimmed.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun loadApiConfig(): ApiConfig {
        val defaults = ApiConfig()
        return ApiConfig(
            baseUrl = prefs.getString(KEY_API_BASE_URL, defaults.baseUrl) ?: defaults.baseUrl,
            apiKey = prefs.getString(KEY_API_KEY, defaults.apiKey) ?: defaults.apiKey,
            model = prefs.getString(KEY_API_MODEL, defaults.model) ?: defaults.model
        )
    }

    fun saveApiConfig(config: ApiConfig) {
        prefs.edit()
            .putString(KEY_API_BASE_URL, config.baseUrl.trim())
            .putString(KEY_API_KEY, config.apiKey.trim())
            .putString(KEY_API_MODEL, config.model.trim())
            .apply()
    }

    fun getAllLocalRecipes(): List<Recipe> {
        val builtIn = loadBuiltInRecipes()
        val favorites = loadFavorites()
        val merged = LinkedHashMap<String, Recipe>()
        favorites.forEach { merged[it.name] = it }
        builtIn.forEach { if (!merged.containsKey(it.name)) merged[it.name] = it }
        return merged.values.toList()
    }

    fun matchLocalRecipes(
        selectedIngredients: List<String>,
        styleFilter: String,
        avoidRecent: Boolean,
        shuffleSeed: Int = 0
    ): List<MatchedRecipe> {
        val now = System.currentTimeMillis()
        val recentNames = loadHistory()
            .filter { now - it.cookedAtMillis <= THREE_DAYS_MILLIS }
            .map { it.recipeName }
            .toSet()

        val allRecipes = getAllLocalRecipes()
        val styleFiltered = if (styleFilter == "不限") {
            allRecipes
        } else {
            allRecipes.filter { it.style == styleFilter }
        }

        val candidates = styleFiltered.map { recipe ->
            val matched = recipe.ingredients.filter { req ->
                selectedIngredients.any { userIng -> ingredientMatches(userIng, req) }
            }
            val missing = recipe.ingredients.filterNot { req ->
                selectedIngredients.any { userIng -> ingredientMatches(userIng, req) }
            }
            MatchedRecipe(
                recipe = recipe,
                matchedIngredients = matched,
                missingIngredients = missing,
                recentlyCooked = recentNames.contains(recipe.name)
            )
        }.let { list ->
            if (selectedIngredients.isEmpty()) {
                list
            } else {
                list.filter { it.matchedIngredients.isNotEmpty() }
            }
        }.let { list ->
            if (avoidRecent) {
                val nonRecent = list.filterNot { it.recentlyCooked }
                nonRecent.ifEmpty { list }
            } else {
                list
            }
        }

        val random = Random(shuffleSeed)
        return candidates.sortedWith(
            compareByDescending<MatchedRecipe> {
                if (selectedIngredients.isEmpty()) 0 else it.matchedIngredients.size
            }
                .thenByDescending { it.matchScore }
                .thenBy { it.missingIngredients.size }
                .thenBy { if (it.recentlyCooked) 1 else 0 }
                .thenBy { random.nextInt() }
        )
    }

    fun pickRandomBlindBox(
        selectedIngredients: List<String>,
        styleFilter: String,
        avoidRecent: Boolean
    ): MatchedRecipe? {
        val pool = matchLocalRecipes(
            selectedIngredients = selectedIngredients,
            styleFilter = styleFilter,
            avoidRecent = avoidRecent,
            shuffleSeed = Random.nextInt()
        )
        val topPool = if (selectedIngredients.isNotEmpty() && pool.size > 5) {
            pool.take(5)
        } else {
            pool
        }
        return topPool.randomOrNull()
    }
}
