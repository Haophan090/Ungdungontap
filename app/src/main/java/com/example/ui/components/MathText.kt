package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.MathTextFormatter

private enum class MatrixDelimiter { PAREN, BRACKET, PIPE, CASES }

private sealed interface MathNode {
    data class Plain(val text: String) : MathNode
    data class Fraction(val numerator: List<MathNode>, val denominator: List<MathNode>) : MathNode
    data class Radical(val index: String?, val radicand: List<MathNode>) : MathNode
    data class ReactionArrow(val top: String?, val bottom: String?, val arrow: String) : MathNode
    data class Overline(val body: List<MathNode>) : MathNode
    data class Boxed(val body: List<MathNode>) : MathNode
    data class BigOperator(val symbol: String, val lower: String?, val upper: String?) : MathNode
    data class Matrix(val rows: List<List<List<MathNode>>>, val delimiter: MatrixDelimiter) : MathNode
}

private val GRAPHIC_MARKER_REGEX = Regex(
    """\\(?:d?frac|tfrac|cfrac|sqrt|xrightarrow|xleftarrow|xrightleftharpoons|overline|boxed|sum|prod|int|oint|iint|lim|begin\{(?:pmatrix|bmatrix|vmatrix|cases|matrix|array)\}|ce\{[^}]*(?:->|<=>))"""
)

private val INLINE_SCRIPT_REGEX = Regex("""\^\(([^()]+)\)|_([A-Za-z0-9+\-]{1,4})""")
private val INLINE_FORMAT_REGEX = Regex(
    """(\*\*(.+?)\*\*)|(~~(.+?)~~)|(`([^`]+)`)|((?<![A-Za-z0-9*])\*(?!\s)([^*\n]+?)(?<!\s)\*(?![A-Za-z0-9*]))"""
)
private val STRAY_UNMATCHED_STAR_AFTER_PUNCT = Regex("""([.,;:!?\)\]]+)\*(?=\s|$)""")
private val STRAY_UNMATCHED_STAR_BEFORE_WORD = Regex("""(?<=^|\s)\*(?=[A-Za-zÀ-ỹ0-9(\[])""")

