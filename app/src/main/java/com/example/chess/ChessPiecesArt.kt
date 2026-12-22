package com.example.chess

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Crisp Staunton-style 2D vector chess pieces rendered cleanly via Jetpack Compose Canvas
 * with subtle shading, outlines, and grounded shadows for sharp contrast on any board square.
 */
@Composable
fun ChessPieceIcon(
    piece: ChessPiece,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val isWhite = piece.color == PieceColor.WHITE

        val fillBrush = if (isWhite) {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE7DEC8)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A)))
        }
        val strokeColor = if (isWhite) Color(0xFF334155) else Color(0xFF020617)
        val highlight = if (isWhite) Color(0xFFFFFFFF).copy(alpha = 0.8f) else Color(0xFFCBD5E1).copy(alpha = 0.35f)
        val stroke = Stroke(width = (w * 0.045f).coerceAtLeast(1.8f), cap = StrokeCap.Round)

        // Contact shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(w * 0.16f, h * 0.83f),
            size = Size(w * 0.68f, h * 0.11f)
        )

        when (piece.type) {
            PieceType.PAWN -> {
                val p = Path().apply {
                    moveTo(w * 0.25f, h * 0.86f)
                    lineTo(w * 0.75f, h * 0.86f)
                    quadraticTo(w * 0.65f, h * 0.62f, w * 0.58f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.50f)
                    quadraticTo(w * 0.35f, h * 0.62f, w * 0.25f, h * 0.86f)
                    close()
                }
                drawPath(p, brush = fillBrush)
                drawPath(p, color = strokeColor, style = stroke)
                // Collar
                drawRoundRect(brush = fillBrush, Offset(w * 0.35f, h * 0.46f), Size(w * 0.30f, h * 0.08f), CornerRadius(6f, 6f))
                drawRoundRect(color = strokeColor, Offset(w * 0.35f, h * 0.46f), Size(w * 0.30f, h * 0.08f), CornerRadius(6f, 6f), style = stroke)
                // Head
                drawCircle(brush = fillBrush, radius = w * 0.165f, center = Offset(w * 0.50f, h * 0.30f))
                drawCircle(color = strokeColor, radius = w * 0.165f, center = Offset(w * 0.50f, h * 0.30f), style = stroke)
                drawCircle(color = highlight, radius = w * 0.045f, center = Offset(w * 0.44f, h * 0.24f))
            }

            PieceType.ROOK -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.86f)
                    lineTo(w * 0.80f, h * 0.86f)
                    lineTo(w * 0.72f, h * 0.74f)
                    lineTo(w * 0.66f, h * 0.40f)
                    lineTo(w * 0.76f, h * 0.32f)
                    lineTo(w * 0.76f, h * 0.16f)
                    lineTo(w * 0.64f, h * 0.16f)
                    lineTo(w * 0.64f, h * 0.24f)
                    lineTo(w * 0.56f, h * 0.24f)
                    lineTo(w * 0.56f, h * 0.16f)
                    lineTo(w * 0.44f, h * 0.16f)
                    lineTo(w * 0.44f, h * 0.24f)
                    lineTo(w * 0.36f, h * 0.24f)
                    lineTo(w * 0.36f, h * 0.16f)
                    lineTo(w * 0.24f, h * 0.16f)
                    lineTo(w * 0.24f, h * 0.32f)
                    lineTo(w * 0.34f, h * 0.40f)
                    lineTo(w * 0.28f, h * 0.74f)
                    close()
                }
                drawPath(p, brush = fillBrush)
                drawPath(p, color = strokeColor, style = stroke)
                drawLine(highlight, Offset(w * 0.40f, h * 0.44f), Offset(w * 0.37f, h * 0.70f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
            }

            PieceType.KNIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.86f)
                    quadraticTo(w * 0.74f, h * 0.48f, w * 0.60f, h * 0.22f)
                    lineTo(w * 0.52f, h * 0.12f)
                    lineTo(w * 0.44f, h * 0.22f)
                    quadraticTo(w * 0.24f, h * 0.34f, w * 0.20f, h * 0.48f)
                    quadraticTo(w * 0.24f, h * 0.56f, w * 0.36f, h * 0.52f)
                    quadraticTo(w * 0.46f, h * 0.48f, w * 0.44f, h * 0.58f)
                    quadraticTo(w * 0.32f, h * 0.68f, w * 0.22f, h * 0.86f)
                    close()
                }
                drawPath(p, brush = fillBrush)
                drawPath(p, color = strokeColor, style = stroke)
                drawCircle(color = strokeColor, radius = w * 0.032f, center = Offset(w * 0.42f, h * 0.34f))
                drawLine(highlight, Offset(w * 0.58f, h * 0.28f), Offset(w * 0.67f, h * 0.62f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
            }

            PieceType.BISHOP -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.86f)
                    quadraticTo(w * 0.64f, h * 0.64f, w * 0.60f, h * 0.50f)
                    cubicTo(w * 0.76f, h * 0.38f, w * 0.64f, h * 0.20f, w * 0.50f, h * 0.16f)
                    cubicTo(w * 0.36f, h * 0.20f, w * 0.24f, h * 0.38f, w * 0.40f, h * 0.50f)
                    quadraticTo(w * 0.36f, h * 0.64f, w * 0.22f, h * 0.86f)
                    close()
                }
                drawPath(p, brush = fillBrush)
                drawPath(p, color = strokeColor, style = stroke)
                drawCircle(brush = fillBrush, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.12f))
                drawCircle(color = strokeColor, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.12f), style = stroke)
                // Miter diagonal slit
                drawLine(strokeColor, Offset(w * 0.44f, h * 0.32f), Offset(w * 0.58f, h * 0.42f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
            }

            PieceType.QUEEN -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.86f)
                    lineTo(w * 0.80f, h * 0.86f)
                    lineTo(w * 0.72f, h * 0.66f)
                    lineTo(w * 0.86f, h * 0.30f)
                    lineTo(w * 0.64f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.36f, h * 0.48f)
                    lineTo(w * 0.14f, h * 0.30f)
                    lineTo(w * 0.28f, h * 0.66f)
                    close()
                }
                drawPath(p, brush = fillBrush)
                drawPath(p, color = strokeColor, style = stroke)
                // Crown jewels
                listOf(Offset(0.14f, 0.26f), Offset(0.50f, 0.16f), Offset(0.86f, 0.26f)).forEach { (fx, fy) ->
                    drawCircle(brush = fillBrush, radius = w * 0.055f, center = Offset(w * fx, h * fy))
                    drawCircle(color = strokeColor, radius = w * 0.055f, center = Offset(w * fx, h * fy), style = stroke)
                }
                drawLine(highlight, Offset(w * 0.32f, h * 0.74f), Offset(w * 0.68f, h * 0.74f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
            }

            PieceType.KING -> {
                // Cross finial
                drawLine(strokeColor, Offset(w * 0.50f, h * 0.06f), Offset(w * 0.50f, h * 0.24f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(strokeColor, Offset(w * 0.40f, h * 0.13f), Offset(w * 0.60f, h * 0.13f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.86f)
                    lineTo(w * 0.80f, h * 0.86f)
                    lineTo(w * 0.72f, h * 0.64f)
                    cubicTo(w * 0.88f, h * 0.44f, w * 0.72f, h * 0.24f, w * 0.50f, h * 0.32f)
                    cubicTo(w * 0.28f, h * 0.24f, w * 0.12f, h * 0.44f, w * 0.28f, h * 0.64f)
                    close()
                }
                drawPath(p, brush = fillBrush)
                drawPath(p, color = strokeColor, style = stroke)
                drawLine(highlight, Offset(w * 0.32f, h * 0.74f), Offset(w * 0.68f, h * 0.74f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
            }
        }
    }
}
