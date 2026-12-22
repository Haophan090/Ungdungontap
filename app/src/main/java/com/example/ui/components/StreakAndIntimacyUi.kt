package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CampfireCelebration
import com.example.data.StreakIntimacyHelper
import kotlinx.coroutines.delay
import kotlin.math.sin

private val FlameOrange = Color(0xFFFF6B00)
private val FlameGold = Color(0xFFFFB703)
private val HeartPink = Color(0xFFE11D48)

@Composable
fun CampfireStreakOverlay(
    celebration: CampfireCelebration?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(celebration) {
        if (celebration != null) {
            delay(2_600L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = celebration != null,
        enter = fadeIn(tween(240)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.72f),
        exit = fadeOut(tween(300)) + scaleOut(tween(240), targetScale = 0.85f),
        modifier = modifier.fillMaxSize()
    ) {
        val item = celebration ?: return@AnimatedVisibility
        val infinite = rememberInfiniteTransition(label = "campfire_glow")
        val flickerScale by infinite.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flicker_scale"
        )
        val sparkProgress by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spark_progress"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB3070D19))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("campfire_streak_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(24.dp)
            ) {
                // Soft radial fire halo behind the card
                Box(
                    modifier = Modifier
                        .size(290.dp)
                        .graphicsLayer {
                            scaleX = flickerScale
                            scaleY = flickerScale
                        }
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    FlameGold.copy(alpha = 0.42f),
                                    FlameOrange.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF0B1220),
                    border = BorderStroke(1.5.dp, FlameGold.copy(alpha = 0.6f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier.size(width = 276.dp, height = 340.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = FlameOrange.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, FlameGold.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = FlameGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "THẮP SÁNG CHUỖI NGÀY!",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = FlameGold,
                                        letterSpacing = 0.6.sp
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(164.dp)
                                    .graphicsLayer {
                                        scaleX = flickerScale
                                        scaleY = flickerScale
                                    }
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_campfire_streak_1797943683629),
                                    contentDescription = "Lửa trại chuỗi nhắn tin",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(22.dp))
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${item.streakDays} ngày liên tiếp",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Cùng ${item.friendName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = HeartPink,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "+${StreakIntimacyHelper.POINTS_PER_DAY} thân mật • ${item.tierLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFD1DC)
                                    )
                                }
                            }
                        }

                        // Rising glowing ember sparks across the celebration card
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sparks = listOf(0.18f, 0.31f, 0.44f, 0.56f, 0.69f, 0.82f, 0.38f, 0.63f)
                            sparks.forEachIndexed { idx, xFrac ->
                                val phase = (sparkProgress + idx * 0.14f) % 1f
                                val x = size.width * xFrac + sin(phase * 6.28f + idx) * 14f
                                val y = size.height * (0.76f - phase * 0.62f)
                                val alpha = (1f - phase).coerceIn(0f, 1f) * 0.85f
                                drawCircle(
                                    color = if (idx % 2 == 0) FlameGold.copy(alpha = alpha) else Color(0xFFFF90B3).copy(alpha = alpha),
                                    radius = if (idx % 3 == 0) 5f else 3.5f,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompactStreakPill(
    streakDays: Int,
    intimacyPoints: Int,
    streakStatus: String,
    modifier: Modifier = Modifier
) {
    val bgColor = when (streakStatus) {
        "ACTIVE" -> FlameOrange.copy(alpha = 0.14f)
        "PENDING" -> FlameGold.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val fgColor = when (streakStatus) {
        "ACTIVE" -> Color(0xFFEA580C)
        "PENDING" -> Color(0xFFB45309)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = when (streakStatus) {
                    "ACTIVE" -> "$streakDays"
                    "PENDING" -> "..."
                    else -> "0"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
            if (intimacyPoints > 0) {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = HeartPink,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "${StreakIntimacyHelper.heartsCount(intimacyPoints)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = HeartPink
                )
            }
        }
    }
}

@Composable
fun IntimacyHeartsCard(
    points: Int,
    streakDays: Int,
    streakStatus: String,
    todayMessages: Int = 0,
    isLitToday: Boolean = false,
    title: String = "Chuỗi & Độ thân mật",
    modifier: Modifier = Modifier
) {
    val hearts = remember(points) { StreakIntimacyHelper.heartsCount(points) }
    val tier = remember(points) { StreakIntimacyHelper.tierLabel(points) }
    val progress = remember(points) { StreakIntimacyHelper.tierProgress(points) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFFFF1F2).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, HeartPink.copy(alpha = 0.22f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF881337)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when (streakStatus) {
                        "ACTIVE" -> FlameOrange.copy(alpha = 0.16f)
                        "PENDING" -> FlameGold.copy(alpha = 0.2f)
                        else -> Color.Black.copy(alpha = 0.06f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (streakStatus == "ACTIVE") Color(0xFFEA580C) else Color(0xFF78350F),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when (streakStatus) {
                                "ACTIVE" -> "$streakDays ngày"
                                "PENDING" -> "Đang chờ"
                                else -> "Chưa bật"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (streakStatus == "ACTIVE") Color(0xFFC2410C) else Color(0xFF78350F)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(5) { idx ->
                        val filled = idx < hearts
                        Icon(
                            imageVector = if (filled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (filled) HeartPink else HeartPink.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "$points điểm • $tier",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9F1239)
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                color = HeartPink,
                trackColor = HeartPink.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            if (streakStatus == "ACTIVE") {
                Text(
                    text = if (isLitToday) {
                        "Đã thắp lửa trại hôm nay ✨"
                    } else {
                        "Hôm nay: $todayMessages/${StreakIntimacyHelper.DAILY_MESSAGE_TARGET} tin nhắn để thắp chuỗi"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = Color(0xFF9F1239).copy(alpha = 0.85f)
                )
            }
        }
    }
}
