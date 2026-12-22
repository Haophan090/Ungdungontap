package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.MathTextFormatter
import org.json.JSONObject
import kotlin.math.max

data class AiChartSpec(
    val type: String, // bar, column, horizontal_bar, line, pie
    val title: String,
    val unit: String,
    val labels: List<String>,
    val values: List<Float>
)

private enum class ColAlign { START, CENTER, END }

private sealed interface AiBlock {
    data class Heading(val text: String, val level: Int) : AiBlock
    data object Divider : AiBlock
    data class Paragraph(val text: String) : AiBlock
    data class Bullet(val text: String, val indentLevel: Int = 0) : AiBlock
    data class NumberedItem(val number: String, val text: String, val indentLevel: Int = 0) : AiBlock
    data class Callout(val text: String) : AiBlock
    data class DisplayMath(val latex: String) : AiBlock
    data class StructureBox(val label: String, val code: String) : AiBlock
    data class Table(
        val headers: List<String>,
        val alignments: List<ColAlign>,
        val rows: List<List<String>>
    ) : AiBlock
    data class Chart(val spec: AiChartSpec) : AiBlock
}

private val CHART_PALETTE = listOf(
    Color(0xFF2563EB),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEF4444),
    Color(0xFF8B5CF6),
    Color(0xFF06B6D4),
    Color(0xFFEC4899),
    Color(0xFF84CC16)
)

private val HR_REGEX = Regex("""^([-*_])(?:\s*\1){2,}$""")
private val NUMBERED_ITEM_REGEX = Regex("""^(\d{1,3})[.)]\s+(.*)$""")
private val TABLE_SEP_REGEX = Regex("""^\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?$""")
private val BOX_DRAWING_CHARS = charArrayOf('┌', '┐', '└', '┘', '├', '┤', '┬', '┴', '┼', '│', '─', '╔', '╗', '╚', '╝', '═', '║')

@Composable
fun RichAiContent(
    rawText: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val blocks = remember(rawText) { parseAiBlocks(rawText) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is AiBlock.Heading -> {
                    val headingStyle = when {
                        block.level <= 2 -> MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 23.sp
                        )
                        block.level == 3 -> MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 21.sp
                        )
                        else -> MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp
                        )
                    }
                    MathText(
                        text = block.text,
                        style = headingStyle,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                is AiBlock.Divider -> {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                is AiBlock.Paragraph -> {
                    MathText(
                        text = block.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            letterSpacing = 0.1.sp
                        ),
                        color = textColor
                    )
                }

                is AiBlock.Bullet -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 16).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 9.dp)
                                .size(if (block.indentLevel == 0) 6.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (block.indentLevel == 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                                )
                        )
                        MathText(
                            text = block.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 23.sp
                            ),
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AiBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 14).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = block.number,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        MathText(
                            text = block.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 23.sp
                            ),
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AiBlock.Callout -> {
                    val lower = block.text.lowercase()
                    val accent = when {
                        "lưu ý" in lower || "chú ý" in lower || "cảnh báo" in lower -> Color(0xFFF59E0B)
                        "đáp án" in lower || "kết luận" in lower || "đúng" in lower -> Color(0xFF10B981)
                        "mẹo" in lower || "ghi nhớ" in lower -> Color(0xFF8B5CF6)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(accent)
                            )
                            MathText(
                                text = block.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp
                                ),
                                color = textColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                is AiBlock.DisplayMath -> {
                    DisplayMathCard(latex = block.latex, textColor = textColor)
                }

                is AiBlock.StructureBox -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (block.label.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = block.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                is AiBlock.Table -> {
                    AiMarkdownTable(
                        headers = block.headers,
                        alignments = block.alignments,
                        rows = block.rows
                    )
                }

                is AiBlock.Chart -> {
                    AiChartCard(spec = block.spec)
                }
            }
        }
    }
}

