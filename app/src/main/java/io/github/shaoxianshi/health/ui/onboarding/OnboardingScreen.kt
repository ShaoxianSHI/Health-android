package io.github.shaoxianshi.health.ui.onboarding

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.ui.HealthUiState
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.IconBadge
import io.github.shaoxianshi.health.ui.components.Pill
import io.github.shaoxianshi.health.ui.theme.MetricColors

@Composable
fun OnboardingScreen(
    state: HealthUiState,
    onConnect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var apiKey by rememberSaveable { mutableStateOf("") }
    var masked by rememberSaveable { mutableStateOf(true) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    var pasteHint by rememberSaveable { mutableStateOf<String?>(null) }
    val connecting = state.onboardingConnecting
    val context = LocalContext.current

    fun pasteFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val raw = clipboard?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
        val clean = raw.orEmpty().filterNot { it.isWhitespace() }
        if (clean.isNotEmpty()) {
            apiKey = clean.take(MAX_API_KEY_INPUT_LENGTH)
            pasteHint = "已从剪贴板粘贴 ${apiKey.length} 个字符，可点击眼睛图标核对。"
        } else {
            pasteHint = "剪贴板里没有可粘贴的文本，请先复制完整的 API Key。"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.MonitorHeart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "健康",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (state.onboardingCanDismiss) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "取消更换 API Key")
                }
            }
        }

        Spacer(Modifier.height(34.dp))
        Text(
            text = if (state.onboardingCanDismiss) "更换 Garmin\nAPI Key" else "把佳明数据，\n看得更清楚。",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            lineHeight = 42.sp,
            letterSpacing = (-0.6).sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "连接你的 Garmin Connect 个人数据。只读同步，本机加密保存，不经过任何第三方服务器。",
            style = MaterialTheme.typography.bodyLarge,
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OnboardingBadge("只读同步")
            OnboardingBadge("本机加密")
            OnboardingBadge("直连 Garmin")
        }

        if (state.onboardingNotice != null) {
            Spacer(Modifier.height(18.dp))
            NoticeBanner(
                text = state.onboardingNotice,
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
                icon = Icons.Default.Info,
            )
        }

        Spacer(Modifier.height(22.dp))
        HealthCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp),
        ) {
            Text(
                text = "GARMIN PERSONAL API KEY",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.3.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "粘贴你的个人 API Key",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = apiKey,
                onValueChange = {
                    if (it.length <= MAX_API_KEY_INPUT_LENGTH) {
                        apiKey = it
                        pasteHint = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !connecting,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("API Key") },
                placeholder = { Text("GCDC_…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                // 不用 PasswordVisualTransformation / KeyboardType.Password：
                // 那会让系统把它当密码框，部分输入法切到安全键盘并禁止粘贴。
                // 这里用普通 ASCII 输入 + 自绘掩码，既保留视觉遮蔽又允许长按粘贴。
                visualTransformation = if (masked) ApiKeyMaskTransformation else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (apiKey.isNotBlank() && !connecting) onConnect(apiKey) },
                ),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { pasteFromClipboard() },
                            enabled = !connecting,
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "从剪贴板粘贴 API Key",
                            )
                        }
                        IconButton(onClick = { masked = !masked }) {
                            Icon(
                                imageVector = if (masked) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (masked) "显示 API Key" else "隐藏 API Key",
                            )
                        }
                    }
                },
                supportingText = {
                    Text(
                        text = pasteHint ?: "点右侧的粘贴图标，或长按输入框粘贴完整 Key（以 GCDC_ 开头）。",
                    )
                },
            )

            if (state.onboardingError != null) {
                Spacer(Modifier.height(8.dp))
                NoticeBanner(
                    text = state.onboardingError,
                    container = MaterialTheme.colorScheme.errorContainer,
                    content = MaterialTheme.colorScheme.onErrorContainer,
                    icon = Icons.Default.ErrorOutline,
                )
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onConnect(apiKey) },
                enabled = apiKey.isNotBlank() && !connecting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                if (connecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("正在连接 Garmin…", fontWeight = FontWeight.SemiBold)
                } else {
                    Text("连接并同步", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Key 仅保存在这台设备的 Android Keystore 中，只用于向 Garmin 官方接口换取 24 小时访问令牌。",
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        HealthCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showGuide = !showGuide },
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Default.Key, tint = MetricColors.intensity)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "如何获取 Personal API Key？",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "大约 1 分钟，在 Garmin Connect 网页版完成",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (showGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (showGuide) "收起" else "展开",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showGuide) {
                Spacer(Modifier.height(14.dp))
                GuideStep(1, "用浏览器打开 connect.garmin.com 并登录你的账号。")
                GuideStep(2, "点击右上角头像 › 帐户设置 › Personal API Key。")
                GuideStep(3, "选择有效期并创建 Key。Key 只显示一次，请立即复制。")
                GuideStep(4, "回到这里粘贴并连接；API Key 可随时在 Garmin 官网撤销。")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "v0.1 连接的是 Garmin 国际区接口（personal.connectapi.garmin.com）。Garmin 中国大陆区账号使用独立端点，暂未支持。",
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "本应用与 Garmin 没有关联，也不是医疗器械；展示内容不构成医疗建议。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun OnboardingBadge(text: String) {
    Pill(
        text = text,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
}

@Composable
private fun NoticeBanner(
    text: String,
    container: Color,
    content: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = content,
            )
        }
    }
}

@Composable
private fun GuideStep(number: Int, text: String) {
    Row(
        modifier = Modifier.padding(bottom = 9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

private const val MAX_API_KEY_INPUT_LENGTH = 512

/**
 * 仅用于显示的掩码变换：长度与原文一一对应，光标映射保持恒等。
 * 它不是系统意义上的密码输入框，因此输入法不会禁用粘贴。
 */
private object ApiKeyMaskTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = AnnotatedString("•".repeat(text.text.length)),
            offsetMapping = OffsetMapping.Identity,
        )
    }
}
