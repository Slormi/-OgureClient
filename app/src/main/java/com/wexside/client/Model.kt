package com.wexside.client

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Модуль чита (только данные для UI, никакой реальной логики). */
data class ClientModule(
    val name: String,
    val enabled: Boolean = false,
    val sliderLabel: String? = null,
    val value: Float = 0f,
    val min: Float = 0f,
    val max: Float = 1f,
    val unit: String = ""
) {
    val hasSlider get() = sliderLabel != null
}

data class ArmorPiece(val slot: String, val percent: Int)

data class ClientState(
    val tab: String = "Combat",
    val combat: List<ClientModule> = listOf(
        ClientModule("KillAura", true, "Distance", 4.2f, 2f, 6f, " m"),
        ClientModule("AutoClicker", true, "CPS", 8f, 1f, 20f),
        ClientModule("Reach", false, "Distance", 3.5f, 3f, 6f, " m"),
        ClientModule("HitBox", false, "Expand", 0.2f, 0f, 1f),
        ClientModule("Velocity", false, "Strength", 100f, 0f, 100f, "%"),
        ClientModule("Criticals"),
        ClientModule("AutoGapple")
    ),
    val secondary: List<ClientModule> = listOf(
        ClientModule("Anti-Bot", true),
        ClientModule("Hit Sound"),
        ClientModule("No Friend Damage", true),
        ClientModule("TargetStrafe")
    ),
    val armor: List<ArmorPiece> = listOf(
        ArmorPiece("Helmet", 92),
        ArmorPiece("Chestplate", 71),
        ArmorPiece("Leggings", 48),
        ArmorPiece("Boots", 23)
    ),
    val simulateArmor: Boolean = true,
    val liveCps: Int = 0,
    val overlayRunning: Boolean = false
)

/** Единый источник состояния: его читают и Activity, и OverlayService. */
object ClientRepository {
    val state = MutableStateFlow(ClientState())
    fun update(f: (ClientState) -> ClientState) = state.update(f)
}

private fun ClientState.editModule(name: String, f: (ClientModule) -> ClientModule) = copy(
    combat = combat.map { if (it.name == name) f(it) else it },
    secondary = secondary.map { if (it.name == name) f(it) else it }
)

class ClientViewModel : ViewModel() {
    val state: StateFlow<ClientState> = ClientRepository.state

    fun selectTab(tab: String) = ClientRepository.update { it.copy(tab = tab) }

    fun toggle(name: String) =
        ClientRepository.update { s -> s.editModule(name) { it.copy(enabled = !it.enabled) } }

    fun setValue(name: String, v: Float) =
        ClientRepository.update { s -> s.editModule(name) { it.copy(value = v) } }

    fun setArmor(index: Int, percent: Int) = ClientRepository.update { s ->
        s.copy(armor = s.armor.mapIndexed { i, a ->
            if (i == index) a.copy(percent = percent.coerceIn(0, 100)) else a
        })
    }

    fun setSimulate(on: Boolean) = ClientRepository.update { it.copy(simulateArmor = on) }
}
