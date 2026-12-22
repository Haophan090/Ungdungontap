package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.QuizQuestion
import com.example.util.TapSoundManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders either an attached question image URL (via Coil AsyncImage with tap-to-zoom)
 * or a razor-sharp vector scientific/geometry/function diagram rendered directly on Compose Canvas.
 */
@Composable
fun QuestionVisual(
    question: QuizQuestion,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val imageUrl = question.imageUrl.trim()
    val resolvedDiagram = remember(question.diagramSpec, question.prompt) {
        question.diagramSpec.trim().ifBlank { detectDiagramSpec(question.prompt) }
    }
    var showZoomDialog by remember { mutableStateOf(false) }

    if (imageUrl.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .fillMaxWidth()
                .clickable {
                    TapSoundManager.playCurrent()
                    showZoomDialog = true
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 150.dp else 210.dp)
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Hình ảnh minh hoạ câu hỏi",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.ZoomIn,
                            contentDescription = "Phóng to hình ảnh",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (showZoomDialog) {
            Dialog(
                onDismissRequest = { showZoomDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.9f))
                        .padding(16.dp)
                ) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Hình ảnh câu hỏi phóng to",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 48.dp)
                    )
                    IconButton(
                        onClick = { showZoomDialog = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = Color.White)
                    }
                }
            }
        }
    } else if (resolvedDiagram.isNotBlank()) {
        val diagramType = resolvedDiagram.substringBefore("|").uppercase()
        val labelHint = resolvedDiagram.substringAfter("|", "")
        val caption = remember(diagramType) { captionForDiagram(diagramType) }

        val primary = MaterialTheme.colorScheme.primary
        val secondary = MaterialTheme.colorScheme.secondary
        val tertiary = MaterialTheme.colorScheme.tertiary
        val error = MaterialTheme.colorScheme.error
        val onSurface = MaterialTheme.colorScheme.onSurface
        val outline = MaterialTheme.colorScheme.outlineVariant

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, outline),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                    if (labelHint.isNotBlank()) {
                        Text(
                            text = labelHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 128.dp else 168.dp)
                ) {
                    when {
                        diagramType.contains("PARABOLA") -> drawParabola(primary, outline, onSurface)
                        diagramType.contains("CUBIC") -> drawCubic(primary, outline, onSurface)
                        diagramType.contains("SIN") || diagramType.contains("COS") ->
                            drawTrigWave(primary, secondary, outline, onSurface, isCos = diagramType.contains("COS"))
                        diagramType.contains("EXP") || diagramType.contains("LOG") ->
                            drawExpOrLog(primary, outline, onSurface, isLog = diagramType.contains("LOG"))
                        diagramType.contains("RIGHT_TRIANGLE") -> drawRightTriangle(primary, tertiary, onSurface)
                        diagramType.contains("TRIANGLE") -> drawTriangle(primary, secondary, onSurface)
                        diagramType.contains("CIRCLE") -> drawCircleDiagram(primary, secondary, onSurface)
                        diagramType.contains("PENDULUM") -> drawPendulum(primary, tertiary, error, onSurface)
                        diagramType.contains("SPRING") -> drawSpringOscillator(primary, secondary, onSurface)
                        diagramType.contains("CIRCUIT") || diagramType.contains("RLC") ->
                            drawRlcCircuit(primary, secondary, tertiary, onSurface)
                        diagramType.contains("WAVE") -> drawWaveDiagram(primary, tertiary, outline, onSurface)
                        diagramType.contains("INCLINED") -> drawInclinedPlane(primary, error, tertiary, onSurface)
                        diagramType.contains("ATOM") -> drawBohrAtom(primary, secondary, tertiary, onSurface)
                        diagramType.contains("PH") -> drawPhScale(onSurface)
                        else -> drawParabola(primary, outline, onSurface)
                    }
                }
            }
        }
    }
}