/**
 * Recursive textbook-grade renderer supporting:
 * - Balanced nested LaTeX fractions (`\frac{1}{2\sqrt{x}}`, `\dfrac{a}{\frac{b}{c}}`)
 * - Real radical signs with horizontal vinculum bars (`\sqrt{...}`, `\sqrt[3]{...}`)
 * - Chemical reaction arrows with stacked conditions (`\xrightarrow[xt]{t°}`, `\ce{->[t°][xt]}`)
 * - Stacked Calculus limits/integrals/sums/products (`\sum_{i=1}^n`, `\int_a^b`, `\lim_{x\to 0}`)
 * - Bracketed Matrices & Piecewise Cases (`pmatrix`, `bmatrix`, `vmatrix`, `cases`)
 * - Overlines (`\overline{AB}`), Boxed answers (`\boxed{...}`), Biology/Chemistry formulas
 * - Rich inline Markdown (**bold**, *italic*, ~~strike~~, `code`, superscripts, subscripts)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MathText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val cleanedInput = remember(text) { stripMathDelimitersPreserveCommands(text) }
    val hasGraphicNodes = remember(cleanedInput) {
        GRAPHIC_MARKER_REGEX.containsMatchIn(cleanedInput)
    }
    val resolvedColor = if (color != Color.Unspecified) color else style.color
    val codeBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val accentColor = MaterialTheme.colorScheme.primary

    if (!hasGraphicNodes) {
        val annotated = remember(cleanedInput, fontWeight, codeBg) {
            buildRichMathAnnotatedString(cleanedInput, baseWeight = fontWeight, codeBackground = codeBg)
        }
        Text(
            text = annotated,
            modifier = modifier,
            style = style,
            color = resolvedColor,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow
        )
    } else {
        val nodes = remember(cleanedInput) { parseMathNodes(cleanedInput, depth = 0) }
        val expanded = remember(nodes) { splitPlainNodesForWrap(nodes) }
        FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            expanded.forEach { node ->
                MathNodeView(
                    node = node,
                    style = style,
                    color = resolvedColor,
                    baseWeight = fontWeight,
                    codeBg = codeBg,
                    accentColor = accentColor,
                    nestingDepth = 0
                )
            }
        }
    }
}

@Composable
private fun MathNodeView(
    node: MathNode,
    style: TextStyle,
    color: Color,
    baseWeight: FontWeight?,
    codeBg: Color,
    accentColor: Color,
    nestingDepth: Int
) {
    val baseFontSp = if (style.fontSize.value > 0f) style.fontSize.value else 14f
    val subScale = if (nestingDepth == 0) 0.84f else 0.78f
    val childStyle = style.copy(
        fontSize = (baseFontSp * subScale).coerceAtLeast(10.5f).sp,
        lineHeight = (baseFontSp * subScale * 1.25f).coerceAtLeast(13f).sp
    )

    when (node) {
        is MathNode.Plain -> {
            if (node.text.isNotEmpty()) {
                val annotated = remember(node.text, baseWeight, codeBg) {
                    buildRichMathAnnotatedString(node.text, baseWeight = baseWeight, codeBackground = codeBg)
                }
                Text(
                    text = annotated,
                    style = style,
                    color = color
                )
            }
        }

        is MathNode.Fraction -> {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 2.dp, vertical = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                InlineNodeRow(
                    nodes = node.numerator,
                    style = childStyle.copy(fontWeight = FontWeight.Medium),
                    color = color,
                    baseWeight = FontWeight.Medium,
                    codeBg = codeBg,
                    accentColor = accentColor,
                    nestingDepth = nestingDepth + 1
                )
                HorizontalDivider(
                    thickness = if (nestingDepth == 0) 1.3.dp else 1.dp,
                    color = color.copy(alpha = 0.88f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp)
                )
                InlineNodeRow(
                    nodes = node.denominator,
                    style = childStyle.copy(fontWeight = FontWeight.Medium),
                    color = color,
                    baseWeight = FontWeight.Medium,
                    codeBg = codeBg,
                    accentColor = accentColor,
                    nestingDepth = nestingDepth + 1
                )
            }
        }

        is MathNode.Radical -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 1.dp)
            ) {
                if (!node.index.isNullOrBlank()) {
                    Text(
                        text = MathTextFormatter.format(node.index),
                        style = style.copy(
                            fontSize = (baseFontSp * 0.58f).coerceAtLeast(8.5f).sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = color,
                        modifier = Modifier
                            .align(Alignment.Top)
                            .padding(end = 1.dp)
                    )
                }
                // Crisp vector radical tick connected smoothly to the horizontal vinculum bar
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(9.dp)
                            .fillMaxHeight()
                            .drawBehind {
                                val w = size.width
                                val h = size.height
                                val stroke = Stroke(
                                    width = 1.35.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                                val p = Path().apply {
                                    moveTo(0.5.dp.toPx(), h * 0.58f)
                                    lineTo(w * 0.42f, h - 1.5.dp.toPx())
                                    lineTo(w, 1.dp.toPx())
                                }
                                drawPath(p, color = color.copy(alpha = 0.9f), style = stroke)
                            }
                    )
                    Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.25.dp)
                                .background(color.copy(alpha = 0.9f))
                        )
                        Box(modifier = Modifier.padding(start = 2.dp, end = 3.dp, top = 1.dp)) {
                            InlineNodeRow(
                                nodes = node.radicand,
                                style = style,
                                color = color,
                                baseWeight = baseWeight,
                                codeBg = codeBg,
                                accentColor = accentColor,
                                nestingDepth = nestingDepth + 1
                            )
                        }
                    }
                }
            }
        }

        is MathNode.ReactionArrow -> {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!node.top.isNullOrBlank()) {
                    Text(
                        text = MathTextFormatter.format(node.top),
                        style = style.copy(
                            fontSize = (baseFontSp * 0.68f).coerceAtLeast(9.5f).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = accentColor,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = node.arrow,
                    style = style.copy(
                        fontSize = (baseFontSp * 1.15f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = color
                )
                if (!node.bottom.isNullOrBlank()) {
                    Text(
                        text = MathTextFormatter.format(node.bottom),
                        style = style.copy(
                            fontSize = (baseFontSp * 0.68f).coerceAtLeast(9.5f).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = accentColor.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        is MathNode.Overline -> {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(color.copy(alpha = 0.9f))
                )
                InlineNodeRow(
                    nodes = node.body,
                    style = style,
                    color = color,
                    baseWeight = baseWeight,
                    codeBg = codeBg,
                    accentColor = accentColor,
                    nestingDepth = nestingDepth + 1
                )
            }
        }

        is MathNode.Boxed -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.12f),
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)) {
                    InlineNodeRow(
                        nodes = node.body,
                        style = style.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        baseWeight = FontWeight.Bold,
                        codeBg = codeBg,
                        accentColor = accentColor,
                        nestingDepth = nestingDepth + 1
                    )
                }
            }
        }

        is MathNode.BigOperator -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                if (!node.upper.isNullOrBlank()) {
                    Text(
                        text = MathTextFormatter.format(node.upper),
                        style = style.copy(fontSize = (baseFontSp * 0.64f).coerceAtLeast(9f).sp),
                        color = color,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = node.symbol,
                    style = style.copy(
                        fontSize = (if (node.symbol == "lim") baseFontSp * 0.95f else baseFontSp * 1.45f).sp,
                        fontWeight = if (node.symbol == "lim") FontWeight.SemiBold else FontWeight.Normal,
                        lineHeight = (baseFontSp * 1.35f).sp
                    ),
                    color = color
                )
                if (!node.lower.isNullOrBlank()) {
                    Text(
                        text = MathTextFormatter.format(node.lower),
                        style = style.copy(fontSize = (baseFontSp * 0.64f).coerceAtLeast(9f).sp),
                        color = color,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        is MathNode.Matrix -> {
            MatrixView(
                node = node,
                style = childStyle,
                color = color,
                baseWeight = baseWeight,
                codeBg = codeBg,
                accentColor = accentColor,
                nestingDepth = nestingDepth + 1
            )
        }
    }
}

@Composable
private fun InlineNodeRow(
    nodes: List<MathNode>,
    style: TextStyle,
    color: Color,
    baseWeight: FontWeight?,
    codeBg: Color,
    accentColor: Color,
    nestingDepth: Int
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        nodes.forEach { n ->
            MathNodeView(
                node = n,
                style = style,
                color = color,
                baseWeight = baseWeight,
                codeBg = codeBg,
                accentColor = accentColor,
                nestingDepth = nestingDepth
            )
        }
    }
}

@Composable
private fun MatrixView(
    node: MathNode.Matrix,
    style: TextStyle,
    color: Color,
    baseWeight: FontWeight?,
    codeBg: Color,
    accentColor: Color,
    nestingDepth: Int
) {
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .padding(horizontal = 3.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left delimiter
        Box(
            modifier = Modifier
                .width(if (node.delimiter == MatrixDelimiter.CASES) 10.dp else 7.dp)
                .fillMaxHeight()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    val path = Path()
                    when (node.delimiter) {
                        MatrixDelimiter.PAREN -> {
                            path.moveTo(w * 0.85f, 1f)
                            path.quadraticTo(-w * 0.1f, h / 2f, w * 0.85f, h - 1f)
                            drawPath(path, color = color.copy(alpha = 0.9f), style = stroke)
                        }
                        MatrixDelimiter.BRACKET -> {
                            path.moveTo(w * 0.9f, 1f)
                            path.lineTo(w * 0.25f, 1f)
                            path.lineTo(w * 0.25f, h - 1f)
                            path.lineTo(w * 0.9f, h - 1f)
                            drawPath(path, color = color.copy(alpha = 0.9f), style = stroke)
                        }
                        MatrixDelimiter.PIPE -> {
                            drawLine(color.copy(alpha = 0.9f), Offset(w / 2f, 1f), Offset(w / 2f, h - 1f), strokeWidth = 1.4.dp.toPx())
                        }
                        MatrixDelimiter.CASES -> {
                            val midY = h / 2f
                            path.moveTo(w * 0.9f, 2f)
                            path.quadraticTo(w * 0.35f, 2f, w * 0.35f, midY * 0.65f)
                            path.quadraticTo(w * 0.35f, midY, 1f, midY)
                            path.quadraticTo(w * 0.35f, midY, w * 0.35f, midY + (h - midY) * 0.35f)
                            path.quadraticTo(w * 0.35f, h - 2f, w * 0.9f, h - 2f)
                            drawPath(path, color = color.copy(alpha = 0.9f), style = stroke)
                        }
                    }
                }
        )

        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            node.rows.forEach { rowCells ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowCells.forEach { cellNodes ->
                        InlineNodeRow(
                            nodes = cellNodes,
                            style = style,
                            color = color,
                            baseWeight = baseWeight,
                            codeBg = codeBg,
                            accentColor = accentColor,
                            nestingDepth = nestingDepth
                        )
                    }
                }
            }
        }

        // Right delimiter (omitted for piecewise cases)
        if (node.delimiter != MatrixDelimiter.CASES) {
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .fillMaxHeight()
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                        val path = Path()
                        when (node.delimiter) {
                            MatrixDelimiter.PAREN -> {
                                path.moveTo(w * 0.15f, 1f)
                                path.quadraticTo(w * 1.1f, h / 2f, w * 0.15f, h - 1f)
                                drawPath(path, color = color.copy(alpha = 0.9f), style = stroke)
                            }
                            MatrixDelimiter.BRACKET -> {
                                path.moveTo(w * 0.1f, 1f)
                                path.lineTo(w * 0.75f, 1f)
                                path.lineTo(w * 0.75f, h - 1f)
                                path.lineTo(w * 0.1f, h - 1f)
                                drawPath(path, color = color.copy(alpha = 0.9f), style = stroke)
                            }
                            MatrixDelimiter.PIPE -> {
                                drawLine(color.copy(alpha = 0.9f), Offset(w / 2f, 1f), Offset(w / 2f, h - 1f), strokeWidth = 1.4.dp.toPx())
                            }
                            MatrixDelimiter.CASES -> Unit
                        }
                    }
            )
        }
    }
}

/** Strips `$...$`, `$$...$$`, `\(...\)`, `\[...\]` without breaking inner LaTeX commands. */
private fun stripMathDelimitersPreserveCommands(raw: String): String {
    var s = raw
    s = s.replace("$$", "")
    s = s.replace("\\(", "").replace("\\)", "")
    s = s.replace("\\[", "").replace("\\]", "")
    s = s.replace("$", "")
    return s
}

