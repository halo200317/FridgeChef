package com.fridgechef.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fridgechef.app.data.CookingHistoryEntry
import com.fridgechef.app.data.Recipe
import com.fridgechef.app.ui.components.RecipeCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedScreen(
    favorites: List<Recipe>,
    allLocalRecipes: List<Recipe>,
    history: List<CookingHistoryEntry>,
    favoriteIds: Set<String>,
    favoriteNames: Set<String>,
    onOpenRecipe: (Recipe) -> Unit,
    onToggleFavorite: (Recipe) -> Unit,
    onClearHistory: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("已收藏 (${favorites.size})") }
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("全部离线菜谱 (${allLocalRecipes.size})") }
            )
            FilterChip(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                label = { Text("做过记录 (${history.size})") }
            )
        }

        if (selectedTab != 2) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("按菜名或食材搜索...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (selectedTab) {
            0 -> {
                val filtered = favorites.filter {
                    query.isBlank() ||
                        it.name.contains(query, ignoreCase = true) ||
                        it.ingredients.any { ing -> ing.contains(query, ignoreCase = true) }
                }
                if (filtered.isEmpty()) {
                    EmptyNoticeCard(
                        title = if (favorites.isEmpty()) "还没有收藏任何菜谱" else "没有搜到匹配的收藏菜谱",
                        subtitle = "无论是本地菜谱还是 AI 现编的菜谱，点右上角爱心就可以永久保存在手机里离线查看。"
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filtered, key = { it.id }) { recipe ->
                            RecipeCard(
                                recipe = recipe,
                                isFavorite = true,
                                onClick = { onOpenRecipe(recipe) },
                                onToggleFavorite = { onToggleFavorite(recipe) }
                            )
                        }
                    }
                }
            }

            1 -> {
                val filtered = allLocalRecipes.filter {
                    query.isBlank() ||
                        it.name.contains(query, ignoreCase = true) ||
                        it.ingredients.any { ing -> ing.contains(query, ignoreCase = true) }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filtered, key = { it.id }) { recipe ->
                        val isFav = favoriteIds.contains(recipe.id) || favoriteNames.contains(recipe.name)
                        RecipeCard(
                            recipe = recipe,
                            isFavorite = isFav,
                            onClick = { onOpenRecipe(recipe) },
                            onToggleFavorite = { onToggleFavorite(recipe) }
                        )
                    }
                }
            }

            2 -> {
                if (history.isEmpty()) {
                    EmptyNoticeCard(
                        title = "还没有做菜记录",
                        subtitle = "在菜谱详情页点击“今天做这道”，系统就会记住你最近吃过什么，接下来推荐时会自动帮你避开重复！"
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "近3天做过的菜会自动降低推荐优先级",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onClearHistory) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("清空")
                        }
                    }
                    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(history) { item ->
                            val matchedRecipe = allLocalRecipes.firstOrNull {
                                it.id == item.recipeId || it.name == item.recipeName
                            }
                            ElevatedCard(
                                onClick = { if (matchedRecipe != null) onOpenRecipe(matchedRecipe) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = item.recipeName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Text(
                                        text = dateFormat.format(Date(item.cookedAtMillis)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNoticeCard(title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
