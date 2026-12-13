package com.wexside.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Эмулирует данные игры: раз в секунду меняет прочность брони и "живой" CPS. */
object FakeDataProvider {
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job = CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            while (isActive) {
                delay(1000)
                ClientRepository.update { s ->
                    val clicker = s.combat.firstOrNull { it.name == "AutoClicker" }
                    val live = if (clicker != null && clicker.enabled)
                        (clicker.value.toInt() + Random.nextInt(-2, 3)).coerceAtLeast(0) else 0
                    val armor = if (!s.simulateArmor) s.armor else s.armor.map { a ->
                        val p = a.percent + Random.nextInt(-6, 3)
                        a.copy(percent = if (p <= 0) 100 else p.coerceAtMost(100)) // 0% -> "починили"
                    }
                    s.copy(liveCps = live, armor = armor)
                }
            }
        }
    }
}