private fun skipWs(s: String, start: Int): Int {
    var i = start
    while (i < s.length && s[i].isWhitespace()) i++
    return i
}

private fun parseMathNodes(raw: String, depth: Int): List<MathNode> {
    if (raw.isEmpty()) return emptyList()
    if (depth > 5) return listOf(MathNode.Plain(MathTextFormatter.format(raw)))

    val out = mutableListOf<MathNode>()
    val plainBuf = StringBuilder()

    fun flushPlain() {
        if (plainBuf.isNotEmpty()) {
            out.add(MathNode.Plain(plainBuf.toString()))
            plainBuf.clear()
        }
    }

    var i = 0
    while (i < raw.length) {
        if (raw[i] != '\\' || i + 1 >= raw.length) {
            plainBuf.append(raw[i])
            i++
            continue
        }
        var j = i + 1
        if (raw[j].isLetter()) {
            while (j < raw.length && raw[j].isLetter()) j++
        } else {
            plainBuf.append(raw[i])
            plainBuf.append(raw[j])
            i = j + 1
            continue
        }
        val cmd = raw.substring(i + 1, j)
        val after = skipWs(raw, j)

        when (cmd) {
            "frac", "dfrac", "tfrac", "cfrac" -> {
                val nG = MathTextFormatter.extractBraceGroup(raw, after)
                val dG = nG?.let { MathTextFormatter.extractBraceGroup(raw, skipWs(raw, it.second)) }
                if (nG != null && dG != null) {
                    flushPlain()
                    out.add(
                        MathNode.Fraction(
                            numerator = parseMathNodes(nG.first.trim(), depth + 1),
                            denominator = parseMathNodes(dG.first.trim(), depth + 1)
                        )
                    )
                    i = dG.second
                    continue
                }
            }

            "sqrt" -> {
                val optIdx = MathTextFormatter.extractBracketGroup(raw, after)
                val bodyStart = if (optIdx != null) skipWs(raw, optIdx.second) else after
                val bG = MathTextFormatter.extractBraceGroup(raw, bodyStart)
                if (bG != null) {
                    flushPlain()
                    out.add(
                        MathNode.Radical(
                            index = optIdx?.first?.trim(),
                            radicand = parseMathNodes(bG.first.trim(), depth + 1)
                        )
                    )
                    i = bG.second
                    continue
                }
            }

            "xrightarrow", "xleftarrow", "xrightleftharpoons" -> {
                val arrow = when (cmd) {
                    "xleftarrow" -> "←"
                    "xrightleftharpoons" -> "⇌"
                    else -> "→"
                }
                val below = MathTextFormatter.extractBracketGroup(raw, after)
                val aboveStart = if (below != null) skipWs(raw, below.second) else after
                val above = MathTextFormatter.extractBraceGroup(raw, aboveStart)
                if (above != null) {
                    flushPlain()
                    out.add(
                        MathNode.ReactionArrow(
                            top = above.first.trim().takeIf { it.isNotEmpty() },
                            bottom = below?.first?.trim()?.takeIf { it.isNotEmpty() },
                            arrow = arrow
                        )
                    )
                    i = above.second
                    continue
                }
            }

            "ce" -> {
                val g = MathTextFormatter.extractBraceGroup(raw, after)
                if (g != null && (g.first.contains("->") || g.first.contains("<=>"))) {
                    val expr = g.first
                    val arrowMatch = Regex("""<=>|->(?:\[[^\]]*\]){0,2}""").find(expr)
                    if (arrowMatch != null) {
                        val beforeArrow = expr.substring(0, arrowMatch.range.first).trim()
                        val afterArrow = expr.substring(arrowMatch.range.last + 1).trim()
                        val token = arrowMatch.value
                        val brackets = Regex("""\[([^\]]*)\]""").findAll(token).map { it.groupValues[1] }.toList()
                        flushPlain()
                        if (beforeArrow.isNotEmpty()) {
                            out.add(MathNode.Plain(MathTextFormatter.formatChemExpr(beforeArrow)))
                        }
                        out.add(
                            MathNode.ReactionArrow(
                                top = brackets.getOrNull(0)?.takeIf { it.isNotBlank() },
                                bottom = brackets.getOrNull(1)?.takeIf { it.isNotBlank() },
                                arrow = if (token.startsWith("<=>")) "⇌" else "→"
                            )
                        )
                        if (afterArrow.isNotEmpty()) {
                            out.add(MathNode.Plain(MathTextFormatter.formatChemExpr(afterArrow)))
                        }
                        i = g.second
                        continue
                    }
                }
            }

            "overline" -> {
                val g = MathTextFormatter.extractBraceGroup(raw, after)
                if (g != null) {
                    flushPlain()
                    out.add(MathNode.Overline(parseMathNodes(g.first.trim(), depth + 1)))
                    i = g.second
                    continue
                }
            }

            "boxed" -> {
                val g = MathTextFormatter.extractBraceGroup(raw, after)
                if (g != null) {
                    flushPlain()
                    out.add(MathNode.Boxed(parseMathNodes(g.first.trim(), depth + 1)))
                    i = g.second
                    continue
                }
            }

            "sum", "prod", "int", "oint", "iint", "lim" -> {
                val symbol = when (cmd) {
                    "sum" -> "∑"
                    "prod" -> "∏"
                    "int" -> "∫"
                    "oint" -> "∮"
                    "iint" -> "∬"
                    else -> "lim"
                }
                var cursor = after
                // Optional \limits
                if (raw.startsWith("\\limits", cursor)) {
                    cursor = skipWs(raw, cursor + 7)
                }
                var lower: String? = null
                var upper: String? = null
                repeat(2) {
                    if (cursor < raw.length && raw[cursor] == '_') {
                        val subAfter = skipWs(raw, cursor + 1)
                        val g = MathTextFormatter.extractBraceGroup(raw, subAfter)
                        if (g != null) {
                            lower = g.first.trim()
                            cursor = skipWs(raw, g.second)
                        } else if (subAfter < raw.length) {
                            lower = raw[subAfter].toString()
                            cursor = skipWs(raw, subAfter + 1)
                        }
                    } else if (cursor < raw.length && raw[cursor] == '^') {
                        val supAfter = skipWs(raw, cursor + 1)
                        val g = MathTextFormatter.extractBraceGroup(raw, supAfter)
                        if (g != null) {
                            upper = g.first.trim()
                            cursor = skipWs(raw, g.second)
                        } else if (supAfter < raw.length) {
                            upper = raw[supAfter].toString()
                            cursor = skipWs(raw, supAfter + 1)
                        }
                    }
                }
                if (lower != null || upper != null) {
                    flushPlain()
                    out.add(MathNode.BigOperator(symbol = symbol, lower = lower, upper = upper))
                    i = cursor
                    continue
                }
            }

            "begin" -> {
                val envG = MathTextFormatter.extractBraceGroup(raw, after)
                if (envG != null) {
                    val env = envG.first.trim()
                    val endTag = "\\end{$env}"
                    val endIdx = raw.indexOf(endTag, envG.second)
                    if (endIdx >= 0 && env in setOf("pmatrix", "bmatrix", "vmatrix", "cases", "matrix")) {
                        val body = raw.substring(envG.second, endIdx).trim()
                        val delim = when (env) {
                            "bmatrix" -> MatrixDelimiter.BRACKET
                            "vmatrix" -> MatrixDelimiter.PIPE
                            "cases" -> MatrixDelimiter.CASES
                            else -> MatrixDelimiter.PAREN
                        }
                        val matrixRows = body.split("\\\\")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { rowStr ->
                                rowStr.split("&").map { cell ->
                                    parseMathNodes(cell.trim(), depth + 1)
                                }
                            }
                        if (matrixRows.isNotEmpty()) {
                            flushPlain()
                            out.add(MathNode.Matrix(rows = matrixRows, delimiter = delim))
                            i = endIdx + endTag.length
                            continue
                        }
                    }
                }
            }
        }

        plainBuf.append(raw.substring(i, j))
        i = j
    }
    flushPlain()
    return out
}

