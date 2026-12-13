package com.wexside.client

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ArmorHud(armor: List<ArmorPiece>) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCC1A1A1A))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        armor.forEach { ArmorRow(it) }
    }
}

@Composable
private fun ArmorRow(a: ArmorPiece) {
    val frac by animateFloatAsState(a.percent / 100f, label = "durability")
    val f = frac.coerceIn(0f, 1f)
    // 0.0 -> красный (0°), 1.0 -> зелёный (120°)
    val color = Color.hsv(f * 120f, 0.85f, 0.9f)

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ArmorIcon(a.slot)
        Box(
            Modifier
                .width(64.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF3A3A3A))
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(color))
        }
        Txt("${a.percent}%", 11, color, FontWeight.Medium, Modifier.width(34.dp))
    }
}

/** Простые векторные иконки-заглушки, нарисованные прямоугольниками. */
@Composable
private fun ArmorIcon(slot: String) {
    val tint = Color(0xFFC9D1D9)
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 16f
        fun r(x: Float, y: Float, w: Float, h: Float) =
            drawRect(tint, Offset(x * u, y * u), Size(w * u, h * u))
        when (slot) {
            "Helmet" -> { r(3f, 3f, 10f, 6f); r(3f, 9f, 3f, 4f); r(10f, 9f, 3f, 4f) }
            "Chestplate" -> { r(3f, 5f, 10f, 9f); r(3f, 3f, 3f, 2f); r(10f, 3f, 3f, 2f); r(0f, 3f, 3f, 6f); r(13f, 3f, 3f, 6f) }
            "Leggings" -> { r(3f, 2f, 10f, 4f); r(3f, 6f, 4f, 8f); r(9f, 6f, 4f, 8f) }
            else -> { r(2f, 7f, 5f, 5f); r(9f, 7f, 5f, 5f); r(1f, 12f, 6f, 2f); r(9f, 12f, 6f, 2f) }
        }
    }
}
