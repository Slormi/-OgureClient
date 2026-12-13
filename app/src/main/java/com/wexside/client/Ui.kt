package com.wexside.client

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- Палитра ----------
val Bg = Color(0xFF1A1A1A)
val PanelBg = Color(0xFF202020)
val CardBg = Color(0xFF282828)
val Purple = Color(0xFF8A2BE2)
val Muted = Color(0xFF8E8E93)
val TrackOff = Color(0xFF3A3A3A)
private val Rounded = RoundedCornerShape(12.dp)

@Composable
fun Txt(
    text: String,
    size: Int = 13,
    color: Color = Color.White,
    weight: FontWeight = FontWeight.Light,
    modifier: Modifier = Modifier,
    spacing: Float = 0f
) = Text(
    text, modifier, color = color, fontSize = size.sp, fontWeight = weight,
    fontFamily = FontFamily.SansSerif, letterSpacing = spacing.sp
)

class Controls(
    val hasPermission: Boolean,
    val onGrant: () -> Unit,
    val onStart: () -> Unit,
    val onStop: () -> Unit
)

private val tabs = listOf(
    "Combat" to Icons.Default.Star,
    "Visuals" to Icons.Default.Face,
    "Movement" to Icons.Default.PlayArrow,
    "Player" to Icons.Default.Person,
    "Misc" to Icons.Default.Build,
    "Settings" to Icons.Default.Settings
)

/**
 * Главное окно клиента. Используется и в Activity, и в плавающем окне сервиса.
 * onClose != null -> режим оверлея (сверху полоска для перетаскивания).
 */
@Composable
fun MenuScreen(
    vm: ClientViewModel,
    modifier: Modifier = Modifier,
    controls: Controls? = null,
    onClose: (() -> Unit)? = null
) {
    val s by vm.state.collectAsState()

    Column(modifier.clip(Rounded).background(Bg)) {
        if (onClose != null) DragStrip(onClose)

        Row(Modifier.fillMaxWidth().weight(1f)) {
            Sidebar(s.tab, vm::selectTab, Modifier.width(120.dp).fillMaxHeight())

            // Центральная панель
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabHeader(s.tab)
                when (s.tab) {
                    "Combat" -> s.combat.forEach { m ->
                        ModuleCard(
                            m,
                            extra = if (m.name == "AutoClicker" && m.enabled) "live ${s.liveCps}" else null,
                            onToggle = { vm.toggle(m.name) },
                            onValue = { vm.setValue(m.name, it) }
                        )
                    }
                    "Settings" -> {
                        if (controls != null) OverlayCard(s.overlayRunning, controls)
                        ArmorCard(s, vm)
                    }
                    else -> Txt("No modules here yet. This tab is a UI stub.", 12, Muted)
                }
            }

            // Правая панель
            Column(
                Modifier.width(150.dp).fillMaxHeight().background(PanelBg)
                    .verticalScroll(rememberScrollState()).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Txt("General", 16, Purple, FontWeight.Medium)
                s.secondary.forEach { m -> ModuleCard(m, onToggle = { vm.toggle(m.name) }) }
            }
        }
    }
}

@Composable
private fun DragStrip(onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(28.dp).background(Color(0xFF141414)).padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Txt("Drag here to move the menu", 10, Muted, modifier = Modifier.weight(1f))
        Txt("×", 16, Color.White, modifier = Modifier.clickable(onClick = onClose).padding(horizontal = 10.dp))
    }
}

@Composable
private fun Sidebar(active: String, onSelect: (String) -> Unit, modifier: Modifier) {
    Column(modifier.background(PanelBg).verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
        Txt("WEXSIDE", 15, Purple, FontWeight.Bold, Modifier.padding(horizontal = 14.dp), 2f)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(Purple), contentAlignment = Alignment.Center) {
                Txt("T", 13, weight = FontWeight.Medium)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Txt("Tester", 12, weight = FontWeight.Medium)
                Txt("online", 9, Muted)
            }
        }
        Spacer(Modifier.height(14.dp))
        tabs.forEach { (name, icon) ->
            val on = name == active
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(name) }.padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.width(3.dp).height(18.dp).background(
                        if (on) Purple else Color.Transparent,
                        RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)
                    )
                )
                Spacer(Modifier.width(11.dp))
                Icon(icon, null, tint = if (on) Purple else Muted, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(8.dp))
                Txt(name, 12, if (on) Color.White else Muted)
            }
        }
    }
}

