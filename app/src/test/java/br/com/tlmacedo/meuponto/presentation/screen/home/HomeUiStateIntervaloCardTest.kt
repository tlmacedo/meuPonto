// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeUiStateIntervaloCardTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes unitários para HomeUiState.dataHoraInicioIntervaloParaCard.
 *
 * Verifica que o contador de intervalo exibido no IntervaloCard:
 * - Aparece quando: hoje + count par ≥ 2 + saldo < 0 + break < 4h + carga > 0
 * - NÃO aparece quando: saldo ≥ 0, break ≥ 4h, count ímpar, count < 2, não é hoje, carga = 0
 *
 * Cobre também o bug de fallback de ResumoDia:
 * - Com resumoDiaCompleto = null, saldo é calculado via horasTrabalhadasDiaVisualMinutos
 *   (usa pontosHoje), não via ResumoDia.saldoDiaMinutos (retornaria 0 com count=2).
 *
 * CHM-20260525-6F9826F2 — fix: mover contador de intervalo para IntervaloCard.
 */
class HomeUiStateIntervaloCardTest {

    // ─── Data de hoje ────────────────────────────────────────────────────────
    private val HOJE = LocalDate.now()

    // ─── Helpers para construir pontos ───────────────────────────────────────

    /**
     * Cria um Ponto com hora real e considerada iguais (sem tolerância).
     */
    private fun ponto(
        hora: LocalTime,
        data: LocalDate = HOJE
    ): Ponto = Ponto(
        empregoId = 1L,
        dataHora = LocalDateTime.of(data, hora),
        horaConsiderada = hora
    )

    /**
     * Cria um ResumoDia com carga horária configurada e sem ausência.
     */
    private fun resumoDia(cargaMinutos: Int = 480): ResumoDia =
        ResumoDia(
            data = HOJE,
            jornadaPrevistaMinutos = cargaMinutos
        )

    /**
     * Constrói um ResumoDiaCompleto minimal a partir de uma lista de pontos
     * e da carga horária, calculando saldoDiaMinutosCalculado.
     */
    private fun resumoCompleto(
        pontos: List<Ponto>,
        cargaMinutos: Int = 480
    ): ResumoDiaCompleto {
        // Calcula horas trabalhadas somando pares completos
        val sorted = pontos.sortedBy { it.dataHora }
        var trabalhado = 0
        var i = 0
        while (i + 1 < sorted.size) {
            val diff = java.time.Duration.between(sorted[i].dataHora, sorted[i + 1].dataHora)
                .toMinutes().toInt().coerceAtLeast(0)
            trabalhado += diff
            i += 2
        }
        val saldo = trabalhado - cargaMinutos
        return ResumoDiaCompleto(
            data = HOJE,
            resumoDia = resumoDia(cargaMinutos),
            pontos = pontos,
            jornadaConsideradaMinutosCalculada = cargaMinutos,
            saldoDiaMinutosCalculado = saldo
        )
    }

    /**
     * Cria um HomeUiState mínimo para testar dataHoraInicioIntervaloParaCard.
     */
    private fun state(
        pontos: List<Ponto>,
        cargaMinutos: Int = 480,
        resumoDiaCompleto: ResumoDiaCompleto? = resumoCompleto(pontos, cargaMinutos),
        dataSelecionada: LocalDate = HOJE,
        horaAtual: LocalTime = LocalTime.now()
    ): HomeUiState = HomeUiState(
        dataSelecionada = dataSelecionada,
        horaAtual = horaAtual,
        pontosHoje = pontos,
        resumoDia = resumoDia(cargaMinutos),
        resumoDiaCompleto = resumoDiaCompleto
    )

    // ─── Cenário 1: Exibe o contador ─────────────────────────────────────────