/** Splits long Plain nodes into word chunks so FlowRow wraps Vietnamese sentences cleanly around fractions/radicals. */
private fun splitPlainNodesForWrap(nodes: List<MathNode>): List<MathNode> {
    if (nodes.size <= 1) return nodes
    val result = mutableListOf<MathNode>()
    nodes.forEach { node ->
        if (node is MathNode.Plain && node.text.length > 18 && node.text.contains(' ')) {
            node.text.split(Regex("""(?<=\s)|(?=\s)"""))
                .filter { it.isNotEmpty() && !it.all(Char::isWhitespace) }
                .forEach { word -> result.add(MathNode.Plain(word)) }
        } else if (node is MathNode.Plain) {
            val trimmed = node.text.trim()
            if (trimmed.isNotEmpty()) result.add(MathNode.Plain(trimmed))
        } else {
            result.add(node)
        }
    }
    return result
}

private fun cleanUnmatchedMarkdownStars(raw: String): String {
    val starCount = raw.count { it == '*' }
    if (starCount == 0 || starCount % 2 == 0) return raw
    var s = STRAY_UNMATCHED_STAR_AFTER_PUNCT.replace(raw, "$1")
    if (s.count { it == '*' } % 2 != 0) {
        s = STRAY_UNMATCHED_STAR_BEFORE_WORD.replace(s, "")
    }
    return s
}