@Composable
private fun TabHeader(name: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(tabs.first { it.first == name }.second, null, tint = Purple, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Txt(name, 16, Purple, FontWeight.Medium)
    }
}

@Composable
private fun ModuleCard(
    m: ClientModule,
    extra: String? = null,
    onToggle: () -> Unit,
    onValue: (Float) -> Unit = {}
) {
    Column(Modifier.fillMaxWidth().clip(Rounded).background(CardBg).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Txt(m.name, 13, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Switch(
                checked = m.enabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.scale(0.8f),
                colors = switchColors()
            )
        }
        if (m.hasSlider) {
            val v = if (m.max <= 10f) "%.1f".format(m.value) else "%.0f".format(m.value)
            Row(Modifier.fillMaxWidth()) {
                Txt(m.sliderLabel ?: "", 10, Muted, modifier = Modifier.weight(1f))
                Txt(v + m.unit + (extra?.let { "  ($it)" } ?: ""), 10, Purple)
            }
            Slider(
                value = m.value,
                onValueChange = onValue,
                valueRange = m.min..m.max,
                colors = sliderColors()
            )
        }
    }
}

@Composable
private fun OverlayCard(running: Boolean, c: Controls) {
    Column(
        Modifier.fillMaxWidth().clip(Rounded).background(CardBg).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Txt("Overlay: armor HUD and floating menu", 13, weight = FontWeight.Medium)
        Txt(
            when {
                !c.hasPermission -> "Permission \"Display over other apps\" is not granted."
                running -> "Overlay is running. Use the W bubble to open the menu."
                else -> "Overlay is stopped."
            }, 11, Muted
        )
        when {
            !c.hasPermission -> PurpleButton("Grant permission", c.onGrant)
            running -> PurpleButton("Stop overlay", c.onStop)
            else -> PurpleButton("Start overlay", c.onStart)
        }
    }
}

@Composable
private fun ArmorCard(s: ClientState, vm: ClientViewModel) {
    Column(Modifier.fillMaxWidth().clip(Rounded).background(CardBg).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Txt("Armor HUD: random simulation", 13, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Switch(
                checked = s.simulateArmor,
                onCheckedChange = vm::setSimulate,
                modifier = Modifier.scale(0.8f),
                colors = switchColors()
            )
        }
        s.armor.forEachIndexed { i, a ->
            Row(Modifier.fillMaxWidth()) {
                Txt(a.slot, 10, Muted, modifier = Modifier.weight(1f))
                Txt("${a.percent}%", 10, Purple)
            }
            Slider(
                value = a.percent.toFloat(),
                onValueChange = { vm.setArmor(i, it.toInt()) },
                valueRange = 0f..100f,
                enabled = !s.simulateArmor,
                colors = sliderColors()
            )
        }
        if (s.simulateArmor) Txt("Turn the simulation off to set values manually.", 10, Muted)
    }
}

@Composable
private fun PurpleButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Purple).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Txt(text, 12, Color.White, FontWeight.Medium) }
}

@Composable
private fun switchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = Purple,
    checkedBorderColor = Purple,
    uncheckedThumbColor = Muted,
    uncheckedTrackColor = TrackOff,
    uncheckedBorderColor = TrackOff
)

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = Purple,
    activeTrackColor = Purple,
    inactiveTrackColor = TrackOff,
    disabledThumbColor = Muted,
    disabledActiveTrackColor = Muted,
    disabledInactiveTrackColor = TrackOff
)
