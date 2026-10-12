package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Congela LocalDate.now(), LocalTime.now() e LocalDateTime.now() em [HomeFixtures.DATA]/[HomeFixtures.HORA].
 *
 * A Home lê o relógio direto; sem isso as capturas mudam a cada execução. Exige
 * `--add-opens=java.base/java.time=ALL-UNNAMED` nos jvmArgs dos testes (já em app/build.gradle.kts).
 */
class RelogioCongeladoRule : TestWatcher() {
    override fun starting(description: Description) {
        // Valores lidos antes do mock: mockkStatic intercepta toda a classe (inclusive LocalDate.of).
        val data = HomeFixtures.DATA
        val hora = HomeFixtures.HORA
        val dataHora = data.atTime(hora)
        mockkStatic(LocalTime::class, LocalDate::class, LocalDateTime::class)
        every { LocalTime.now() } returns hora
        every { LocalDate.now() } returns data
        every { LocalDateTime.now() } returns dataHora
    }

    override fun finished(description: Description) {
        unmockkStatic(LocalTime::class, LocalDate::class, LocalDateTime::class)
    }
}
