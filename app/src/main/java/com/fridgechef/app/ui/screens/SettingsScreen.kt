package com.fridgechef.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.fridgechef.app.data.AiRecipeClient
import com.fridgechef.app.data.ApiConfig
import com.fridgechef.app.data.DEFAULT_API_PRESETS
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    initialConfig: ApiConfig,
    onSaveConfig: (ApiConfig) -> Unit
) {
    var baseUrl by remember(initialConfig) { mutableStateOf(initialConfig.baseUrl) }
    var apiKey by remember(initialConfig) { mutableStateOf(initialConfig.apiKey) }
    var model by remember(initialConfig) { mutableStateOf(initialConfig.model) }
    var showKey by remember { mutableStateOf(false) }

    var isTesting by remember { mutableStateOf(false) }
    var testResultText by remember { mutableStateOf<String?>(null) }
    var testSuccess by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "AI 菜谱 API 设置",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "快速选择常用平台（点击自动填入地址和模型）",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DEFAULT_API_PRESETS.forEach { preset ->
                        val selected = baseUrl.trim().trimEnd('/') == preset.baseUrl.trimEnd('/')
                        FilterChip(
                            selected = selected,
                            onClick = {
                                baseUrl = preset.baseUrl
                                model = preset.defaultModel
                                testResultText = null
                            },
                            label = { Text("${preset.name} (${preset.badge})") }
                        )
                    }
                }

                val currentPreset = DEFAULT_API_PRESETS.firstOrNull {
                    baseUrl.trim().trimEnd('/') == it.baseUrl.trimEnd('/')
                }
                if (currentPreset != null) {
                    Text(
                        text = currentPreset.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("API Base URL（OpenAI 兼容格式）") },
            placeholder = { Text("https://api.siliconflow.cn/v1") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("API Key") },
            placeholder = { Text("粘贴你的 sk-... 密钥") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showKey) "隐藏密钥" else "显示密钥"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            label = { Text("模型名称 (Model)") },
            placeholder = { Text("例如 Qwen/Qwen2.5-7B-Instruct 或 glm-4-flash") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val config = ApiConfig(baseUrl = baseUrl, apiKey = apiKey, model = model)
                    onSaveConfig(config)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("保存设置")
            }

            OutlinedButton(
                onClick = {
                    val config = ApiConfig(baseUrl = baseUrl, apiKey = apiKey, model = model)
                    onSaveConfig(config)
                    isTesting = true
                    testResultText = null
                    scope.launch {
                        val result = AiRecipeClient.testConnection(config)
                        isTesting = false
                        result.onSuccess { msg ->
                            testSuccess = true
                            testResultText = msg
                        }.onFailure { err ->
                            testSuccess = false
                            testResultText = err.message ?: "测试失败"
                        }
                    }
                },
                enabled = !isTesting,
                modifier = Modifier.weight(1f)
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("测试中...")
                } else {
                    Text("保存并测试连接")
                }
            }
        }

        if (testResultText != null) {
            Surface(
                color = if (testSuccess) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = testResultText.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (testSuccess) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "API 怎么获取？一定要花钱吗？",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "1. 不一定要花钱！例如“硅基流动”的 Qwen2.5-7B-Instruct、“智谱 BigModel”的 glm-4-flash，以及 Google Gemini 都有免费模型或免费额度，注册账号后在控制台创建一个 API Key 粘贴到上面就能用。\n" +
                        "2. 就算用付费模型（比如 DeepSeek），生成一次菜谱大约消耗 1000 个 token，算下来几厘钱一次，充几块钱可以用几百上千次。\n" +
                        "3. 你的 API Key 只保存在你自己的手机本地，不会上传到任何第三方服务器；即使不填 Key，本地内置菜谱也能正常离线使用。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