    @Test
    fun `contador exibido quando saldo negativo e intervalo menor que 4h`() {
        // Trabalhado: 3h52min (232 min) — carga: 8h (480) → saldo = -248 min
        val pontos = listOf(
            ponto(LocalTime.of(8, 36)),
            ponto(LocalTime.of(12, 28))
        )
        // horaAtual fixa: o card só vale dentro da janela após a saída — com
        // LocalTime.now() o teste passava de manhã e falhava à tarde.
        val resultado = state(
            pontos,
            cargaMinutos = 480,
            horaAtual = LocalTime.of(13, 0)
        ).dataHoraInicioIntervaloParaCard

        assertNotNull("Deve retornar a hora da saída quando saldo é negativo", resultado)
        // O valor retornado deve ser a hora da última saída
        assert(resultado!!.toLocalTime() == LocalTime.of(12, 28)) {
            "Deve retornar a hora real da última saída (12:28)"
        }
    }

    @Test
    fun `contador exibido com resumoDiaCompleto null usando pontosHoje como fallback`() {
        // Bug principal: sem resumoDiaCompleto, ResumoDia retornaria saldo errado.
        // Trabalhado: 3h52min (232 min) — carga: 8h (480) → saldo real = -248 min
        val pontos = listOf(
            ponto(LocalTime.of(8, 36)),
            ponto(LocalTime.of(12, 28))
        )
        val resultado = state(
            pontos = pontos,
            cargaMinutos = 480,
            resumoDiaCompleto = null,  // força o fallback para pontosHoje
            horaAtual = LocalTime.of(13, 0)
        ).dataHoraInicioIntervaloParaCard

        assertNotNull(
            "Deve funcionar corretamente mesmo sem resumoDiaCompleto (fallback em pontosHoje)",
            resultado
        )
    }

    // ─── Cenário 2: Não exibe — saldo >= 0 ───────────────────────────────────

