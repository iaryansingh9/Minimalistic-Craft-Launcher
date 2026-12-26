package com.minimalistic.craftlauncher.ui.screentime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppCategory
import com.minimalistic.craftlauncher.data.model.DailyUsagePoint
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlin.math.roundToInt

@Composable
fun ScreenTimeScreen(
    usageSummary: UsageAnalyticsSummary,
    onBack: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onOpenSchedules: () -> Unit,
    onOpenNotificationFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var trendTab by remember { mutableIntStateOf(0) } // 0=Total, 1=Productivity, 2=Other apps
    var breakdownTab by remember { mutableIntStateOf(0) } // 0=Today, 1=7d, 2=30d
    var dailyViewEnabled by remember { mutableIntStateOf(0) } // 0=Daily

    val points = usageSummary.dailyPoints.ifEmpty {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").map {
            DailyUsagePoint(it, 0L, 0L, 0L)
        }
    }

    val chartValues = points.map { point ->
        when (trendTab) {
            1 -> point.productivityMs
            2 -> point.otherMs
            else -> point.totalMs
        }
    }
    val todayValue = chartValues.lastOrNull() ?: 0L

    val mostUsedList = when (breakdownTab) {
        1 -> usageSummary.sevenDayApps
        2 -> usageSummary.thirtyDayApps
        else -> usageSummary.todayApps
    }.filter { app ->
        when (trendTab) {
            1 -> app.category == AppCategory.PRODUCTIVITY
            2 -> app.category == AppCategory.OTHER
            else -> true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Screen time & usage",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!usageSummary.hasPermission) {
                item {
                    MinimalSectionCard(borderColor = MaterialTheme.colorScheme.outline) {
                        Text(
                            text = "Usage Access Needed",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Grant local PACKAGE_USAGE_STATS access to display your real daily trends, most used apps, and productivity split offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedPillButton(
                            text = "GRANT USAGE ACCESS",
                            filled = true,
                            onClick = onGrantUsageAccess,
                        )
                    }
                }
            }

            // Usage Trends Line Chart Card
            item {
                MinimalSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "USAGE TRENDS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            onClick = { dailyViewEnabled = 0 },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onBackground,
                        ) {
                            Text(
                                text = "DAILY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.background,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = LauncherUtils.formatDurationShort(todayValue),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        val delta = usageSummary.changePercentVsPast24h
                        val sign = if (delta > 0) "+" else ""
                        Text(
                            text = "${sign}$delta% vs past 24h",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Total", "Productivity", "Other apps").forEachIndexed { idx, label ->
                            PillTab(
                                label = label,
                                selected = trendTab == idx,
                                onClick = { trendTab = idx },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    UsageLineChart(
                        dayLabels = points.map { it.dayLabel },
                        values = chartValues,
                        lineColor = MaterialTheme.colorScheme.onBackground,
                        gridColor = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }

            // Semi-circle Gauge: Productivity vs. Other Apps
            item {
                val prodPct = (usageSummary.productivityRatio * 100f).roundToInt().coerceIn(0, 100)
                val otherPct = 100 - prodPct
                MinimalSectionCard {
                    Text(
                        text = "PRODUCTIVITY VS. OTHER APPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        val fgColor = MaterialTheme.colorScheme.onBackground
                        val trackColor = MaterialTheme.colorScheme.outlineVariant
                        Canvas(
                            modifier = Modifier
                                .size(width = 230.dp, height = 118.dp),
                        ) {
                            val strokePx = 14.dp.toPx()
                            val arcSize = Size(size.width - strokePx, (size.width - strokePx))
                            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                            drawArc(
                                color = trackColor,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )

                            val prodSweep = 180f * usageSummary.productivityRatio.coerceIn(0f, 1f)
                            if (prodSweep > 0f) {
                                drawArc(
                                    color = fgColor,
                                    startAngle = 180f,
                                    sweepAngle = prodSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Text(
                                text = "$prodPct%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Productivity · $otherPct% Other",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Most Used Apps Breakdown
            item {
                MinimalSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "MOST USED APPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Today", "7d", "30d").forEachIndexed { idx, label ->
                                PillTab(
                                    label = label,
                                    selected = breakdownTab == idx,
                                    onClick = { breakdownTab = idx },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (mostUsedList.isEmpty()) {
                        Text(
                            text = if (usageSummary.hasPermission) {
                                "No foreground app usage recorded for this window yet."
                            } else {
                                "Grant Usage Access above to inspect app breakdown."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val maxMs = mostUsedList.maxOf { it.totalTimeMs }.coerceAtLeast(1L)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            mostUsedList.take(10).forEach { stat ->
                                val fraction = (stat.totalTimeMs.toFloat() / maxMs.toFloat()).coerceIn(0.04f, 1f)
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stat.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = LauncherUtils.formatDurationShort(stat.totalTimeMs),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onBackground),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recommended Actions Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "RECOMMENDED ACTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    RecommendedActionCard(
                        iconRes = R.drawable.ic_schedule,
                        title = "Set up Blocking Schedules",
                        subtitle = "Automatically lock distracting apps during mornings or bedtime.",
                        onClick = onOpenSchedules,
                    )
                    RecommendedActionCard(
                        iconRes = R.drawable.ic_notifications,
                        title = "Configure Notification Filter",
                        subtitle = "Keep noisy alerts out of sight until you choose to check them.",
                        onClick = onOpenNotificationFilter,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun PillTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun UsageLineChart(
    dayLabels: List<String>,
    values: List<Long>,
    lineColor: Color,
    gridColor: Color,
) {
    val maxVal = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
        ) {
            val leftPad = 8.dp.toPx()
            val rightPad = 8.dp.toPx()
            val topPad = 10.dp.toPx()
            val bottomPad = 10.dp.toPx()
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // Subtle baseline
            drawLine(
                color = gridColor,
                start = Offset(leftPad, topPad + chartH),
                end = Offset(leftPad + chartW, topPad + chartH),
                strokeWidth = 1.dp.toPx(),
            )

            if (values.size < 2) return@Canvas

            val pts = values.mapIndexed { idx, v ->
                val x = leftPad + (idx.toFloat() / (values.size - 1).toFloat()) * chartW
                val y = topPad + chartH * (1f - (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))
                Offset(x, y)
            }

            val areaPath = Path().apply {
                moveTo(pts.first().x, topPad + chartH)
                pts.forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, topPad + chartH)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                ),
            )

            val linePath = Path().apply {
                pts.forEachIndexed { idx, p ->
                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            pts.forEach { p ->
                drawCircle(
                    color = lineColor,
                    radius = 3.5.dp.toPx(),
                    center = p,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            dayLabels.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RecommendedActionCard(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    MinimalSectionCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
