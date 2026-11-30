package com.fitgoblin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun Screen(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxWidth().fillMaxHeight()
                .verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
internal fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(SurfaceDark).border(1.dp, Border, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
internal fun Heading(icon: ImageVector, title: String, large: Boolean = false, tint: Color = Ember) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(if (large) 27.dp else 20.dp))
        Text(title, style = if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Caption(text: String, color: Color = Muted, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = color, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun Meter(progress: Float, color: Color = Ember) {
    LinearProgressIndicator(
        progress = { progress }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(12.dp)),
        color = color, trackColor = Border, gapSize = 0.dp, drawStopIndicator = {},
    )
}

@Composable
internal fun GoblinHeader(name: String, progress: Float?, level: Int = 1) {
    Box(Modifier.fillMaxWidth().heightIn(min = 166.dp).clip(RoundedCornerShape(14.dp))) {
        Image(painterResource(R.drawable.goblin_hero), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Transparent, Charcoal.copy(alpha = .86f)))))
        Column(
            Modifier.align(Alignment.CenterEnd).fillMaxWidth(.51f).padding(12.dp)
                .background(Charcoal.copy(alpha = .84f), RoundedCornerShape(12.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Heading(Icons.Rounded.Shield, "Level $level")
            Text(name, style = MaterialTheme.typography.titleSmall)
            progress?.let {
                Caption("Goal progress · ${(it * 100).toInt()}%", Ink)
                Meter(it)
            }
        }
    }
}

@Composable
internal fun Metric(icon: ImageVector, value: String, label: String, modifier: Modifier, tint: Color = Ember) {
    Panel(modifier.heightIn(min = 75.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Caption(label)
    }
}

@Composable
internal fun TrendChart(entries: List<WeightEntry>, profile: UserProfile, action: (() -> Unit)? = null) {
    val points = entries.distinctBy { it.day }.asReversed()
    val dates = DateTimeFormatter.ofPattern("MMM d")
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.AutoMirrored.Rounded.ShowChart, "Weight Trend")
        if (points.isEmpty()) {
            Caption("Log a weigh-in to start your trend.")
            if (action != null) TextButton(onClick = action) { Text("Log weight") }
        } else {
            val values = points.map { displayWeight(it.kg, profile.imperial) }
            val low = values.min() - .5
            val high = values.max() + .5
            val start = points.first().day
            val end = points.last().day
            val span = (end - start).coerceAtLeast(1)
            val unit = if (profile.imperial) "lb" else "kg"
            val dayCount = if (points.size == 1) "1 day" else "${points.size} days"
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.height(110.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Caption(String.format("%.1f", high))
                    Caption(String.format("%.1f", (high + low) / 2))
                    Caption(String.format("%.1f", low))
                }
                Canvas(Modifier.weight(1f).height(110.dp).semantics {
                    contentDescription = "Weight chart. $dayCount. Latest ${formatWeight(points.last().kg, profile.imperial)} $unit."
                }) {
                    val padding = 5.dp.toPx()
                    val width = size.width - 2 * padding
                    val height = size.height - 2 * padding
                    repeat(5) { index ->
                        val y = padding + height * index / 4
                        drawLine(Border, Offset(0f, y), Offset(size.width, y))
                    }
                    val coordinates = points.zip(values).map { (entry, value) ->
                        val x = if (points.size == 1) size.width / 2 else padding + width * (entry.day - start) / span
                        Offset(x, padding + height * ((high - value) / (high - low)).toFloat())
                    }
                    val line = Path().apply {
                        moveTo(coordinates.first().x, coordinates.first().y)
                        coordinates.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    val fill = Path().apply {
                        addPath(line)
                        lineTo(coordinates.last().x, size.height)
                        lineTo(coordinates.first().x, size.height)
                        close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(Ember.copy(alpha = .42f), Ember.copy(alpha = .03f))))
                    drawPath(line, Ember, style = Stroke(2.dp.toPx()))
                    coordinates.forEach { drawCircle(Ember, 3.dp.toPx(), it) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caption(LocalDate.ofEpochDay(start).format(dates))
                if (end != start) Caption(LocalDate.ofEpochDay(end).format(dates))
                Caption(unit)
            }
        }
    }
}
