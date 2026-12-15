package com.moebook.app.ui

import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moebook.app.MoebookViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.ceil

private enum class HeatLevel { NONE, LOW, MID, HIGH, MAX }

private data class HeatDay(
    val date: LocalDate?,
    val minutes: Int,
    val height: Dp,
    val level: HeatLevel,
)

@Composable
fun StatsScreen(
    vm: MoebookViewModel,
    onOpenDrawer: () -> Unit,
) {
    val today = LocalDate.now()
    val yearMonth = YearMonth.from(today)
    val todaySeconds = vm.dailySeconds[today.toString()] ?: 0L
    val todayMinutes = (todaySeconds / 60).toInt()
    val goal = vm.settings.goalMinutes.coerceAtLeast(1)
    val progress = (todaySeconds / 60f / goal).coerceIn(0f, 1f)
    val remaining = (goal - todayMinutes).coerceAtLeast(0)

    val monthDays = rememberMonthDays(vm, yearMonth, today)
    val monthReadDays = monthDays.count { (it.minutes > 0) }
    val longestMinutes = monthDays.maxOfOrNull { it.minutes } ?: 0
    val activeDays = vm.dailySeconds.values.count { it > 0 }
    val totalSeconds = vm.dailySeconds.values.sum()
    val averageMinutes = if (activeDays > 0) (totalSeconds / activeDays / 60).toInt() else 0
    val finishedCount = vm.books.count { it.isFinished }

    AppBackground {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                nickname = vm.settings.nickname,
                avatarPath = vm.settings.avatarPath,
                onOpenDrawer = onOpenDrawer,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("阅读统计"),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = trf("%1\$s 年 %2\$s 月", yearMonth.year, yearMonth.monthValue),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
                    .padding(top = 4.dp, bottom = 18.dp),
            ) {
                // 今日阅读
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2F6A57), Color(0xFF234E41)),
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFC6E6D3),
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(tr("今日阅读"), color = Color(0xFFFFFDF8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = trf(
                                    "%1\$s 月 %2\$s 日 · %3\$s",
                                    today.monthValue,
                                    today.dayOfMonth,
                                    weekdayLabel(today.dayOfWeek),
                                ),
                                color = Color(0xCCFFFDF8),
                                fontSize = 12.sp,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = todayMinutes.toString(),
                                color = Color(0xFFFFFDF8),
                                fontSize = 48.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 58.sp,
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = tr("分钟"),
                                color = Color(0xCCFFFDF8),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x33FFFDF8)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFF1DCB7), Color(0xFFFFF3DB)))),
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = trf("每日目标 %1\$s 分钟", goal) + if (remaining > 0) {
                                    trf(" · 还差 %1\$s 分钟", remaining)
                                } else {
                                    tr(" · 已达成")
                                },
                                color = Color(0xCCFFFDF8),
                                fontSize = 12.sp,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                color = Color(0xFFFFF3DB),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // 月热力
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(tr("阅读热力"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = trf("已读 %1\$s 天 · 最长 %2\$s 分钟", monthReadDays, longestMinutes),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth()) {
                            listOf(tr("一"), tr("二"), tr("三"), tr("四"), tr("五"), tr("六"), tr("日")).forEach {
                                Text(
                                    text = it,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            monthDays.chunked(7).forEach { week ->
                                Row(Modifier.fillMaxWidth()) {
                                    week.forEach { day ->
                                        HeatCell(
                                            day = day,
                                            isToday = day.date == today,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(tr("少"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Spacer(Modifier.width(4.dp))
                            listOf(4.dp, 7.dp, 10.dp, 13.dp, 16.dp).forEachIndexed { index, h ->
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .width(6.dp)
                                        .height(h)
                                        .clip(RoundedCornerShape(3.dp, 3.dp, 1.dp, 1.dp))
                                        .background(levelColor(index)),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(tr("多"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }

                // 四个指标
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = tr("总阅读时长"),
                        value = if (totalSeconds < 3600) {
                            (totalSeconds / 60).toString()
                        } else {
                            formatHoursDecimal(totalSeconds)
                        },
                        unit = if (totalSeconds < 3600) tr("分钟") else tr("小时"),
                        icon = Icons.Outlined.Schedule,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = tr("日均阅读"),
                        value = averageMinutes.toString(),
                        unit = tr("分钟"),
                        icon = Icons.Outlined.CalendarMonth,
                        modifier = Modifier.weight(1f),
                        accent = true,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = tr("藏书总数"),
                        value = vm.books.size.toString(),
                        unit = tr("本"),
                        icon = Icons.Outlined.LibraryBooks,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = tr("已读完"),
                        value = finishedCount.toString(),
                        unit = tr("本"),
                        icon = Icons.Outlined.CheckCircle,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberMonthDays(
    vm: MoebookViewModel,
    yearMonth: YearMonth,
    today: LocalDate,
): List<HeatDay> {
    val first = yearMonth.atDay(1)
    val totalDays = yearMonth.lengthOfMonth()
    val offset = first.dayOfWeek.value - 1
    val maxMinutes = (1..totalDays).maxOfOrNull { day ->
        val date = yearMonth.atDay(day)
        if (date.isAfter(today)) 0 else (vm.dailySeconds[date.toString()] ?: 0L).div(60).toInt()
    }?.coerceAtLeast(1) ?: 1
    val totalCells = ((offset + totalDays + 6) / 7) * 7
    return (0 until totalCells).map { index ->
        val dayOfMonth = index - offset + 1
        if (dayOfMonth !in 1..totalDays) {
            HeatDay(null, 0, 2.dp, HeatLevel.NONE)
        } else {
            val date = yearMonth.atDay(dayOfMonth)
            val minutes = if (date.isAfter(today)) 0 else ((vm.dailySeconds[date.toString()] ?: 0L) / 60).toInt()
            val ratio = minutes.toFloat() / maxMinutes
            val level = when {
                minutes <= 0 -> HeatLevel.NONE
                ratio <= 0.25f -> HeatLevel.LOW
                ratio <= 0.5f -> HeatLevel.MID
                ratio <= 0.75f -> HeatLevel.HIGH
                else -> HeatLevel.MAX
            }
            val height = if (minutes <= 0) 2.dp else (4 + ceil(ratio * 15).toInt()).coerceAtMost(19).dp
            HeatDay(date, minutes, height, level)
        }
    }
}

@Composable
private fun HeatCell(day: HeatDay, isToday: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.height(33.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (day.date == null) {
            Box(Modifier.height(2.dp))
        } else {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(day.height)
                    .clip(RoundedCornerShape(5.dp, 5.dp, 3.dp, 3.dp))
                    .background(levelColor(day.level.ordinal))
                    .then(
                        if (isToday) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(5.dp, 5.dp, 3.dp, 3.dp)) else Modifier
                    ),
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = day.date.dayOfMonth.toString(),
                color = when {
                    isToday -> MaterialTheme.colorScheme.primary
                    day.date.isAfter(LocalDate.now()) -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontSize = 12.sp,
                lineHeight = 12.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun levelColor(index: Int): Color {
    val primary = MaterialTheme.colorScheme.primary
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    return when (index) {
        0 -> neutral.copy(alpha = 0.16f)
        1 -> primary.copy(alpha = 0.3f)
        2 -> primary.copy(alpha = 0.5f)
        3 -> primary.copy(alpha = 0.75f)
        else -> primary
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Box(Modifier.fillMaxWidth().height(82.dp).padding(horizontal = 14.dp, vertical = 12.dp)) {
            Column(Modifier.align(Alignment.CenterStart)) {
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(value, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 30.sp)
                    Spacer(Modifier.width(4.dp))
                    Text(unit, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (accent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accent) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun weekdayLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> tr("周一")
    DayOfWeek.TUESDAY -> tr("周二")
    DayOfWeek.WEDNESDAY -> tr("周三")
    DayOfWeek.THURSDAY -> tr("周四")
    DayOfWeek.FRIDAY -> tr("周五")
    DayOfWeek.SATURDAY -> tr("周六")
    DayOfWeek.SUNDAY -> tr("周日")
}
