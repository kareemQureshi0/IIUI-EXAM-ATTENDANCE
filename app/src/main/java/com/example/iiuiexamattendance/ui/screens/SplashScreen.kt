package com.example.iiuiexamattendance.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.iiuiexamattendance.ui.theme.IiuiEmerald
import com.example.iiuiexamattendance.ui.theme.IiuiEmeraldDark
import com.example.iiuiexamattendance.ui.theme.IiuiGold
import kotlinx.coroutines.delay

/**
 * Custom Geometric Vector Emblem: Academic Shield + Optical Scan Reticle + Verification Check.
 * Reusable across Splash, Headers, and Export Reports.
 */
@Composable
fun IIUIExamCrestLogo(
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    lightOnDark: Boolean = true
) {
    val shieldFill = if (lightOnDark) Color.White else IiuiEmerald
    val innerCutout = if (lightOnDark) IiuiEmeraldDark else Color.White
    val accentGold = IiuiGold

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // 1. Academic Shield Outer Contour
        val shieldPath = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.88f, h * 0.20f)
            lineTo(w * 0.88f, h * 0.52f)
            cubicTo(
                w * 0.88f, h * 0.74f,
                w * 0.68f, h * 0.88f,
                w * 0.50f, h * 0.95f
            )
            cubicTo(
                w * 0.32f, h * 0.88f,
                w * 0.12f, h * 0.74f,
                w * 0.12f, h * 0.52f
            )
            lineTo(w * 0.12f, h * 0.20f)
            close()
        }
        drawPath(path = shieldPath, color = shieldFill)

        // 2. Gold Inner Rim Accent
        drawPath(
            path = shieldPath,
            color = accentGold,
            style = Stroke(width = w * 0.032f, join = StrokeJoin.Round)
        )

        // 3. Optical QR Corner Reticle inside Shield
        val strokeW = w * 0.042f
        val left = w * 0.31f
        val right = w * 0.69f
        val top = h * 0.30f
        val bottom = h * 0.64f
        val bracket = w * 0.09f

        // Top-left bracket
        drawLine(innerCutout, Offset(left, top + bracket), Offset(left, top), strokeW, StrokeCap.Square)
        drawLine(innerCutout, Offset(left, top), Offset(left + bracket, top), strokeW, StrokeCap.Square)
        // Top-right bracket
        drawLine(innerCutout, Offset(right - bracket, top), Offset(right, top), strokeW, StrokeCap.Square)
        drawLine(innerCutout, Offset(right, top), Offset(right, top + bracket), strokeW, StrokeCap.Square)
        // Bottom-left bracket
        drawLine(innerCutout, Offset(left, bottom - bracket), Offset(left, bottom), strokeW, StrokeCap.Square)
        drawLine(innerCutout, Offset(left, bottom), Offset(left + bracket, bottom), strokeW, StrokeCap.Square)
        // Bottom-right bracket
        drawLine(innerCutout, Offset(right - bracket, bottom), Offset(right, bottom), strokeW, StrokeCap.Square)
        drawLine(innerCutout, Offset(right, bottom - bracket), Offset(right, bottom), strokeW, StrokeCap.Square)

        // 4. Center Verification Checkmark
        val checkPath = Path().apply {
            moveTo(w * 0.39f, h * 0.48f)
            lineTo(w * 0.47f, h * 0.56f)
            lineTo(w * 0.62f, h * 0.40f)
        }
        drawPath(
            path = checkPath,
            color = accentGold,
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 5. Gold Base Bar
        drawRoundRect(
            color = accentGold,
            topLeft = Offset(w * 0.40f, h * 0.72f),
            size = Size(w * 0.20f, h * 0.035f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    var startAnim by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.88f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "logoScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "logoAlpha"
    )

    LaunchedEffect(Unit) {
        startAnim = true
        delay(1450)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IiuiEmeraldDark)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
                .padding(horizontal = 32.dp)
        ) {
            IIUIExamCrestLogo(size = 104.dp, lightOnDark = true)

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "IIUI EXAMINATION CONTROL",
                color = IiuiGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Hall Attendance & Verification",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalDivider(
                modifier = Modifier.width(64.dp),
                thickness = 1.5.dp,
                color = IiuiGold.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "International Islamic University, Islamabad",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 13.sp
            )
        }

        Text(
            text = "OFFLINE-FIRST INVIGILATION SYSTEM",
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}