private fun captionForDiagram(type: String): String = when {
    type.contains("PARABOLA") -> "Minh hoạ: Đồ thị hàm số bậc hai"
    type.contains("CUBIC") -> "Minh hoạ: Đồ thị hàm số bậc ba"
    type.contains("COS") -> "Minh hoạ: Đồ thị hàm số cos / dao động"
    type.contains("SIN") -> "Minh hoạ: Đồ thị hàm số sin / dao động"
    type.contains("LOG") -> "Minh hoạ: Đồ thị hàm số logarit"
    type.contains("EXP") -> "Minh hoạ: Đồ thị hàm số mũ"
    type.contains("RIGHT_TRIANGLE") -> "Minh hoạ: Tam giác vuông"
    type.contains("TRIANGLE") -> "Minh hoạ: Tam giác & đường cao"
    type.contains("CIRCLE") -> "Minh hoạ: Đường tròn tâm O"
    type.contains("PENDULUM") -> "Minh hoạ: Con lắc đơn"
    type.contains("SPRING") -> "Minh hoạ: Con lắc lò xo"
    type.contains("CIRCUIT") || type.contains("RLC") -> "Minh hoạ: Sơ đồ mạch điện RLC"
    type.contains("WAVE") -> "Minh hoạ: Sóng cơ học (λ, A)"
    type.contains("INCLINED") -> "Minh hoạ: Mặt phẳng nghiêng"
    type.contains("ATOM") -> "Minh hoạ: Cấu tạo nguyên tử"
    type.contains("PH") -> "Minh hoạ: Thang đo pH (0 – 14)"
    else -> "Hình minh hoạ"
}

/** Auto-selects a clean vector illustration when question text clearly references a classic visual concept. */
private fun detectDiagramSpec(prompt: String): String {
    val p = prompt.lowercase()
    return when {
        p.contains("con lắc đơn") -> "PHYS:PENDULUM"
        p.contains("con lắc lò xo") -> "PHYS:SPRING"
        p.contains("mạch rlc") || p.contains("điện xoay chiều") || p.contains("cộng hưởng điện") -> "PHYS:CIRCUIT_RLC"
        p.contains("sóng cơ") || p.contains("bước sóng") -> "PHYS:WAVE"
        p.contains("mặt phẳng nghiêng") -> "PHYS:INCLINED"
        p.contains("dao động điều hòa") || p.contains("hàm số cos") -> "GRAPH:COS"
        p.contains("hàm số sin") -> "GRAPH:SIN"
        p.contains("cực đại") || p.contains("x³") || p.contains("bậc ba") -> "GRAPH:CUBIC"
        p.contains("parabol") || (p.contains("đồ thị") && p.contains("x²")) -> "GRAPH:PARABOLA"
        p.contains("ln(") || p.contains("logarit") -> "GRAPH:LOG"
        p.contains("e²ˣ") || p.contains("hàm số mũ") -> "GRAPH:EXP"
        p.contains("tam giác vuông") || p.contains("pythagore") || p.contains("pytago") -> "GEOM:RIGHT_TRIANGLE"
        p.contains("tam giác") -> "GEOM:TRIANGLE"
        p.contains("đường tròn") || p.contains("hình tròn") -> "GEOM:CIRCLE"
        p.contains("thang ph") || (p.contains("ph") && p.contains("nước nguyên chất")) -> "CHEM:PH_SCALE"
        p.contains("cấu tạo nguyên tử") || p.contains("lớp electron") -> "CHEM:ATOM"
        else -> ""
    }
}

private fun DrawScope.labelPaint(color: Color, sizePx: Float = 28f, bold: Boolean = false): Paint =
    Paint().apply {
        this.color = color.toArgb()
        textSize = sizePx
        isAntiAlias = true
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textAlign = Paint.Align.CENTER
    }

