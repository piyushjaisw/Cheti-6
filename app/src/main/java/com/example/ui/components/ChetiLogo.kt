package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AccentEnd
import com.example.ui.theme.AccentStart

/**
 * Displays the user-provided CHETI AI glowing purple/neon logo image framed cleanly.
 */
@Composable
fun ChetiLogoBadge(
    size: Dp = 36.dp,
    cornerRadius: Dp = 11.dp,
    showGlow: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showGlow) Modifier.shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(cornerRadius),
                    ambientColor = AccentStart.copy(alpha = 0.65f),
                    spotColor = AccentEnd.copy(alpha = 0.7f)
                ) else Modifier
            )
            .clip(RoundedCornerShape(cornerRadius))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(AccentStart.copy(alpha = 0.85f), AccentEnd.copy(alpha = 0.55f))
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.cheti_logo,
            contentDescription = "CHETI AI Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Minimal vector C + sparkle mark for subtle avatars or accent chips.
 */
@Composable
fun ChetiMiniVectorMark(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(Brush.linearGradient(listOf(AccentStart, AccentEnd))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawArc(
                color = Color.White,
                startAngle = 45f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(w * 0.22f, h * 0.24f),
                size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.52f),
                style = Stroke(width = w * 0.12f, cap = StrokeCap.Round)
            )
            val cx = w * 0.76f
            val cy = h * 0.26f
            val r = w * 0.12f
            val star = Path().apply {
                moveTo(cx, cy - r)
                quadraticTo(cx, cy, cx + r, cy)
                quadraticTo(cx, cy, cx, cy + r)
                quadraticTo(cx, cy, cx - r, cy)
                quadraticTo(cx, cy, cx, cy - r)
                close()
            }
            drawPath(star, Color.White)
        }
    }
}
