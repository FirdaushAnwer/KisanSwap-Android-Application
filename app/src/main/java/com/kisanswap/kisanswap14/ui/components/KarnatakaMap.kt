package com.kisanswap.kisanswap14.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

@Composable
fun KarnatakaMap(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(48f, 2f); lineTo(55f, 1f); lineTo(65f, 5f); lineTo(72f, 15f)
            lineTo(85f, 22f); lineTo(92f, 35f); lineTo(96f, 48f); lineTo(90f, 60f)
            lineTo(85f, 72f); lineTo(78f, 82f); lineTo(68f, 90f); lineTo(55f, 96f)
            lineTo(45f, 98f); lineTo(32f, 95f); lineTo(20f, 90f); lineTo(10f, 82f)
            lineTo(5f, 70f); lineTo(3f, 55f); lineTo(6f, 42f); lineTo(12f, 32f)
            lineTo(10f, 20f); lineTo(18f, 10f); lineTo(30f, 5f); close()
        }
        
        val scaleX = size.width / 100f
        val scaleY = size.height / 100f
        
        scale(scaleX, scaleY) {
            // Draw Glow/Shadow
            drawPath(
                path = path,
                color = color.copy(alpha = 0.1f),
                style = Fill
            )
            // Draw Main Shape
            drawPath(
                path = path,
                color = color.copy(alpha = 0.4f),
                style = Fill
            )
            // Draw Outline
            drawPath(
                path = path,
                color = color.copy(alpha = 0.6f),
                style = Stroke(width = 1f)
            )
        }
    }
}