private fun DrawScope.drawAxes(outline: Color, onSurface: Color, originX: Float, originY: Float) {
    val axisStroke = 2.5f
    drawLine(outline, Offset(24f, originY), Offset(size.width - 24f, originY), strokeWidth = axisStroke)
    drawLine(outline, Offset(originX, size.height - 16f), Offset(originX, 16f), strokeWidth = axisStroke)
    // Arrows
    drawLine(outline, Offset(size.width - 24f, originY), Offset(size.width - 36f, originY - 7f), axisStroke)
    drawLine(outline, Offset(size.width - 24f, originY), Offset(size.width - 36f, originY + 7f), axisStroke)
    drawLine(outline, Offset(originX, 16f), Offset(originX - 7f, 28f), axisStroke)
    drawLine(outline, Offset(originX, 16f), Offset(originX + 7f, 28f), axisStroke)
    val p = labelPaint(onSurface, 26f, bold = true)
    drawContext.canvas.nativeCanvas.drawText("x", size.width - 18f, originY - 10f, p)
    drawContext.canvas.nativeCanvas.drawText("y", originX + 18f, 26f, p)
    drawContext.canvas.nativeCanvas.drawText("O", originX - 16f, originY + 26f, p)
}

private fun DrawScope.drawParabola(primary: Color, outline: Color, onSurface: Color) {
    val ox = size.width / 2f
    val oy = size.height * 0.78f
    drawAxes(outline, onSurface, ox, oy)
    val path = Path()
    val scaleX = size.width * 0.14f
    val scaleY = size.height * 0.16f
    for (i in -40..40) {
        val x = i / 20f
        val y = x * x
        val px = ox + x * scaleX
        val py = oy - y * scaleY
        if (i == -40) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, primary, style = Stroke(width = 5f, cap = StrokeCap.Round))
    drawCircle(primary, radius = 6f, center = Offset(ox, oy))
}

private fun DrawScope.drawCubic(primary: Color, outline: Color, onSurface: Color) {
    val ox = size.width / 2f
    val oy = size.height * 0.54f
    drawAxes(outline, onSurface, ox, oy)
    val path = Path()
    val sx = size.width * 0.16f
    val sy = size.height * 0.24f
    for (i in -42..42) {
        val x = i / 20f
        val y = (x * x * x - 1.8f * x) * 0.55f
        val px = ox + x * sx
        val py = oy - y * sy
        if (i == -42) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, primary, style = Stroke(width = 5f, cap = StrokeCap.Round))
}

private fun DrawScope.drawTrigWave(primary: Color, secondary: Color, outline: Color, onSurface: Color, isCos: Boolean) {
    val ox = 48f
    val oy = size.height / 2f
    drawAxes(outline, onSurface, ox, oy)
    val amp = size.height * 0.30f
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    drawLine(secondary.copy(alpha = 0.5f), Offset(ox, oy - amp), Offset(size.width - 30f, oy - amp), 2f, pathEffect = dash)
    drawLine(secondary.copy(alpha = 0.5f), Offset(ox, oy + amp), Offset(size.width - 30f, oy + amp), 2f, pathEffect = dash)
    val path = Path()
    val span = size.width - ox - 36f
    val steps = 80
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val angle = t * 4f * PI.toFloat()
        val valY = if (isCos) cos(angle) else sin(angle)
        val px = ox + t * span
        val py = oy - valY * amp
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, primary, style = Stroke(width = 5f, cap = StrokeCap.Round))
    val p = labelPaint(onSurface, 24f)
    drawContext.canvas.nativeCanvas.drawText("+A", ox - 24f, oy - amp + 8f, p)
    drawContext.canvas.nativeCanvas.drawText("-A", ox - 24f, oy + amp + 8f, p)
}