    @Test
    fun `contador nao exibido quando saldo exatamente zero`() {
        // Trabalhado: 8h (480 min) exatamente — saldo = 0
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(16, 0))
        )
        val resultado = state(pontos, cargaMinutos = 480).dataHoraInicioIntervaloParaCard

        assertNull("Saldo = 0: não deve exibir contador", resultado)
    }

    @Test
    fun `contador nao exibido quando saldo positivo`() {
        // Trabalhado: 8h30min (510 min) — carga: 8h (480) → saldo = +30 min
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(16, 30))
        )
        val resultado = state(pontos, cargaMinutos = 480).dataHoraInicioIntervaloParaCard

        assertNull("Saldo positivo: não deve exibir contador", resultado)
    }

    @Test
    fun `contador nao exibido com saldo positivo e resumoDiaCompleto null`() {
        // Bug principal (inverso): saldo real +30min, sem resumoDiaCompleto.
        // Com fallback correto (pontosHoje), o saldo deve ser positivo → null.
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(16, 30))  // 8h30min trabalhado
        )
        val resultado = state(
            pontos = pontos,
            cargaMinutos = 480,
            resumoDiaCompleto = null
        ).dataHoraInicioIntervaloParaCard

        assertNull(
            "Com fallback correto, saldo positivo não deve exibir contador mesmo sem resumoDiaCompleto",
            resultado
        )
    }

    // ─── Cenário 3: Não exibe — intervalo >= 4h ───────────────────────────────

    @Test
    fun `contador nao exibido quando intervalo de 4h ou mais`() {
        // Saída há 4h10min atrás — usuário foi embora
        val agora = LocalDateTime.now()
        val saidaHa4h10 = agora.minusHours(4).minusMinutes(10)
        val entrada = Ponto(
            empregoId = 1L,
            dataHora = saidaHa4h10.minusHours(4),
            horaConsiderada = saidaHa4h10.minusHours(4).toLocalTime()
        )
        val saida = Ponto(
            empregoId = 1L,
            dataHora = saidaHa4h10,
            horaConsiderada = saidaHa4h10.toLocalTime()
        )
        val pontos = listOf(entrada, saida)

        val resultado = state(pontos, cargaMinutos = 480).dataHoraInicioIntervaloParaCard

        assertNull("Intervalo ≥ 4h: usuário foi embora, não deve exibir contador", resultado)
    }

    // ─── Cenário 4: Não exibe — count ímpar (turno aberto) ───────────────────

    @Test
    fun `contador nao exibido com count impar (turno aberto)`() {
        // Apenas 1 ponto: usuário está trabalhando, não em intervalo
        val pontos = listOf(ponto(LocalTime.of(8, 0)))
        val resultado = state(pontos, cargaMinutos = 480).dataHoraInicioIntervaloParaCard

        assertNull("Count ímpar (turno aberto): não deve exibir contador", resultado)
    }

    @Test
    fun `contador nao exibido com 3 pontos (voltou do intervalo, turno aberto)`() {
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0)),
            ponto(LocalTime.of(13, 0))
        )
        val resultado = state(pontos, cargaMinutos = 480).dataHoraInicioIntervaloParaCard

        assertNull("3 pontos (count ímpar): usuário voltou do intervalo, turno aberto", resultado)
    }

    // ─── Cenário 5: Não exibe — sem pontos ───────────────────────────────────

    @Test
    fun `contador nao exibido sem nenhum ponto`() {
        val resultado = state(emptyList(), cargaMinutos = 480).dataHoraInicioIntervaloParaCard
        assertNull("Sem pontos: não deve exibir contador", resultado)
    }

    // ─── Cenário 6: Não exibe — não é hoje ───────────────────────────────────

    @Test
    fun `contador nao exibido para data diferente de hoje`() {
        val ontem = HOJE.minusDays(1)
        val pontos = listOf(
            ponto(LocalTime.of(8, 0), data = ontem),
            ponto(LocalTime.of(12, 0), data = ontem)
        )
        val resultado = state(
            pontos = pontos,
            cargaMinutos = 480,
            resumoDiaCompleto = resumoCompleto(pontos),
            dataSelecionada = ontem   // navegando para ontem
        ).dataHoraInicioIntervaloParaCard

        assertNull("Ontem: não deve exibir contador de intervalo", resultado)
    }

    // ─── Cenário 7: Não exibe — carga horária zero ────────────────────────────

    @Test
    fun `contador nao exibido quando carga horaria e zero (dia de folga)`() {
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0))
        )
        val resultado = state(pontos, cargaMinutos = 0).dataHoraInicioIntervaloParaCard

        assertNull("Carga horária = 0 (folga/descanso): não deve exibir contador", resultado)
    }

    // ─── Cenário 8: 4 pontos (segundo intervalo) ──────────────────────────────

    @Test
    fun `contador exibido no segundo intervalo quando saldo negativo`() {
        // 2 turnos completos (4 pontos), saída no segundo — saldo ainda negativo
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0)),   // sai para almoço
            ponto(LocalTime.of(13, 0)),   // volta
            ponto(LocalTime.of(16, 0))    // saída final do dia (mas vai tomar outro café?)
        )
        // Trabalhado: 4h + 3h = 7h (420 min) — carga: 8h (480) → saldo = -60 min
        val resultado = state(
            pontos,
            cargaMinutos = 480,
            horaAtual = LocalTime.of(16, 30),
        ).dataHoraInicioIntervaloParaCard

        assertNotNull("4 pontos, saldo negativo: deve exibir contador", resultado)
        assert(resultado!!.toLocalTime() == LocalTime.of(16, 0)) {
            "Deve apontar para a última saída (16:00)"
        }
    }

    @Test
    fun `contador nao exibido no segundo intervalo quando saldo positivo`() {
        // 4 pontos, mas 9h trabalhadas — carga 8h → saldo = +60 min
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0)),
            ponto(LocalTime.of(13, 0)),
            ponto(LocalTime.of(18, 0))    // 4 + 5 = 9h
        )
        val resultado = state(pontos, cargaMinutos = 480).dataHoraInicioIntervaloParaCard

        assertNull("4 pontos, saldo positivo: não deve exibir contador", resultado)
    }
}
