package com.fridgechef.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.fridgechef.app.data.MatchedRecipe
import com.fridgechef.app.data.QUICK_INGREDIENTS
import com.fridgechef.app.data.Recipe
import com.fridgechef.app.data.STYLE_FILTERS
import com.fridgechef.app.ui.components.RecipeCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    selectedIngredients: List<String>,
    selectedStyle: String,
    avoidRecent: Boolean,
    extraAiNote: String,
    localMatches: List<MatchedRecipe>,
    aiRecipes: List<Recipe>,
    isGeneratingAi: Boolean,
    aiError: String?,
    isApiConfigured: Boolean,
    favoriteIds: Set<String>,
    favoriteNames: Set<String>,
    onAddIngredientsText: (String) -> Unit,
    onToggleQuickIngredient: (String) -> Unit,
    onRemoveIngredient: (String) -> Unit,
    onClearIngredients: () -> Unit,
    onSelectStyle: (String) -> Unit,
    onToggleAvoidRecent: (Boolean) -> Unit,
    onChangeExtraAiNote: (String) -> Unit,
    onShuffleLocal: () -> Unit,
    onPickBlindBox: () -> Unit,
    onGenerateAi: () -> Unit,
    onGoToSettings: () -> Unit,
    onOpenRecipe: (Recipe) -> Unit,
    onToggleFavorite: (Recipe) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showAllQuickIngredients by remember { mutableStateOf(false) }

    val submitInput = {
        if (inputText.isNotBlank()) {
            onAddIngredientsText(inputText)
            inputText = ""
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "冰箱里现在有什么？",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedIngredients.isNotEmpty()) {
                            TextButton(onClick = onClearIngredients) {
                                Text("清空 (${selectedIngredients.size})")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("输入食材，如：鸡蛋 西红柿 土豆") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitInput() }),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = submitInput,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "添加")
                        }
                    }

                    if (selectedIngredients.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectedIngredients.forEach { ing ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveIngredient(ing) },
                                    label = { Text(ing) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "移除",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "快捷点选常用食材",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { showAllQuickIngredients = !showAllQuickIngredients }) {
                            Text(if (showAllQuickIngredients) "收起" else "展开更多")
                        }
                    }

                    val displayedQuick = if (showAllQuickIngredients) {
                        QUICK_INGREDIENTS
                    } else {
                        QUICK_INGREDIENTS.take(10)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        displayedQuick.forEach { item ->
                            val isSelected = selectedIngredients.any { it.equals(item, ignoreCase = true) }
                            FilterChip(
                                selected = isSelected,
                                onClick = { onToggleQuickIngredient(item) },
                                label = { Text(item) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    STYLE_FILTERS.forEach { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { onSelectStyle(style) },
                            label = { Text(style) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "防重复：避开近3天做过的菜",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "在菜谱里点“今天做这道”即可记录",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = avoidRecent,
                        onCheckedChange = onToggleAvoidRecent
                    )
                }

                OutlinedTextField(
                    value = extraAiNote,
                    onValueChange = onChangeExtraAiNote,
                    label = { Text("给 AI 的额外要求（可选）") },
                    placeholder = { Text("例如：不要太辣、只有微波炉、15分钟搞定") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (isApiConfigured) {
                                onGenerateAi()
                            } else {
                                onGoToSettings()
                            }
                        },
                        enabled = !isGeneratingAi,
                        modifier = Modifier.weight(1.25f)
                    ) {
                        if (isGeneratingAi) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI 创作中...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isApiConfigured) "AI 现编新菜" else "去填 API Key")
                        }
                    }

                    FilledTonalButton(
                        onClick = onShuffleLocal,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("换一批")
                    }

                    OutlinedButton(
                        onClick = onPickBlindBox,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "盲盒随机",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (aiError != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = aiError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        TextButton(onClick = onGoToSettings) {
                            Text("检查 API 设置")
                        }
                    }
                }
            }
        }

        if (aiRecipes.isNotEmpty()) {
            item {
                Text(
                    text = "AI 为你现编的新菜谱（可点开查看详情并收藏）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(aiRecipes, key = { it.id }) { recipe ->
                val isFav = favoriteIds.contains(recipe.id) || favoriteNames.contains(recipe.name)
                RecipeCard(
                    recipe = recipe,
                    isFavorite = isFav,
                    onClick = { onOpenRecipe(recipe) },
                    onToggleFavorite = { onToggleFavorite(recipe) }
                )
            }
        }

        item {
            val headerTitle = if (selectedIngredients.isEmpty()) {
                "本地精选推荐（离线可用 · ${localMatches.size} 道）"
            } else {
                "本地菜谱匹配（${localMatches.size} 道）"
            }
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (localMatches.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "本地菜谱里暂时没有匹配到这些食材的组合。",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "可以点击上方“AI 现编新菜”让大模型帮你自由发挥，或者减少/更换筛选条件试试。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(localMatches, key = { it.recipe.id }) { matched ->
                val isFav = favoriteIds.contains(matched.recipe.id) || favoriteNames.contains(matched.recipe.name)
                RecipeCard(
                    recipe = matched.recipe,
                    isFavorite = isFav,
                    matchedInfo = matched,
                    onClick = { onOpenRecipe(matched.recipe) },
                    onToggleFavorite = { onToggleFavorite(matched.recipe) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
