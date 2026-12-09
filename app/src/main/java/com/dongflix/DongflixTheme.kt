package com.dongflix

import android.app.Activity
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

object DongflixThemeHelper {
    @Volatile
    private var cachedFamily: FontFamily? = null

    fun enableEdgeToEdgeTransparentBars(activity: Activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        activity.window.statusBarColor = AndroidColor.TRANSPARENT
        activity.window.navigationBarColor = AndroidColor.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.window.isNavigationBarContrastEnforced = false
            activity.window.isStatusBarContrastEnforced = false
        }
    }

    fun getOutfitFontFamily(context: Context): FontFamily {
        cachedFamily?.let { return it }
        return try {
            val am = context.assets
            val fam = FontFamily(
                Font("fonts/outfit_reguler.ttf", am, FontWeight.Normal),
                Font("fonts/outfit_medium.ttf", am, FontWeight.Medium),
                Font("fonts/outfit_bold.ttf", am, FontWeight.Bold)
            )
            cachedFamily = fam
            fam
        } catch (_: Exception) {
            FontFamily.SansSerif
        }
    }

    val ThumbUpVector: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThumbUp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 10f)
                verticalLineTo(21f)
                moveTo(7f, 10f)
                lineTo(11f, 3f)
                curveTo(12.2f, 3f, 13.5f, 4.1f, 13.5f, 5.5f)
                verticalLineTo(9f)
                horizontalLineTo(19f)
                curveTo(20.1f, 9f, 21f, 10f, 20.8f, 11.1f)
                lineTo(19.5f, 19.1f)
                curveTo(19.3f, 20.2f, 18.4f, 21f, 17.3f, 21f)
                horizontalLineTo(7f)
                moveTo(7f, 10f)
                horizontalLineTo(4f)
                curveTo(3.4f, 10f, 3f, 10.4f, 3f, 11f)
                verticalLineTo(20f)
                curveTo(3f, 20.6f, 3.4f, 21f, 4f, 21f)
                horizontalLineTo(7f)
            }
        }.build()
    }

    val ThumbDownVector: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThumbDown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 14f)
                verticalLineTo(3f)
                moveTo(17f, 14f)
                lineTo(13f, 21f)
                curveTo(11.8f, 21f, 10.5f, 19.9f, 10.5f, 18.5f)
                verticalLineTo(15f)
                horizontalLineTo(5f)
                curveTo(3.9f, 15f, 3f, 14f, 3.2f, 12.9f)
                lineTo(4.5f, 4.9f)
                curveTo(4.7f, 3.8f, 5.6f, 3f, 6.7f, 3f)
                horizontalLineTo(17f)
                moveTo(17f, 14f)
                horizontalLineTo(20f)
                curveTo(20.6f, 14f, 21f, 13.6f, 21f, 13f)
                verticalLineTo(4f)
                curveTo(21f, 3.4f, 20.6f, 3f, 20f, 3f)
                horizontalLineTo(17f)
            }
        }.build()
    }

    val SparkleIconVector: ImageVector by lazy {
        ImageVector.Builder(
            name = "SparkleIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2f)
                lineTo(14.6f, 9.4f)
                lineTo(22f, 12f)
                lineTo(14.6f, 14.6f)
                lineTo(12f, 22f)
                lineTo(9.4f, 14.6f)
                lineTo(2f, 12f)
                lineTo(9.4f, 9.4f)
                close()
            }
        }.build()
    }
}

fun Modifier.dongflixPressClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = rememberRipple(bounded = true, color = Color(0x38FFFFFF)),
            enabled = enabled,
            onClick = onClick
        )
}

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.dongflixCombinedClick(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "combinedPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
        .combinedClickable(
            interactionSource = interactionSource,
            indication = rememberRipple(bounded = true, color = Color(0x38FFFFFF)),
            enabled = enabled,
            onLongClick = onLongClick,
            onClick = onClick
        )
}

@Composable
fun DongflixComposeTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val family = remember(ctx) { DongflixThemeHelper.getOutfitFontFamily(ctx) }
    val base = Typography()
    val outfitTypography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family)
    )
    val rippleIndication: Indication = rememberRipple(bounded = true, color = Color(0x33FFFFFF))
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color(0xFF0B0C10),
            surface = Color(0xFF111318),
            primary = Color(0xFF38BDF8),
            onPrimary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White
        ),
        typography = outfitTypography
    ) {
        CompositionLocalProvider(LocalIndication provides rippleIndication) {
            content()
        }
    }
}

@Composable
fun SparkleOverlay(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "sparkle")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "sparklePhase"
    )
    val points = remember {
        listOf(
            Triple(0.18f, 0.22f, 6.5f),
            Triple(0.84f, 0.16f, 5.0f),
            Triple(0.93f, 0.54f, 7.5f),
            Triple(0.26f, 0.86f, 5.5f),
            Triple(0.08f, 0.58f, 6.0f)
        )
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        points.forEachIndexed { idx, (px, py, baseR) ->
            val local = ((phase + idx * 0.2f) % 1f)
            val pulse = 0.55f + 0.45f * kotlin.math.sin(local * Math.PI).toFloat()
            val r = baseR.dp.toPx() * pulse
            val cx = w * px
            val cy = h * py
            val path = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.28f, cy - r * 0.28f)
                lineTo(cx + r, cy)
                lineTo(cx + r * 0.28f, cy + r * 0.28f)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.28f, cy + r * 0.28f)
                lineTo(cx - r, cy)
                lineTo(cx - r * 0.28f, cy - r * 0.28f)
                close()
            }
            drawPath(path, color = color.copy(alpha = 0.25f + 0.65f * pulse))
        }
    }
}

@Composable
fun CardShimmerSweepOverlay(tint: Color = Color(0x26FFFFFF), modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "cardSweep")
    val phase by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "sweepPhase"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color.Transparent, tint, Color.Transparent),
                    start = Offset(phase * 600f - 180f, 0f),
                    end = Offset(phase * 600f + 180f, 220f)
                )
            )
    )
}

@Composable
fun ShimmerPlaceholderBox(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "placeholderShimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "phPhase"
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Color(0xFF141822), Color(0xFF202636), Color(0xFF141822)),
                start = Offset(phase * 500f - 250f, 0f),
                end = Offset(phase * 500f + 250f, 0f)
            )
        )
    )
}
