package com.moebook.app.ui

import com.moebook.app.i18n.Loc
import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moebook.app.MoebookViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class Quote(val text: String, val source: String)

@Composable
fun DrawerPanel(
    vm: MoebookViewModel,
    current: Screen,
    onNavigate: (Screen) -> Unit,
) {
    val fallbackQuote = Quote(
        tr("一定要爱着点什么，恰似草木对光阴的钟情。"),
        tr("—— 汪曾祺《人间草木》"),
    )
    var quote by remember(Loc.language) { mutableStateOf(fallbackQuote) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh) {
        fetchHitokoto()?.let { quote = it }
    }
    ModalDrawerSheet(
        modifier = Modifier.width(310.dp),
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(path = vm.settings.avatarPath, name = vm.settings.nickname, size = 58.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = vm.settings.nickname,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = trf(
                            "已连续阅读 %1\$s 天 · 正在读 %2\$s 本",
                            readingStreak(vm.dailySeconds),
                            vm.books.count { it.lastOpenedAt > 0L && !it.isFinished },
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.surface,
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tr("一言 API"),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { refresh++ },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = tr("刷新一言"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    Text(
                        text = quote.text,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        lineHeight = 25.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = quote.source,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.End),
                    )
                }
            }

            SectionLabel(tr("阅读空间"), modifier = Modifier.padding(top = 14.dp))
            DrawerItem(
                label = tr("书库"),
                count = vm.books.size,
                icon = Icons.Outlined.LibraryBooks,
                selected = current is Screen.Library,
                onClick = { onNavigate(Screen.Library) },
            )
            DrawerItem(
                label = tr("摘记"),
                count = vm.notes.size,
                icon = Icons.Outlined.Notes,
                selected = current is Screen.Notes,
                onClick = { onNavigate(Screen.Notes) },
            )
            DrawerItem(
                label = tr("统计"),
                icon = Icons.Outlined.BarChart,
                selected = current is Screen.Stats,
                onClick = { onNavigate(Screen.Stats) },
            )
            DrawerItem(
                label = tr("设置"),
                icon = Icons.Outlined.Settings,
                selected = current is Screen.Settings,
                onClick = { onNavigate(Screen.Settings) },
            )

            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MoebookColors.success,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(tr("本地优先 · 不收集阅读记录"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Text(
                text = trf("萌书-Moebook v%1\$s", com.moebook.app.BuildConfig.VERSION_NAME),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 18.dp),
            )
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    count: Int? = null,
) {
    NavigationDrawerItem(
        label = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (count != null) {
                    Text(
                        text = count.toString(),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
        },
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 28.dp, bottomEnd = 28.dp, bottomStart = 16.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

private suspend fun fetchHitokoto(): Quote? = withContext(Dispatchers.IO) {
    runCatching {
        val connection = (URL("https://v1.hitokoto.cn/?encode=json&c=d").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4500
            readTimeout = 4500
            setRequestProperty("User-Agent", "Moebook/1.0 (Android)")
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(text)
            val content = json.optString("hitokoto").trim()
            if (content.isBlank()) return@runCatching null
            val from = json.optString("from").trim()
            val who = json.optString("from_who").trim()
            val source = when {
                who.isNotBlank() && from.isNotBlank() -> "—— $who《$from》"
                from.isNotBlank() -> "—— 《$from》"
                else -> tr("—— 一言")
            }
            Quote(content, source)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}