@Composable
private fun DisplayMathCard(latex: String, textColor: Color) {
    val lines = remember(latex) {
        latex.replace(Regex("""\\begin\{aligned\}|\\end\{aligned\}|\\begin\{align\*?\}|\\end\{align\*?\}"""), "")
            .split("\\\\")
            .map { it.replace("&", " ").trim() }
            .filter { it.isNotEmpty() }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                lines.forEach { line ->
                    MathText(
                        text = line,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 24.sp
                        ),
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun AiMarkdownTable(
    headers: List<String>,
    alignments: List<ColAlign>,
    rows: List<List<String>>
) {
    val colCount = remember(headers, rows) {
        max(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    }
    // Compute uniform width per column so header and data rows align cleanly into a crisp grid
    val colWidths: List<Dp> = remember(headers, rows, colCount) {
        List(colCount) { c ->
            val hLen = MathTextFormatter.format(headers.getOrElse(c) { "" }).length
            val maxBodyLen = rows.maxOfOrNull { r ->
                MathTextFormatter.format(r.getOrElse(c) { "" }).length
            } ?: 0
            val bestLen = max(hLen, maxBodyLen)
            when {
                bestLen <= 4 -> 78.dp
                bestLen <= 10 -> 108.dp
                bestLen <= 18 -> 136.dp
                else -> 168.dp
            }
        }
    }
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    val zebraColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
    val headerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            // Header row (uses MathText so $y$, $y'$, \frac, H₂O render cleanly!)
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .background(headerBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (c in 0 until colCount) {
                    val align = alignments.getOrElse(c) { ColAlign.START }
                    val boxAlign = when (align) {
                        ColAlign.CENTER -> Alignment.Center
                        ColAlign.END -> Alignment.CenterEnd
                        ColAlign.START -> Alignment.CenterStart
                    }
                    if (c > 0) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(borderColor)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(colWidths[c])
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        contentAlignment = boxAlign
                    ) {
                        MathText(
                            text = headers.getOrElse(c) { "" },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 18.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Data rows with horizontal + vertical grid lines and zebra striping
            rows.forEachIndexed { rIdx, row ->
                HorizontalDivider(thickness = 1.dp, color = borderColor)
                Row(
                    modifier = Modifier
                        .height(IntrinsicSize.Min)
                        .background(if (rIdx % 2 == 1) zebraColor else Color.Transparent),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (c in 0 until colCount) {
                        val align = alignments.getOrElse(c) { ColAlign.START }
                        val boxAlign = when (align) {
                            ColAlign.CENTER -> Alignment.Center
                            ColAlign.END -> Alignment.CenterEnd
                            ColAlign.START -> Alignment.CenterStart
                        }
                        if (c > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(borderColor.copy(alpha = 0.7f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(colWidths[c])
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            contentAlignment = boxAlign
                        ) {
                            MathText(
                                text = row.getOrElse(c) { "" },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiChartCard(spec: AiChartSpec) {
    var revealed by remember(spec) { mutableStateOf(false) }
    LaunchedEffect(spec) { revealed = true }
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ai_chart_reveal"
    )
    val maxValue = remember(spec.values) { max(spec.values.maxOrNull() ?: 1f, 0.001f) }
    val totalValue = remember(spec.values) { max(spec.values.sum(), 0.001f) }
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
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
                    text = spec.title.ifBlank { "Biểu đồ minh họa" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (spec.unit.isNotBlank()) {
                    SoftPillBadge(
                        text = spec.unit,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            when (spec.type.lowercase()) {
                "pie" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Canvas(modifier = Modifier.size(132.dp)) {
                            var startAngle = -90f
                            spec.values.forEachIndexed { idx, value ->
                                val sweep = (value / totalValue) * 360f * progress
                                drawArc(
                                    color = CHART_PALETTE[idx % CHART_PALETTE.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true
                                )
                                startAngle += sweep
                            }
                            drawCircle(
                                color = Color.White.copy(alpha = 0.25f),
                                radius = size.minDimension * 0.2f
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            spec.labels.forEachIndexed { idx, label ->
                                val v = spec.values.getOrElse(idx) { 0f }
                                val pct = ((v / totalValue) * 100f).toInt()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(CHART_PALETTE[idx % CHART_PALETTE.size])
                                    )
                                    Text(
                                        text = "$label: ${formatChartValue(v)} ($pct%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                "horizontal_bar" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        spec.labels.forEachIndexed { idx, label ->
                            val v = spec.values.getOrElse(idx) { 0f }
                            val ratio = (v / maxValue) * progress
                            val barColor = CHART_PALETTE[idx % CHART_PALETTE.size]
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatChartValue(v),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = barColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(axisColor.copy(alpha = 0.25f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio.coerceIn(0.02f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }
                }

                "line" -> {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        val padL = 12f
                        val padR = 12f
                        val padT = 14f
                        val padB = 14f
                        val w = size.width - padL - padR
                        val h = size.height - padT - padB
                        for (g in 0..3) {
                            val gy = padT + h * g / 3f
                            drawLine(axisColor, Offset(padL, gy), Offset(size.width - padR, gy), strokeWidth = 1.5f)
                        }
                        val n = spec.values.size
                        if (n > 0) {
                            val step = if (n == 1) 0f else w / (n - 1).toFloat()
                            val path = Path()
                            val points = spec.values.mapIndexed { idx, v ->
                                val x = padL + idx * step
                                val y = padT + h * (1f - (v / maxValue) * progress)
                                Offset(x, y)
                            }
                            points.forEachIndexed { idx, pt ->
                                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                            }
                            drawPath(
                                path = path,
                                color = primaryColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round)
                            )
                            points.forEach { pt ->
                                drawCircle(Color.White, radius = 9f, center = pt)
                                drawCircle(primaryColor, radius = 6f, center = pt)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        spec.labels.forEachIndexed { idx, label ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatChartValue(spec.values.getOrElse(idx) { 0f }),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                else -> {
                    val count = spec.values.size.coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        val padBottom = 10f
                        val padTop = 10f
                        val h = size.height - padBottom - padTop
                        for (g in 0..3) {
                            val gy = padTop + h * g / 3f
                            drawLine(axisColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.5f)
                        }
                        val slot = size.width / count.toFloat()
                        val barW = (slot * 0.56f).coerceIn(14f, 56f)
                        spec.values.forEachIndexed { idx, value ->
                            val bh = (value / maxValue) * h * progress
                            val x = idx * slot + (slot - barW) / 2f
                            val y = padTop + h - bh
                            drawRoundRect(
                                color = CHART_PALETTE[idx % CHART_PALETTE.size],
                                topLeft = Offset(x, y),
                                size = Size(barW, bh.coerceAtLeast(2f)),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        spec.labels.forEachIndexed { idx, label ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = formatChartValue(spec.values.getOrElse(idx) { 0f }),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = CHART_PALETTE[idx % CHART_PALETTE.size],
                                    maxLines = 1
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatChartValue(v: Float): String =
    if (v % 1f == 0f) v.toInt().toString() else String.format("%.1f", v)

private fun parseAiBlocks(raw: String): List<AiBlock> {
    if (raw.isBlank()) return emptyList()
    val result = mutableListOf<AiBlock>()
    var cursor = 0
    val combined = Regex("```(chart|[a-zA-Z0-9_+-]*)\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    for (match in combined.findAll(raw)) {
        if (match.range.first > cursor) {
            result.addAll(parseMarkdownSegment(raw.substring(cursor, match.range.first)))
        }
        val lang = match.groupValues[1].lowercase()
        val body = match.groupValues[2].trim()
        when (lang) {
            "chart" -> {
                val parsed = parseChartSpec(body)
                if (parsed != null) result.add(AiBlock.Chart(parsed))
                else if (body.isNotBlank()) result.add(AiBlock.StructureBox("Biểu đồ", body))
            }
            "math", "latex", "tex" -> {
                if (body.isNotBlank()) result.add(AiBlock.DisplayMath(body))
            }
            "chem", "chemistry" -> {
                if (body.isNotBlank()) result.add(AiBlock.StructureBox("Công thức cấu tạo / Hoá học", body))
            }
            "bio", "biology" -> {
                if (body.isNotBlank()) result.add(AiBlock.StructureBox("Sơ đồ Sinh học", body))
            }
            "structure", "diagram", "tree", "mermaid" -> {
                if (body.isNotBlank()) result.add(AiBlock.StructureBox("Cấu trúc / Sơ đồ", body))
            }
            else -> {
                if (body.isNotBlank()) {
                    val label = if (lang.isNotBlank()) lang.uppercase() else "Sơ đồ / Mã"
                    result.add(AiBlock.StructureBox(label, body))
                }
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        result.addAll(parseMarkdownSegment(raw.substring(cursor)))
    }
    return result
}

private fun parseChartSpec(jsonText: String): AiChartSpec? = runCatching {
    val start = jsonText.indexOf('{')
    val end = jsonText.lastIndexOf('}')
    val obj = JSONObject(if (start >= 0 && end > start) jsonText.substring(start, end + 1) else jsonText)
    val type = obj.optString("type", "bar")
    val title = obj.optString("title", "")
    val unit = obj.optString("unit", "")
    val labelsArr = obj.optJSONArray("labels") ?: return null
    val valuesArr = obj.optJSONArray("values") ?: return null
    val labels = mutableListOf<String>()
    val values = mutableListOf<Float>()
    val count = minOf(labelsArr.length(), valuesArr.length())
    for (i in 0 until count) {
        labels.add(labelsArr.optString(i, "${i + 1}"))
        values.add(valuesArr.optDouble(i, 0.0).toFloat().coerceAtLeast(0f))
    }
    if (labels.isEmpty()) return null
    AiChartSpec(type = type, title = title, unit = unit, labels = labels, values = values)
}.getOrNull()

private fun parseTableRow(line: String): List<String> =
    line.trim().trim('|').split('|').map { it.trim() }

private fun parseAlignments(separatorLine: String): List<ColAlign> =
    parseTableRow(separatorLine).map { cell ->
        when {
            cell.startsWith(":") && cell.endsWith(":") -> ColAlign.CENTER
            cell.endsWith(":") -> ColAlign.END
            else -> ColAlign.START
        }
    }

private fun parseMarkdownSegment(segment: String): List<AiBlock> {
    val out = mutableListOf<AiBlock>()
    val lines = segment.lines()
    var i = 0
    while (i < lines.size) {
        val rawLine = lines[i]
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Display math blocks: $$ ... $$ or \[ ... \]
        if ((trimmed.startsWith("$$") && trimmed.length > 2) || (trimmed.startsWith("\\[") && trimmed.length > 2)) {
            val isBracket = trimmed.startsWith("\\[")
            val closeToken = if (isBracket) "\\]" else "$$"
            val startBody = trimmed.drop(2)
            if (startBody.contains(closeToken)) {
                val mathBody = startBody.substringBefore(closeToken).trim()
                if (mathBody.isNotEmpty()) out.add(AiBlock.DisplayMath(mathBody))
                i++
                continue
            } else {
                val buf = StringBuilder(startBody).append('\n')
                i++
                while (i < lines.size) {
                    val l = lines[i]
                    if (l.contains(closeToken)) {
                        buf.append(l.substringBefore(closeToken))
                        i++
                        break
                    }
                    buf.append(l).append('\n')
                    i++
                }
                val mathBody = buf.toString().trim()
                if (mathBody.isNotEmpty()) out.add(AiBlock.DisplayMath(mathBody))
                continue
            }
        }
        if (trimmed == "$$" || trimmed == "\\[") {
            val closeToken = if (trimmed == "\\[") "\\]" else "$$"
            val buf = StringBuilder()
            i++
            while (i < lines.size) {
                val l = lines[i].trim()
                if (l == closeToken) {
                    i++
                    break
                }
                buf.append(lines[i]).append('\n')
                i++
            }
            val mathBody = buf.toString().trim()
            if (mathBody.isNotEmpty()) out.add(AiBlock.DisplayMath(mathBody))
            continue
        }

        // Multi-line LaTeX environments: \begin{cases}...\end{cases}, \begin{aligned}..., \begin{pmatrix}...
        if (trimmed.startsWith("\\begin{")) {
            val envMatch = Regex("""^\\begin\{([a-zA-Z*]+)\}""").find(trimmed)
            val envName = envMatch?.groupValues?.get(1)
            if (envName != null) {
                val endTag = "\\end{$envName}"
                val buf = StringBuilder()
                while (i < lines.size) {
                    buf.append(lines[i]).append('\n')
                    if (lines[i].contains(endTag)) {
                        i++
                        break
                    }
                    i++
                }
                out.add(AiBlock.DisplayMath(buf.toString().trim()))
                continue
            }
        }

        // Horizontal divider (---, ***, ___)
        if (HR_REGEX.matches(trimmed)) {
            out.add(AiBlock.Divider)
            i++
            continue
        }

        // Markdown table detection (supports pipes with or without outer |, and alignment colons)
        if (trimmed.contains("|") && i + 1 < lines.size && TABLE_SEP_REGEX.matches(lines[i + 1].trim())) {
            val headers = parseTableRow(trimmed)
            val aligns = parseAlignments(lines[i + 1])
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains("|") && !HR_REGEX.matches(lines[i].trim())) {
                rows.add(parseTableRow(lines[i]))
                i++
            }
            if (headers.isNotEmpty() && rows.isNotEmpty()) {
                out.add(AiBlock.Table(headers, aligns, rows))
                continue
            }
        }

        // Consecutive box-drawing diagram lines (ASCII/Unicode structures)
        if (trimmed.any { it in BOX_DRAWING_CHARS }) {
            val buf = StringBuilder()
            while (i < lines.size && (lines[i].any { it in BOX_DRAWING_CHARS } ||
                    (lines[i].trim().startsWith("->") || lines[i].trim().startsWith("▼") || lines[i].trim().startsWith("▲")))
            ) {
                buf.append(lines[i]).append('\n')
                i++
            }
            out.add(AiBlock.StructureBox("Sơ đồ / Cấu trúc", buf.toString().trimEnd()))
            continue
        }

        // Blockquotes / Callouts (> ...)
        if (trimmed.startsWith(">")) {
            val buf = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                buf.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            out.add(AiBlock.Callout(buf.joinToString("\n")))
            continue
        }

        // Indentation level for nested bullets/numbered lists
        val leadingSpaces = rawLine.takeWhile { it == ' ' }.length
        val indentLevel = (leadingSpaces / 2).coerceIn(0, 2)

        val numMatch = NUMBERED_ITEM_REGEX.find(trimmed)
        when {
            trimmed.startsWith("#### ") -> out.add(AiBlock.Heading(trimmed.removePrefix("#### ").trim(), 4))
            trimmed.startsWith("### ") -> out.add(AiBlock.Heading(trimmed.removePrefix("### ").trim(), 3))
            trimmed.startsWith("## ") -> out.add(AiBlock.Heading(trimmed.removePrefix("## ").trim(), 2))
            trimmed.startsWith("# ") -> out.add(AiBlock.Heading(trimmed.removePrefix("# ").trim(), 1))
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") ->
                out.add(AiBlock.Bullet(trimmed.drop(2).trim(), indentLevel = indentLevel))
            numMatch != null ->
                out.add(
                    AiBlock.NumberedItem(
                        number = numMatch.groupValues[1],
                        text = numMatch.groupValues[2].trim(),
                        indentLevel = indentLevel
                    )
                )
            else -> out.add(AiBlock.Paragraph(trimmed))
        }
        i++
    }
    return out
}
