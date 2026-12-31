package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.DadosCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.TurnoCompartilhamento
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Texto enviado à chefia/RH: cada linha segue exatamente o modelo aprovado na spec do chamado. */
class GerarTextoCompartilhamentoDiaUseCaseTest {

    // Resolvedor real sobre os textos pt-BR do app: o texto enviado continua conferido em português (C-88).
    private val gerar = GerarTextoCompartilhamentoDiaUseCase(resolvedorDeTeste())
    private val tudo = OpcoesCompartilhamentoDia(
        horarios = true, trabalhado = true, saldoDia = true, bancoHoras = true, comprovantes = false
    )

    private fun dados(
        turnos: List<TurnoCompartilhamento> = listOf(
            TurnoCompartilhamento(LocalTime.of(8, 18), LocalTime.of(12, 29), false),
            TurnoCompartilhamento(LocalTime.of(13, 40), LocalTime.of(18, 5), false)
        ),
        nome: String? = "Thiago",
        empresa: String? = "SIDIA",
        ausencia: TextoDominio? = null,
        trabalhado: Int = 492,
        saldo: Int = 0,
        banco: Int = 377,
        abonado: Int = 0
    ) = DadosCompartilhamentoDia(
        nomeUsuario = nome,
        nomeEmpresa = empresa,
        data = LocalDate.of(2026, 11, 10),
        turnos = turnos,
        descricaoAusencia = ausencia,
        trabalhadoMinutos = trabalhado,
        saldoDiaMinutos = saldo,
        bancoHorasMinutos = banco,
        abonadoMinutos = abonado
    )

    @Test
    fun `dia completo com tudo marcado`() {
        val esperado = listOf(
            "Thiago — Ponto de 10/11/2026 (terça) — SIDIA",
            "Horários: 08:18 - 12:29 | 13:40 - 18:05",
            "Trabalhado: 08h 12min",
            "Saldo do dia: 00h 00min",
            "Banco de horas: +06h 17min"
        ).joinToString("\n")
        assertEquals(esperado, gerar(dados(), tudo))
    }

    @Test
    fun `turno em andamento`() {
        val d = dados(
            turnos = listOf(
                TurnoCompartilhamento(LocalTime.of(8, 18), LocalTime.of(12, 29), false),
                TurnoCompartilhamento(LocalTime.of(13, 40), null, false)
            )
        )
        val linha = gerar(d, tudo).lines()[1]
        assertEquals("Horários: 08:18 - 12:29 | 13:40 - em andamento", linha)
    }

    @Test
    fun `turno que cruza meia-noite`() {
        val d = dados(turnos = listOf(TurnoCompartilhamento(LocalTime.of(22, 0), LocalTime.of(6, 0), true)))
        assertEquals("Horários: 22:00 - 06:00 (+1)", gerar(d, tudo).lines()[1])
    }

    @Test
    fun `ausencia mostra o tipo do dia e os itens marcados sem linha de horarios`() {
        val texto = gerar(dados(turnos = emptyList(), ausencia = TipoAusencia.Ferias.texto()), tudo)
        val linhas = texto.lines()
        assertEquals("Dia: Férias", linhas[1])
        assertFalse(linhas.any { it.startsWith("Horários:") })
        assertEquals("Banco de horas: +06h 17min", linhas.last())
    }

    @Test
    fun `sem nome e sem empresa o cabecalho nao tem travessoes soltos`() {
        val texto = gerar(dados(nome = null, empresa = null), tudo)
        assertEquals("Ponto de 10/11/2026 (terça)", texto.lines()[0])
    }

    @Test
    fun `so horarios nao traz trabalhado saldo nem banco`() {
        val texto = gerar(dados(), OpcoesCompartilhamentoDia(horarios = true, trabalhado = false))
        assertEquals(2, texto.lines().size)
        assertFalse(texto.contains("Trabalhado"))
        assertFalse(texto.contains("Saldo"))
        assertFalse(texto.contains("Banco"))
    }

    @Test
    fun `dia sem registro e sem ausencia nunca gera texto vazio`() {
        val texto = gerar(dados(turnos = emptyList(), trabalhado = 0, banco = 0), tudo)
        assertEquals("Sem registros", texto.lines()[1])
    }

    @Test
    fun `saldo negativo leva sinal`() {
        val linha = gerar(dados(saldo = -220), tudo).lines().first { it.startsWith("Saldo do dia") }
        assertEquals("Saldo do dia: -03h 40min", linha)
    }

    // ── Intervalo real x considerado e tempo abonado (pedido do dono, CHM-20261110-DED31C20) ──────────

    private fun turnosComAlmoco(real: Int?, considerado: Int?) = listOf(
        TurnoCompartilhamento(LocalTime.of(8, 18), LocalTime.of(12, 29), false),
        TurnoCompartilhamento(
            LocalTime.of(13, 40), LocalTime.of(18, 5), false,
            pausaAntesRealMinutos = real, pausaAntesConsideradaMinutos = considerado
        )
    )

    @Test
    fun `intervalo com tolerancia mostra o real e o considerado logo apos os horarios`() {
        val linhas = gerar(dados(turnos = turnosComAlmoco(71, 60)), tudo).lines()
        assertEquals("Horários: 08:18 - 12:29 | 13:40 - 18:05", linhas[1])
        assertEquals("Intervalo: 01h 11min (considerado 01h 00min)", linhas[2])
    }

    @Test
    fun `intervalo sem tolerancia mostra so o real`() {
        val linhas = gerar(dados(turnos = turnosComAlmoco(60, 60)), tudo).lines()
        assertEquals("Intervalo: 01h 00min", linhas[2])
    }

    @Test
    fun `sem intervalo nao ha linha de intervalo`() {
        assertFalse(gerar(dados(), tudo).contains("Intervalo"))
    }

    @Test
    fun `tempo abonado aparece antes do trabalhado quando houve`() {
        val linhas = gerar(dados(abonado = 60), tudo).lines()
        val i = linhas.indexOf("Abonado: 01h 00min")
        assertEquals("Trabalhado: 08h 12min", linhas[i + 1])
    }

    @Test
    fun `sem abono nao ha linha de abonado`() {
        assertFalse(gerar(dados(abonado = 0), tudo).contains("Abonado"))
    }
}