private fun buildRichMathAnnotatedString(
    raw: String,
    baseWeight: FontWeight?,
    codeBackground: Color
): AnnotatedString {
    val formatted = cleanUnmatchedMarkdownStars(MathTextFormatter.format(raw))
    val hasRich = formatted.contains('*') ||
        formatted.contains("~~") ||
        formatted.contains('`') ||
        formatted.contains("^(") ||
        INLINE_SCRIPT_REGEX.containsMatchIn(formatted)

    if (!hasRich) {
        return if (baseWeight != null) {
            buildAnnotatedString { withStyle(SpanStyle(fontWeight = baseWeight)) { append(formatted) } }
        } else {
            AnnotatedString(formatted)
        }
    }

    return buildAnnotatedString {
        var cursor = 0
        val matches = INLINE_FORMAT_REGEX.findAll(formatted).toList()
        if (matches.isEmpty()) {
            appendWithScriptSpans(formatted, SpanStyle(fontWeight = baseWeight))
            return@buildAnnotatedString
        }
        for (m in matches) {
            if (m.range.first > cursor) {
                appendWithScriptSpans(
                    formatted.substring(cursor, m.range.first),
                    SpanStyle(fontWeight = baseWeight)
                )
            }
            when {
                m.groupValues[2].isNotEmpty() -> {
                    // **bold**
                    appendWithScriptSpans(m.groupValues[2], SpanStyle(fontWeight = FontWeight.Bold))
                }
                m.groupValues[4].isNotEmpty() -> {
                    // ~~strike~~
                    appendWithScriptSpans(
                        m.groupValues[4],
                        SpanStyle(fontWeight = baseWeight, textDecoration = TextDecoration.LineThrough)
                    )
                }
                m.groupValues[6].isNotEmpty() -> {
                    // `inline code`
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            background = codeBackground,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(" ${m.groupValues[6]} ")
                    }
                }
                m.groupValues[8].isNotEmpty() -> {
                    // *italic*
                    appendWithScriptSpans(
                        m.groupValues[8],
                        SpanStyle(fontWeight = baseWeight, fontStyle = FontStyle.Italic)
                    )
                }
            }
            cursor = m.range.last + 1
        }
        if (cursor < formatted.length) {
            appendWithScriptSpans(
                formatted.substring(cursor),
                SpanStyle(fontWeight = baseWeight)
            )
        }
    }
}

private fun AnnotatedString.Builder.appendWithScriptSpans(
    segment: String,
    baseStyle: SpanStyle
) {
    val matches = INLINE_SCRIPT_REGEX.findAll(segment).toList()
    if (matches.isEmpty()) {
        withStyle(baseStyle) { append(segment) }
        return
    }
    var cursor = 0
    for (m in matches) {
        if (m.range.first > cursor) {
            withStyle(baseStyle) { append(segment.substring(cursor, m.range.first)) }
        }
        val supGroup = m.groupValues[1]
        val subGroup = m.groupValues[2]
        if (supGroup.isNotEmpty()) {
            withStyle(
                baseStyle.copy(
                    baselineShift = BaselineShift.Superscript,
                    fontSize = 11.sp
                )
            ) { append(supGroup) }
        } else if (subGroup.isNotEmpty()) {
            withStyle(
                baseStyle.copy(
                    baselineShift = BaselineShift.Subscript,
                    fontSize = 11.sp
                )
            ) { append(subGroup) }
        }
        cursor = m.range.last + 1
    }
    if (cursor < segment.length) {
        withStyle(baseStyle) { append(segment.substring(cursor)) }
    }
}
