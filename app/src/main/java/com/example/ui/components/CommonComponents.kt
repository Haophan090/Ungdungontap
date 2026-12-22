package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SubjectBioBg
import com.example.ui.theme.SubjectBioFg
import com.example.ui.theme.SubjectChemBg
import com.example.ui.theme.SubjectChemFg
import com.example.ui.theme.SubjectCsBg
import com.example.ui.theme.SubjectCsFg
import com.example.ui.theme.SubjectEnglishBg
import com.example.ui.theme.SubjectEnglishFg
import com.example.ui.theme.SubjectHistoryBg
import com.example.ui.theme.SubjectHistoryFg
import com.example.ui.theme.SubjectMathBg
import com.example.ui.theme.SubjectMathFg
import com.example.ui.theme.SubjectPhysicsBg
import com.example.ui.theme.SubjectPhysicsFg
import com.example.util.TapSoundManager

data class SubjectStyle(
    val icon: ImageVector,
    val bg: Color,
    val fg: Color,
    val imageRes: Int
)

fun subjectStyleFor(subject: String): SubjectStyle = when {
    subject.contains("Toán", ignoreCase = true) ->
        SubjectStyle(Icons.Rounded.Calculate, SubjectMathBg, SubjectMathFg, R.drawable.img_subj_math_1797841582596)
    subject.contains("Lý", ignoreCase = true) || subject.contains("Lí", ignoreCase = true) ->
        SubjectStyle(Icons.Rounded.Bolt, SubjectPhysicsBg, SubjectPhysicsFg, R.drawable.img_subj_physics_1797841582396)
    subject.contains("Hoá", ignoreCase = true) || subject.contains("Hóa", ignoreCase = true) ->
        SubjectStyle(Icons.Rounded.Science, SubjectChemBg, SubjectChemFg, R.drawable.img_subj_chemistry_1797841582096)
    subject.contains("Sinh", ignoreCase = true) ->
        SubjectStyle(Icons.Rounded.Biotech, SubjectBioBg, SubjectBioFg, R.drawable.img_subj_biology_1797841584821)
    subject.contains("Sử", ignoreCase = true) ->
        SubjectStyle(Icons.Rounded.HistoryEdu, SubjectHistoryBg, SubjectHistoryFg, R.drawable.img_subj_history_1797841583997)
    subject.contains("Tin", ignoreCase = true) ->
        SubjectStyle(Icons.Rounded.Code, SubjectCsBg, SubjectCsFg, R.drawable.img_subj_cs_1797841584197)
    subject.contains("Anh", ignoreCase = true) ->
        SubjectStyle(Icons.Rounded.Translate, SubjectEnglishBg, SubjectEnglishFg, R.drawable.img_subj_english_1797841586148)
    else ->
        SubjectStyle(Icons.Rounded.AutoStories, SubjectMathBg, SubjectMathFg, R.drawable.img_subj_math_1797841582596)
}

@Composable
fun SoftPillBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AiryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = {
                TapSoundManager.playCurrent()
                onClick()
            },
            modifier = modifier,
            shape = RoundedCornerShape(20.dp),
            color = containerColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            content()
        }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(20.dp),
            color = containerColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            content()
        }
    }
}

@Composable
fun SubjectIconBox(
    subject: String,
    sizeDp: Int = 46,
    modifier: Modifier = Modifier
) {
    val style = subjectStyleFor(subject)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(style.bg),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = style.imageRes),
            contentDescription = subject,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}

fun formatDurationSeconds(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}