private fun DrawScope.drawExpOrLog(primary: Color, outline: Color, onSurface: Color, isLog: Boolean) {
    val ox = size.width * 0.36f
    val oy = size.height * 0.65f
    drawAxes(outline, onSurface, ox, oy)
    val path = Path()
    val steps = 50
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val (px, py) = if (isLog) {
            val x = 0.15f + t * 5.2f
            ox + x * (size.width * 0.10f) to oy - kotlin.math.ln(x) * (size.height * 0.24f)
        } else {
            val x = -2.2f + t * 4.0f
            ox + x * (size.width * 0.13f) to oy - kotlin.math.exp(x * 0.85f) * (size.height * 0.14f)
        }
        val clampedY = py.coerceIn(14f, size.height - 14f)
        if (i == 0) path.moveTo(px, clampedY) else path.lineTo(px, clampedY)
    }
    drawPath(path, primary, style = Stroke(width = 5f, cap = StrokeCap.Round))
}

private fun DrawScope.drawRightTriangle(primary: Color, tertiary: Color, onSurface: Color) {
    val ax = size.width * 0.28f
    val ay = size.height * 0.20f
    val bx = ax
    val by = size.height * 0.80f
    val cx = size.width * 0.72f
    val cy = by
    val path = Path().apply {
        moveTo(ax, ay); lineTo(bx, by); lineTo(cx, cy); close()
    }
    drawPath(path, primary.copy(alpha = 0.12f))
    drawPath(path, primary, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
    val sq = 18f
    drawRect(tertiary, topLeft = Offset(bx, by - sq), size = Size(sq, sq), style = Stroke(width = 3f))
    val p = labelPaint(onSurface, 26f, bold = true)
    drawContext.canvas.nativeCanvas.drawText("A", ax - 18f, ay + 6f, p)
    drawContext.canvas.nativeCanvas.drawText("B", bx - 18f, by + 18f, p)
    drawContext.canvas.nativeCanvas.drawText("C", cx + 18f, cy + 18f, p)
    val pm = labelPaint(tertiary, 24f)
    drawContext.canvas.nativeCanvas.drawText("a", (bx + cx) / 2f, by + 26f, pm)
    drawContext.canvas.nativeCanvas.drawText("b", ax - 24f, (ay + by) / 2f, pm)
    drawContext.canvas.nativeCanvas.drawText("c", (ax + cx) / 2f + 16f, (ay + cy) / 2f - 8f, pm)
}

private fun DrawScope.drawTriangle(primary: Color, secondary: Color, onSurface: Color) {
    val ax = size.width * 0.44f
    val ay = size.height * 0.18f
    val bx = size.width * 0.20f
    val by = size.height * 0.80f
    val cx = size.width * 0.80f
    val cy = by
    val path = Path().apply { moveTo(ax, ay); lineTo(bx, by); lineTo(cx, cy); close() }
    drawPath(path, primary.copy(alpha = 0.10f))
    drawPath(path, primary, style = Stroke(width = 4.5f))
    drawLine(
        secondary,
        Offset(ax, ay),
        Offset(ax, by),
        strokeWidth = 3f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )
    val p = labelPaint(onSurface, 26f, bold = true)
    drawContext.canvas.nativeCanvas.drawText("A", ax, ay - 10f, p)
    drawContext.canvas.nativeCanvas.drawText("B", bx - 16f, by + 18f, p)
    drawContext.canvas.nativeCanvas.drawText("C", cx + 16f, cy + 18f, p)
    drawContext.canvas.nativeCanvas.drawText("h", ax + 16f, (ay + by) / 2f, labelPaint(secondary, 24f))
}

private fun DrawScope.drawCircleDiagram(primary: Color, secondary: Color, onSurface: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = (size.height * 0.36f)
    drawCircle(primary.copy(alpha = 0.08f), radius = r, center = Offset(cx, cy))
    drawCircle(primary, radius = r, center = Offset(cx, cy), style = Stroke(width = 4.5f))
    val endX = cx + r * cos(-PI / 6).toFloat()
    val endY = cy + r * sin(-PI / 6).toFloat()
    drawLine(secondary, Offset(cx, cy), Offset(endX, endY), strokeWidth = 3.5f)
    drawCircle(onSurface, radius = 5f, center = Offset(cx, cy))
    drawContext.canvas.nativeCanvas.drawText("O", cx - 16f, cy + 18f, labelPaint(onSurface, 25f, true))
    drawContext.canvas.nativeCanvas.drawText("R", (cx + endX) / 2f - 4f, (cy + endY) / 2f - 10f, labelPaint(secondary, 25f, true))
}

private fun DrawScope.drawPendulum(primary: Color, tertiary: Color, error: Color, onSurface: Color) {
    val pivot = Offset(size.width / 2f, 18f)
    drawLine(onSurface, Offset(pivot.x - 56f, pivot.y), Offset(pivot.x + 56f, pivot.y), strokeWidth = 5f)
    val len = size.height * 0.62f
    val angle = 0.42
    val bob = Offset(
        pivot.x + (len * sin(angle)).toFloat(),
        pivot.y + (len * cos(angle)).toFloat()
    )
    // Vertical reference
    drawLine(
        onSurface.copy(alpha = 0.35f),
        pivot,
        Offset(pivot.x, pivot.y + len),
        strokeWidth = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )
    drawLine(primary, pivot, bob, strokeWidth = 4f)
    // Gravity vector P
    drawLine(error, bob, Offset(bob.x, bob.y + 42f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawCircle(tertiary, radius = 16f, center = bob)
    drawContext.canvas.nativeCanvas.drawText("l", (pivot.x + bob.x) / 2f + 16f, (pivot.y + bob.y) / 2f, labelPaint(primary, 25f, true))
    drawContext.canvas.nativeCanvas.drawText("α", pivot.x + 14f, pivot.y + 48f, labelPaint(onSurface, 24f))
    drawContext.canvas.nativeCanvas.drawText("P", bob.x + 18f, bob.y + 40f, labelPaint(error, 24f, true))
}

private fun DrawScope.drawSpringOscillator(primary: Color, secondary: Color, onSurface: Color) {
    val wallX = size.width * 0.14f
    val midY = size.height * 0.50f
    drawLine(onSurface, Offset(wallX, midY - 36f), Offset(wallX, midY + 36f), strokeWidth = 6f)
    drawLine(onSurface.copy(alpha = 0.45f), Offset(wallX, midY + 26f), Offset(size.width * 0.88f, midY + 26f), strokeWidth = 3f)
    // Spring zigzag
    val startX = wallX
    val endX = size.width * 0.62f
    val coils = 9
    val path = Path().apply { moveTo(startX, midY) }
    val step = (endX - startX) / coils
    for (i in 0 until coils) {
        val x1 = startX + i * step + step * 0.25f
        val x2 = startX + i * step + step * 0.75f
        path.lineTo(x1, midY - 14f)
        path.lineTo(x2, midY + 14f)
    }
    path.lineTo(endX, midY)
    drawPath(path, primary, style = Stroke(width = 4f, cap = StrokeCap.Round))
    drawRect(secondary, topLeft = Offset(endX, midY - 22f), size = Size(48f, 44f))
    val p = labelPaint(Color.White, 24f, bold = true)
    drawContext.canvas.nativeCanvas.drawText("m", endX + 24f, midY + 8f, p)
    val pl = labelPaint(onSurface, 22f)
    drawContext.canvas.nativeCanvas.drawText("k", (startX + endX) / 2f, midY - 24f, pl)
    drawContext.canvas.nativeCanvas.drawText("-A", size.width * 0.46f, midY + 54f, pl)
    drawContext.canvas.nativeCanvas.drawText("O", endX + 24f, midY + 54f, pl)
    drawContext.canvas.nativeCanvas.drawText("+A", size.width * 0.82f, midY + 54f, pl)
}

private fun DrawScope.drawRlcCircuit(primary: Color, secondary: Color, tertiary: Color, onSurface: Color) {
    val left = size.width * 0.14f
    val right = size.width * 0.86f
    val top = size.height * 0.30f
    val bot = size.height * 0.78f
    // Bottom & sides
    drawLine(onSurface, Offset(left, top), Offset(left, bot), 3.5f)
    drawLine(onSurface, Offset(right, top), Offset(right, bot), 3.5f)
    drawLine(onSurface, Offset(left, bot), Offset(size.width / 2f - 22f, bot), 3.5f)
    drawLine(onSurface, Offset(size.width / 2f + 22f, bot), Offset(right, bot), 3.5f)
    // AC source symbol
    drawCircle(primary, radius = 22f, center = Offset(size.width / 2f, bot), style = Stroke(3.5f))
    drawContext.canvas.nativeCanvas.drawText("~", size.width / 2f, bot + 10f, labelPaint(primary, 32f, true))
    drawContext.canvas.nativeCanvas.drawText("u = U₀cos(ωt)", size.width / 2f, bot + 44f, labelPaint(onSurface, 22f))
    // Top wire with R, L, C
    val w = right - left
    drawLine(onSurface, Offset(left, top), Offset(left + w * 0.12f, top), 3.5f)
    // R box
    drawRect(primary, topLeft = Offset(left + w * 0.12f, top - 14f), size = Size(w * 0.18f, 28f), style = Stroke(4f))
    drawContext.canvas.nativeCanvas.drawText("R", left + w * 0.21f, top - 24f, labelPaint(primary, 24f, true))
    drawLine(onSurface, Offset(left + w * 0.30f, top), Offset(left + w * 0.42f, top), 3.5f)
    // L loops
    val lStart = left + w * 0.42f
    val loopW = (w * 0.22f) / 3f
    for (i in 0 until 3) {
        drawArc(
            secondary,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(lStart + i * loopW, top - 14f),
            size = Size(loopW, 28f),
            style = Stroke(4f)
        )
    }
    drawContext.canvas.nativeCanvas.drawText("L", lStart + w * 0.11f, top - 24f, labelPaint(secondary, 24f, true))
    drawLine(onSurface, Offset(left + w * 0.64f, top), Offset(left + w * 0.78f, top), 3.5f)
    // C plates
    val capX = left + w * 0.78f
    drawLine(tertiary, Offset(capX, top - 20f), Offset(capX, top + 20f), 4.5f)
    drawLine(tertiary, Offset(capX + 14f, top - 20f), Offset(capX + 14f, top + 20f), 4.5f)
    drawContext.canvas.nativeCanvas.drawText("C", capX + 7f, top - 26f, labelPaint(tertiary, 24f, true))
    drawLine(onSurface, Offset(capX + 14f, top), Offset(right, top), 3.5f)
}

private fun DrawScope.drawWaveDiagram(primary: Color, tertiary: Color, outline: Color, onSurface: Color) {
    val midY = size.height * 0.54f
    val startX = 36f
    val endX = size.width - 36f
    drawLine(outline, Offset(startX, midY), Offset(endX, midY), 2.5f)
    val amp = size.height * 0.28f
    val span = endX - startX
    val path = Path()
    for (i in 0..80) {
        val t = i / 80f
        val px = startX + t * span
        val py = midY - sin(t * 4f * PI.toFloat()) * amp
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, primary, style = Stroke(width = 5f, cap = StrokeCap.Round))
    val crest1 = startX + span * 0.125f
    val crest2 = startX + span * 0.625f
    drawLine(tertiary, Offset(crest1, midY - amp - 14f), Offset(crest2, midY - amp - 14f), 3.5f)
    drawContext.canvas.nativeCanvas.drawText("λ", (crest1 + crest2) / 2f, midY - amp - 22f, labelPaint(tertiary, 28f, true))
    drawContext.canvas.nativeCanvas.drawText("A", crest1 - 18f, midY - amp / 2f, labelPaint(onSurface, 24f, true))
}

private fun DrawScope.drawInclinedPlane(primary: Color, error: Color, tertiary: Color, onSurface: Color) {
    val bx = size.width * 0.18f
    val by = size.height * 0.82f
    val cx = size.width * 0.82f
    val ay = size.height * 0.22f
    val ramp = Path().apply { moveTo(bx, by); lineTo(cx, by); lineTo(cx, ay); close() }
    drawPath(ramp, primary.copy(alpha = 0.12f))
    drawPath(ramp, primary, style = Stroke(4.5f))
    val blockCenter = Offset(size.width * 0.52f, size.height * 0.48f)
    drawCircle(tertiary, radius = 14f, center = blockCenter)
    drawLine(error, blockCenter, Offset(blockCenter.x, blockCenter.y + 42f), 4f, cap = StrokeCap.Round)
    drawContext.canvas.nativeCanvas.drawText("P", blockCenter.x + 18f, blockCenter.y + 38f, labelPaint(error, 24f, true))
    drawContext.canvas.nativeCanvas.drawText("α", bx + 42f, by - 10f, labelPaint(onSurface, 24f, true))
}

private fun DrawScope.drawBohrAtom(primary: Color, secondary: Color, tertiary: Color, onSurface: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r1 = size.height * 0.22f
    val r2 = size.height * 0.38f
    drawCircle(primary.copy(alpha = 0.45f), radius = r1, center = Offset(cx, cy), style = Stroke(2.5f))
    drawCircle(secondary.copy(alpha = 0.45f), radius = r2, center = Offset(cx, cy), style = Stroke(2.5f))
    drawCircle(tertiary, radius = 16f, center = Offset(cx, cy))
    drawContext.canvas.nativeCanvas.drawText("+", cx, cy + 8f, labelPaint(Color.White, 28f, true))
    listOf(0.0, PI).forEach { a ->
        drawCircle(primary, 6f, Offset(cx + (r1 * cos(a)).toFloat(), cy + (r1 * sin(a)).toFloat()))
    }
    listOf(0.5, 2.0, 3.6, 5.1).forEach { a ->
        drawCircle(secondary, 6f, Offset(cx + (r2 * cos(a)).toFloat(), cy + (r2 * sin(a)).toFloat()))
    }
    drawContext.canvas.nativeCanvas.drawText("e⁻", cx + r2 + 16f, cy - 8f, labelPaint(onSurface, 22f, true))
}

private fun DrawScope.drawPhScale(onSurface: Color) {
    val left = 28f
    val right = size.width - 28f
    val barTop = size.height * 0.38f
    val barH = 34f
    val segW = (right - left) / 14f
    val colors = listOf(
        Color(0xFFD32F2F), Color(0xFFE64A19), Color(0xFFF57C00), Color(0xFFFB8C00),
        Color(0xFFFBC02D), Color(0xFFC0CA33), Color(0xFF9CCC65), Color(0xFF43A047),
        Color(0xFF26A69A), Color(0xFF00ACC1), Color(0xFF1E88E5), Color(0xFF3949AB),
        Color(0xFF5E35B1), Color(0xFF7B1FA2)
    )
    colors.forEachIndexed { i, c ->
        drawRect(c, topLeft = Offset(left + i * segW, barTop), size = Size(segW + 1f, barH))
    }
    val p = labelPaint(onSurface, 22f, bold = true)
    listOf(0, 7, 14).forEach { v ->
        drawContext.canvas.nativeCanvas.drawText(v.toString(), left + v * segW, barTop + barH + 26f, p)
    }
    drawContext.canvas.nativeCanvas.drawText("Acid", left + segW * 3f, barTop - 12f, labelPaint(Color(0xFFD32F2F), 22f, true))
    drawContext.canvas.nativeCanvas.drawText("Trung tính", size.width / 2f, barTop - 12f, labelPaint(Color(0xFF2E7D32), 22f, true))
    drawContext.canvas.nativeCanvas.drawText("Base", right - segW * 3f, barTop - 12f, labelPaint(Color(0xFF5E35B1), 22f, true))
}
