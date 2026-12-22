package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.CalculatorEngine
import com.example.util.CalculatorMode
import com.example.util.TapSoundManager

data class ScratchStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InQuizCalculatorSheet(
    mode: CalculatorMode,
    onModeChange: (CalculatorMode) -> Unit,
    onDismiss: () -> Unit
) {
    var expression by remember { mutableStateOf("") }
    var lastAnswerText by remember { mutableStateOf("0") }
    var lastAnswerNumeric by remember { mutableStateOf(0.0) }
    var isDegree by remember { mutableStateOf(true) }
    var isShift by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val history = remember { mutableStateListOf<Pair<String, String>>() }

    val liveEval = remember(expression, isDegree, lastAnswerNumeric) {
        if (expression.isBlank()) {
            null
        } else {
            CalculatorEngine.evaluate(expression, isDegree, lastAnswerNumeric).getOrNull()
        }
    }
    val livePreview = remember(liveEval) {
        liveEval?.let { CalculatorEngine.formatResult(it) }.orEmpty()
    }
    val fractionHint = remember(liveEval) {
        liveEval?.let { CalculatorEngine.toFractionHint(it) }
    }
    val syntaxHint = remember(expression) {
        when {
            expression.contains("Σ(") || expression.contains("Π(") ->
                "Cú pháp: Σ(biểu thức x, đầu, cuối)  •  VD: Σ(2x+1,1,10)"
            expression.contains("∫(") ->
                "Tích phân: ∫(biểu thức x, cận a, cận b)  •  VD: ∫(x²,0,1)"
            expression.contains("d/dx(") ->
                "Đạo hàm tại x₀: d/dx(biểu thức x, x₀)  •  VD: d/dx(x³,2)"
            expression.contains("log(") ->
                "Logarit: log(x) là cơ số 10, hoặc log(cơ số, x)  •  VD: log(2,8)"
            expression.contains("nCr(") || expression.contains("nPr(") ->
                "Tổ hợp/Chỉnh hợp: nCr(n,r) hoặc nPr(n,r)  •  VD: nCr(10,3)"
            expression.contains("root(") ->
                "Căn bậc n: root(n, x)  •  VD: root(4,16) = 2"
            else -> null
        }
    }

    fun appendToken(token: String) {
        TapSoundManager.playCurrent()
        errorMsg = null
        expression += token
    }

    fun evaluateNow() {
        TapSoundManager.playCurrent()
        if (expression.isBlank()) return
        val raw = expression
        CalculatorEngine.evaluate(raw, isDegree, lastAnswerNumeric)
            .onSuccess { value ->
                val formatted = CalculatorEngine.formatResult(value)
                lastAnswerNumeric = value
                lastAnswerText = formatted
                if (raw != formatted) {
                    history.add(0, raw to formatted)
                    if (history.size > 5) history.removeAt(history.lastIndex)
                }
                expression = formatted
                errorMsg = null
            }
            .onFailure { err ->
                errorMsg = err.message ?: "Biểu thức chưa hợp lệ"
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Máy tính cầm tay", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (mode != CalculatorMode.BASIC) {
                        FilterChip(
                            selected = isShift,
                            onClick = {
                                TapSoundManager.playCurrent()
                                isShift = !isShift
                            },
                            label = { Text("SHIFT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.height(48.dp)
                        )
                        FilterChip(
                            selected = isDegree,
                            onClick = {
                                TapSoundManager.playCurrent()
                                isDegree = !isDegree
                            },
                            label = { Text(if (isDegree) "DEG" else "RAD", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    IconButton(onClick = {
                        TapSoundManager.playCurrent()
                        onDismiss()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng máy tính")
                    }
                }
            }

            // Quick mode selector pills
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalculatorMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = {
                            TapSoundManager.playCurrent()
                            onModeChange(option)
                        },
                        label = { Text(option.shortBadge) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            // History chips (1-tap reuse recent results)
            if (history.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    history.forEach { (expr, res) ->
                        Surface(
                            onClick = { appendToken(res) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$expr = $res",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Calculator display screen
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = expression.ifBlank { "0" },
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val previewText = when {
                        errorMsg != null -> errorMsg!!
                        livePreview.isNotBlank() && livePreview != expression -> {
                            if (fractionHint != null) "= $livePreview  ($fractionHint)" else "= $livePreview"
                        }
                        fractionHint != null -> "$fractionHint  •  ANS = $lastAnswerText"
                        else -> "ANS = $lastAnswerText"
                    }
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (errorMsg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (syntaxHint != null) {
                        Text(
                            text = syntaxHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Scientific & Calculus function rows
            if (mode == CalculatorMode.SCIENTIFIC || mode == CalculatorMode.CHEM_UNIT) {
                val primarySciKeys = if (!isShift) {
                    listOf(
                        "Σ(" to "Σ",
                        "∫(" to "∫dx",
                        "log(" to "log",
                        "log(" to "logₐb",
                        "ln(" to "ln",
                        "sin(" to "sin",
                        "cos(" to "cos",
                        "tan(" to "tan",
                        "√(" to "√",
                        "x" to "x",
                        "," to ",",
                        "^" to "xʸ",
                        "²" to "x²",
                        "(" to "(",
                        ")" to ")",
                        "π" to "π",
                        "e" to "e"
                    )
                } else {
                    listOf(
                        "Π(" to "Π",
                        "d/dx(" to "d/dx",
                        "log₂(" to "log₂",
                        "exp(" to "eˣ",
                        "cot(" to "cot",
                        "asin(" to "sin⁻¹",
                        "acos(" to "cos⁻¹",
                        "atan(" to "tan⁻¹",
                        "∛(" to "∛",
                        "root(" to "ⁿ√",
                        "³" to "x³",
                        "nCr(" to "nCr",
                        "nPr(" to "nPr",
                        "abs(" to "|x|",
                        "!" to "n!",
                        "x" to "x",
                        "," to ","
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    primarySciKeys.forEach { (token, label) ->
                        CalcSmallFuncButton(
                            label = label,
                            highlighted = isShift
                        ) { appendToken(token) }
                    }
                }

                // Quick second compact row for high-frequency exam tools (Sigma, Log, x, comma, parens)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Σ(" to "Σ",
                        "log(" to "logₐ",
                        "ln(" to "ln",
                        "x" to "x",
                        "," to ",",
                        "(" to "(",
                        ")" to ")"
                    ).forEach { (token, label) ->
                        CalcQuickChipButton(
                            label = label,
                            modifier = Modifier.weight(1f)
                        ) { appendToken(token) }
                    }
                }
            }

            if (mode == CalculatorMode.CHEM_UNIT) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Na" to "Nₐ",
                        "R" to "R=8.314",
                        "g" to "g=9.8",
                        "c" to "c=3e8",
                        "h" to "h",
                        "F" to "F=96485",
                        "qe" to "qₑ",
                        "pH(" to "pH",
                        "pOH(" to "pOH",
                        "/24.79" to "÷24.79",
                        "*24.79" to "×24.79"
                    ).forEach { (token, label) ->
                        CalcSmallFuncButton(label = label, highlighted = true) { appendToken(token) }
                    }
                }
            }

            // Main Keypad
            val rows = listOf(
                listOf("AC", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("ANS", "0", ".", "=")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            val isOperator = key in setOf("÷", "×", "−", "+", "%")
                            val isEquals = key == "="
                            val isClear = key == "AC" || key == "⌫"
                            val container = when {
                                isEquals -> MaterialTheme.colorScheme.primary
                                isOperator -> MaterialTheme.colorScheme.secondaryContainer
                                isClear -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val content = when {
                                isEquals -> MaterialTheme.colorScheme.onPrimary
                                isOperator -> MaterialTheme.colorScheme.onSecondaryContainer
                                isClear -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Surface(
                                onClick = {
                                    when (key) {
                                        "AC" -> {
                                            TapSoundManager.playCurrent()
                                            expression = ""
                                            errorMsg = null
                                        }
                                        "⌫" -> {
                                            TapSoundManager.playCurrent()
                                            if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                            errorMsg = null
                                        }
                                        "=" -> evaluateNow()
                                        "ANS" -> appendToken("ANS")
                                        else -> appendToken(key)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = container,
                                border = if (!isEquals && !isOperator && !isClear) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("calc_key_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "⌫") {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Xoá ký tự",
                                            tint = content,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = content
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
}

@Composable
private fun CalcSmallFuncButton(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.height(48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalcQuickChipButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InQuizScratchpadSheet(
    strokes: MutableList<ScratchStroke>,
    onDismiss: () -> Unit
) {
    val inkColors = listOf(
        Color(0xFF1E293B),
        Color(0xFF1D4ED8),
        Color(0xFFDC2626),
        Color(0xFF059669)
    )
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    var thickStroke by remember { mutableStateOf(false) }
    val activePoints = remember { mutableStateListOf<Offset>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Giấy nháp vẽ tay", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = {
                    TapSoundManager.playCurrent()
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng nháp")
                }
            }

            // Pen toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    inkColors.forEachIndexed { idx, color ->
                        val selected = selectedColorIdx == idx
                        Surface(
                            onClick = {
                                TapSoundManager.playCurrent()
                                selectedColorIdx = idx
                            },
                            shape = CircleShape,
                            color = color,
                            border = BorderStroke(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White
                            ),
                            modifier = Modifier.size(48.dp).padding(8.dp)
                        ) {}
                    }
                    FilterChip(
                        selected = thickStroke,
                        onClick = {
                            TapSoundManager.playCurrent()
                            thickStroke = !thickStroke
                        },
                        label = { Text(if (thickStroke) "Nét đậm" else "Nét mảnh") },
                        modifier = Modifier.height(48.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                        },
                        enabled = strokes.isNotEmpty()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Hoàn tác nét")
                    }
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            strokes.clear()
                        },
                        enabled = strokes.isNotEmpty()
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Xoá hết nháp")
                    }
                }
            }

            val currentInk = inkColors[selectedColorIdx]
            val strokePx = if (thickStroke) 10f else 5f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFFDF7))
                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .pointerInput(currentInk, strokePx) {
                        detectDragGestures(
                            onDragStart = { start ->
                                activePoints.clear()
                                activePoints.add(start)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activePoints.add(change.position)
                            },
                            onDragEnd = {
                                if (activePoints.isNotEmpty()) {
                                    strokes.add(
                                        ScratchStroke(
                                            points = activePoints.toList(),
                                            color = currentInk,
                                            widthPx = strokePx
                                        )
                                    )
                                    activePoints.clear()
                                }
                            },
                            onDragCancel = {
                                activePoints.clear()
                            }
                        )
                    }
                    .testTag("scratchpad_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStep = 36.dp.toPx()
                    val lineColor = Color(0xFFE2E8F0)
                    var y = gridStep
                    while (y < size.height) {
                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += gridStep
                    }

                    fun drawStrokeList(pts: List<Offset>, color: Color, width: Float) {
                        if (pts.isEmpty()) return
                        if (pts.size == 1) {
                            drawCircle(color = color, radius = width / 2f, center = pts.first())
                            return
                        }
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].x, pts[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    strokes.forEach { s -> drawStrokeList(s.points, s.color, s.widthPx) }
                    if (activePoints.isNotEmpty()) {
                        drawStrokeList(activePoints, currentInk, strokePx)
                    }
                }
                if (strokes.isEmpty() && activePoints.isEmpty()) {
                    Text(
                        text = "Viết hoặc vẽ nháp tại đây...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}
