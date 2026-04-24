package com.kisanswap.kisanswap14.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kisanswap.kisanswap14.ui.theme.ShimmerColor

@Composable
fun ShimmerItem(
    modifier: Modifier = Modifier
) {
    val shimmerColors = listOf(
        ShimmerColor.copy(alpha = 0.6f),
        ShimmerColor.copy(alpha = 0.2f),
        ShimmerColor.copy(alpha = 0.6f),
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1000,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset.Zero,
        end = Offset(x = translateAnim.value, y = translateAnim.value)
    )

    Box(
        modifier = modifier
            .background(brush)
    )
}

@Composable
fun MandiShimmer() {
    Column(modifier = Modifier.padding(16.dp)) {
        repeat(5) {
            ShimmerItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .padding(vertical = 4.dp)
                    .background(ShimmerColor, RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
fun WeatherShimmer() {
    ShimmerItem(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .padding(horizontal = 16.dp)
            .background(ShimmerColor, RoundedCornerShape(20.dp))
    )
}

@Composable
fun MarketShimmer() {
    Column(modifier = Modifier.padding(16.dp)) {
        repeat(5) {
            ShimmerItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .padding(vertical = 6.dp)
                    .background(ShimmerColor, RoundedCornerShape(16.dp))
            )
        }
    }
}
