package com.fridgechef.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.fridgechef.app.data.AiRecipeClient
import com.fridgechef.app.data.Recipe
import com.fridgechef.app.data.RecipeRepository
import com.fridgechef.app.ui.components.RecipeDetailDialog
import com.fridgechef.app.ui.screens.HomeScreen
import com.fridgechef.app.ui.screens.SavedScreen
import com.fridgechef.app.ui.screens.SettingsScreen
import com.fridgechef.app.ui.theme.FridgeChefTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FridgeChefTheme {
                FridgeChefApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FridgeChefApp() {
    val context = LocalContext.current
    val repository = remember { RecipeRepository(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableIntStateOf(0) }
    var selectedIngredients by remember { mutableStateOf(listOf<String>()) }
    var selectedStyle by remember { mutableStateOf("不限") }
    var avoidRecent by remember { mutableStateOf(true) }
    var extraAiNote by remember { mutableStateOf("") }
    var shuffleSeed by remember { mutableIntStateOf(0) }

    var favorites by remember { mutableStateOf(repository.loadFavorites()) }
    var history by remember { mutableStateOf(repository.loadHistory()) }
    var apiConfig by remember { mutableStateOf(repository.loadApiConfig()) }

    var aiRecipes by remember { mutableStateOf(listOf<Recipe>()) }
    var isGeneratingAi by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }

    var openedRecipe by remember { mutableStateOf<Recipe?>(null) }

    val allLocalRecipes = remember(favorites) { repository.getAllLocalRecipes() }
    val localMatches = remember(selectedIngredients, selectedStyle, avoidRecent, shuffleSeed, favorites, history) {
        repository.matchLocalRecipes(
            selectedIngredients = selectedIngredients,
            styleFilter = selectedStyle,
            avoidRecent = avoidRecent,
            shuffleSeed = shuffleSeed
        )
    }

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val favoriteNames = remember(favorites) { favorites.map { it.name }.toSet() }

    val toggleFavorite: (Recipe) -> Unit = { recipe ->
        val existing = favorites.firstOrNull { it.id == recipe.id || it.name == recipe.name }
        if (existing != null) {
            repository.removeFavorite(existing.id)
            favorites = repository.loadFavorites()
            scope.launch { snackbarHostState.showSnackbar("已取消收藏「${recipe.name}」") }
        } else {
            repository.saveFavorite(recipe)
            favorites = repository.loadFavorites()
            scope.launch { snackbarHostState.showSnackbar("已收藏「${recipe.name}」，离线也能看") }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = when (currentTab) {
                        0 -> "冰箱轻厨 · 今日吃什么"
                        1 -> "菜谱本与记录"
                        else -> "API 与模型设置"
                    }
                    Text(title)
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Rounded.Restaurant, contentDescription = null) },
                    label = { Text("找菜谱") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
                    label = { Text("菜谱本") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("API 设置") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> HomeScreen(
                    selectedIngredients = selectedIngredients,
                    selectedStyle = selectedStyle,
                    avoidRecent = avoidRecent,
                    extraAiNote = extraAiNote,
                    localMatches = localMatches,
                    aiRecipes = aiRecipes,
                    isGeneratingAi = isGeneratingAi,
                    aiError = aiError,
                    isApiConfigured = apiConfig.isConfigured,
                    favoriteIds = favoriteIds,
                    favoriteNames = favoriteNames,
                    onAddIngredientsText = { raw ->
                        val tokens = raw
                            .split(" ", "，", ",", "、", "\n", ";", "；")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        val merged = (selectedIngredients + tokens).distinct()
                        selectedIngredients = merged
                    },
                    onToggleQuickIngredient = { item ->
                        selectedIngredients = if (selectedIngredients.any { it.equals(item, ignoreCase = true) }) {
                            selectedIngredients.filterNot { it.equals(item, ignoreCase = true) }
                        } else {
                            selectedIngredients + item
                        }
                    },
                    onRemoveIngredient = { item ->
                        selectedIngredients = selectedIngredients.filterNot { it == item }
                    },
                    onClearIngredients = { selectedIngredients = emptyList() },
                    onSelectStyle = { selectedStyle = it },
                    onToggleAvoidRecent = { avoidRecent = it },
                    onChangeExtraAiNote = { extraAiNote = it },
                    onShuffleLocal = { shuffleSeed += 1 },
                    onPickBlindBox = {
                        val pick = repository.pickRandomBlindBox(
                            selectedIngredients = selectedIngredients,
                            styleFilter = selectedStyle,
                            avoidRecent = avoidRecent
                        )
                        if (pick != null) {
                            openedRecipe = pick.recipe
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("当前筛选下没有可抽的本地菜谱") }
                        }
                    },
                    onGenerateAi = {
                        isGeneratingAi = true
                        aiError = null
                        scope.launch {
                            val recentNames = if (avoidRecent) history.map { it.recipeName } else emptyList()
                            val result = AiRecipeClient.generateRecipes(
                                config = apiConfig,
                                ingredients = selectedIngredients,
                                stylePreference = selectedStyle,
                                recentDishes = recentNames,
                                extraNote = extraAiNote
                            )
                            isGeneratingAi = false
                            result.onSuccess { list ->
                                aiRecipes = list
                            }.onFailure { err ->
                                aiError = err.message ?: "生成失败，请检查网络或 API 设置"
                            }
                        }
                    },
                    onGoToSettings = { currentTab = 2 },
                    onOpenRecipe = { openedRecipe = it },
                    onToggleFavorite = toggleFavorite
                )

                1 -> SavedScreen(
                    favorites = favorites,
                    allLocalRecipes = allLocalRecipes,
                    history = history,
                    favoriteIds = favoriteIds,
                    favoriteNames = favoriteNames,
                    onOpenRecipe = { openedRecipe = it },
                    onToggleFavorite = toggleFavorite,
                    onClearHistory = {
                        repository.clearHistory()
                        history = emptyList()
                        scope.launch { snackbarHostState.showSnackbar("已清空做菜记录") }
                    }
                )

                2 -> SettingsScreen(
                    initialConfig = apiConfig,
                    onSaveConfig = { newConfig ->
                        repository.saveApiConfig(newConfig)
                        apiConfig = repository.loadApiConfig()
                        scope.launch { snackbarHostState.showSnackbar("API 设置已保存") }
                    }
                )
            }
        }
    }

    val currentDetail = openedRecipe
    if (currentDetail != null) {
        val isFav = favoriteIds.contains(currentDetail.id) || favoriteNames.contains(currentDetail.name)
        RecipeDetailDialog(
            recipe = currentDetail,
            userIngredients = selectedIngredients,
            isFavorite = isFav,
            onDismiss = { openedRecipe = null },
            onToggleFavorite = { toggleFavorite(currentDetail) },
            onMarkCooked = {
                repository.recordCooked(currentDetail)
                history = repository.loadHistory()
                openedRecipe = null
                scope.launch {
                    snackbarHostState.showSnackbar("已记录今天做了「${currentDetail.name}」，近期会自动避开重复")
                }
            }
        )
    }
}
