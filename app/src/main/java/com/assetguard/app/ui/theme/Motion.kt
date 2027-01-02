package com.assetguard.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay

/**
 * Zero-dependency Motion Kit — M3 Expressive pure-spring tokens.
 *
 * Spatial springs carry a slight bounce (damping 0.9); effects springs are
 * critically damped (damping 1.0) for fades/scales. All motion respects the
 * system reduced-motion gate ([rememberReducedMotion]) and falls back to
 * instant fades when animations are disabled.
 */
val fastSpatial: SpringSpec<Float> = spring(stiffness = 800f, dampingRatio = 0.9f)
val defaultSpatial: SpringSpec<Float> = spring(stiffness = 600f, dampingRatio = 0.9f)
val slowSpatial: SpringSpec<Float> = spring(stiffness = 300f, dampingRatio = 0.9f)
val fastEffects: SpringSpec<Float> = spring(stiffness = 1000f, dampingRatio = 1f)
val defaultEffects: SpringSpec<Float> = spring(stiffness = 800f, dampingRatio = 1f)
val slowEffects: SpringSpec<Float> = spring(stiffness = 500f, dampingRatio = 1f)

/** Dp variants for shape/size morphs (FAB corner radius, indicator size). */
val fastSpatialDp: SpringSpec<Dp> = spring(stiffness = 800f, dampingRatio = 0.9f)
val defaultSpatialDp: SpringSpec<Dp> = spring(stiffness = 600f, dampingRatio = 0.9f)

/** Tactile press scale for cards, FAB and list rows. */
const val PressScale = 0.98f

/** Maximum list-enter stagger items; indices beyond this share the last delay. */
const val MaxStaggerItems = 6

/**
 * Reduced-motion gate. Returns true when the system animator duration scale
 * is 0 (Settings → Accessibility → Remove animations). Callers must skip
 * springs, staggers and shimmers when true.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

/** Duration helper: returns 0 when reduced motion is on. */
@Composable
fun rememberMotionDuration(baseMs: Int): Int {
    val reduced = rememberReducedMotion()
    return if (reduced) 0 else baseMs
}

/**
 * Tactile press scale. Share an interaction source with the clickable it
 * decorates so press state stays in sync:
 * `val source = remember { MutableInteractionSource() }`,
 * `val pressed by source.collectIsPressedAsState()`,
 * `Modifier.clickable(interactionSource = source, ...).pressScale(pressed)`.
 */
@Composable
fun Modifier.pressScale(pressed: Boolean): Modifier {
    val reduced = rememberReducedMotion()
    if (reduced) return this
    val scale by animateFloatAsState(
        targetValue = if (pressed) PressScale else 1f,
        animationSpec = fastSpatial,
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Capped list-enter stagger (max [maxItems] items). Each item fades and rises
 * 24px with [baseDelayMs] between items. No-op when reduced motion is on.
 */
@Composable
fun Modifier.enterStagger(
    index: Int,
    maxItems: Int = MaxStaggerItems,
    baseDelayMs: Int = 30
): Modifier {
    val reduced = rememberReducedMotion()
    if (reduced) return this
    val cappedIndex = index.coerceIn(0, (maxItems - 1).coerceAtLeast(0))
    val progress = remember { Animatable(0f) }
    LaunchedEffect(index) {
        delay((cappedIndex * baseDelayMs).toLong())
        progress.animateTo(1f, animationSpec = defaultSpatial)
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 24f
    }
}

/** Animated integer for coverage `%` count-up. Instant when reduced. */
@Composable
fun rememberAnimatedPercent(target: Int): Int {
    val reduced = rememberReducedMotion()
    if (reduced) return target
    val animated by animateIntAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "coveragePercent"
    )
    return animated
}

/** Animated float for the coverage ring (0f..1f). Instant when reduced. */
@Composable
fun rememberAnimatedProgress(target: Float): Float {
    val reduced = rememberReducedMotion()
    if (reduced) return target
    val animated by animateFloatAsState(
        targetValue = target.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "coverageProgress"
    )
    return animated
}

/**
 * Sleek skeleton shimmer. Static [base] block when reduced motion is on;
 * otherwise a 1.4s linear shimmer sweep.
 */
@Composable
fun Modifier.skeletonShimmer(base: Color, highlight: Color): Modifier {
    val reduced = rememberReducedMotion()
    if (reduced) return this.background(base)
    val offset = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            offset.snapTo(0f)
            offset.animateTo(
                1000f,
                animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing)
            )
        }
    }
    val brush = Brush.horizontalGradient(
        colors = listOf(base, highlight, base),
        startX = offset.value - 400f,
        endX = offset.value + 400f
    )
    return this.background(brush)
}

/**
 * Confirmation-only haptics. The returned lambda fires a single subtle
 * haptic for success/confirmation moments — never on press, hover or scroll.
 */
@Composable
fun rememberConfirmationHaptic(): () -> Unit {
    val hapticFeedback = LocalHapticFeedback.current
    return remember(hapticFeedback) {
        {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

/** Crossfade enter (reduced-motion safe). */
fun crossfadeEnter(reducedMotion: Boolean): EnterTransition =
    if (reducedMotion) {
        fadeIn(animationSpec = tween(0))
    } else {
        fadeIn(animationSpec = tween(200))
    }

/** Crossfade exit (reduced-motion safe). */
fun crossfadeExit(reducedMotion: Boolean): ExitTransition =
    if (reducedMotion) {
        fadeOut(animationSpec = tween(0))
    } else {
        fadeOut(animationSpec = tween(200))
    }

/** Shared-axis-Z enter: vertical slide + fade + subtle scale. */
fun assetGuardEnter(reducedMotion: Boolean): EnterTransition =
    if (reducedMotion) {
        fadeIn(animationSpec = tween(0))
    } else {
        slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(250, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(200)) +
            scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(250, easing = FastOutSlowInEasing)
            )
    }

/** Shared-axis-Z exit: vertical slide + fade + subtle scale. */
fun assetGuardExit(reducedMotion: Boolean): ExitTransition =
    if (reducedMotion) {
        fadeOut(animationSpec = tween(0))
    } else {
        slideOutVertically(
            targetOffsetY = { -it / 4 },
            animationSpec = tween(200, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(200)) +
            scaleOut(
                targetScale = 0.96f,
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            )
    }

/** Shared-axis-Z pop enter (back navigation). */
fun assetGuardPopEnter(reducedMotion: Boolean): EnterTransition =
    if (reducedMotion) {
        fadeIn(animationSpec = tween(0))
    } else {
        slideInVertically(
            initialOffsetY = { -it / 4 },
            animationSpec = tween(250, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(200)) +
            scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(250, easing = FastOutSlowInEasing)
            )
    }

/** Shared-axis-Z pop exit (back navigation). */
fun assetGuardPopExit(reducedMotion: Boolean): ExitTransition =
    if (reducedMotion) {
        fadeOut(animationSpec = tween(0))
    } else {
        slideOutVertically(
            targetOffsetY = { it / 4 },
            animationSpec = tween(200, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(200)) +
            scaleOut(
                targetScale = 0.96f,
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            )
    }
