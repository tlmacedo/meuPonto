package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.FeriasCountdown
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeUiState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Estados fixos da Home para as capturas; nada aqui depende do relógio real. */
object HomeFixtures {
    // Relógio e data fixos: as capturas não podem depender de LocalDate.now()/LocalTime.now().
    val DATA: LocalDate = LocalDate.of(2026, 10, 12)
    val HORA: LocalTime = LocalTime.of(11, 26, 11)

    private val CRIADO_EM: LocalDateTime = DATA.atStartOfDay()

    private fun empregoPadrao() = Emprego(
        id = 1L,
        nome = "SIDIA",
        criadoEm = CRIADO_EM,
        atualizadoEm = CRIADO_EM,
    )

    private fun base(
        pontos: List<Ponto> = emptyList(),
        data: LocalDate = DATA,
    ) = HomeUiState(
        dataSelecionada = data,
        horaAtual = HORA,
        pontosHoje = pontos,
        resumoDia = ResumoDia(data = data),
        empregoAtivo = empregoPadrao(),
        isLoading = false,
        manterResumoBotaoRegistroFixos = true,
    )

    private fun ponto(id: Long, hora: LocalTime) = Ponto(
        id = id,
        empregoId = 1L,
        dataHora = DATA.atTime(hora),
        horaConsiderada = hora,
        criadoEm = CRIADO_EM,
        atualizadoEm = CRIADO_EM,
        updatedAt = 0L,
    )

    private fun ausencia(id: Long, tipo: TipoAusencia, descricao: String?) = Ausencia(
        id = id,
        empregoId = 1L,
        tipo = tipo,
        dataInicio = DATA,
        dataFim = DATA,
        descricao = descricao,
        criadoEm = CRIADO_EM,
        atualizadoEm = CRIADO_EM,
    )

    fun diaVazio() = base()

    fun diaNormal() = base(
        listOf(
            ponto(1, LocalTime.of(8, 2)),
            ponto(2, LocalTime.of(12, 5)),
            ponto(3, LocalTime.of(13, 4)),
        ),
    )

    /** Uma única entrada: turno aberto aguardando saída. */
    fun entradaAberta() = base(listOf(ponto(1, LocalTime.of(8, 2))))

    /** Quatro registros: dois turnos fechados com pausa entre eles. */
    fun diaCompleto() = base(
        listOf(
            ponto(1, LocalTime.of(8, 2)),
            ponto(2, LocalTime.of(12, 5)),
            ponto(3, LocalTime.of(13, 4)),
            ponto(4, LocalTime.of(17, 31)),
        ),
    )

    /** Mesmo estado, com o estilo de visualização dos turnos em Blocos (vem de HomeUiState). */
    fun HomeUiState.emBlocos() = copy(estiloVisualizacaoTurno = "blocos")

    /** Mesmo estado, com o ResumoCard no modo pedido (vem de HomeUiState). */
    fun HomeUiState.comResumo(estilo: EstiloResumoDia) = copy(estiloResumoDia = estilo)

    fun feriado() = base().copy(
        feriadosDoDia = listOf(
            Feriado(
                id = 1L,
                nome = "Nossa Senhora Aparecida",
                tipo = TipoFeriado.NACIONAL,
                recorrencia = RecorrenciaFeriado.UNICO,
                dataEspecifica = DATA,
                anoReferencia = DATA.year,
                criadoEm = CRIADO_EM,
                atualizadoEm = CRIADO_EM,
            ),
        ),
    )

    fun ferias(): HomeUiState {
        val inicio = DATA.plusDays(20)
        val aus = ausencia(10L, TipoAusencia.Ferias, "Férias de fim de ano").copy(
            dataInicio = inicio,
            dataFim = inicio.plusDays(14),
        )
        // Sem pontos: um turno aberto mostra contador ao vivo que lê o relógio real e oscila entre execuções.
        return base().copy(
            feriasCountdown = FeriasCountdown(
                ausencia = aus,
                diasRestantes = 20L,
                titulo = TextoAusencia.FERIAS_EM_DIAS.texto(20L),
                // Como a produção monta: "início até fim" (a captura antiga trazia "a", que o app nunca mostrou).
                periodo = TextoAusencia.FERIAS_PERIODO.texto("01/11/2026", "15/11/2026"),
                periodoAquisitivoGravado = "15 dias",
            ),
        )
    }

    fun ausencia(): HomeUiState {
        val aus = ausencia(20L, TipoAusencia.Falta.Justificada, "Consulta médica")
        return base().copy(
            resumoDia = ResumoDia(data = DATA, tipoAusencia = aus.tipo),
            ausenciaDoDia = aus,
            ausenciasDoDia = listOf(aus),
        )
    }

    fun inconsistencia(): HomeUiState {
        val pontos = listOf(ponto(1, LocalTime.of(8, 2)), ponto(2, LocalTime.of(12, 5)), ponto(3, LocalTime.of(13, 4)))
        val pendencia = PendenciaDia(
            data = DATA,
            inconsistencias = listOf(
                InconsistenciaDetectada(
                    inconsistencia = Inconsistencia.REGISTROS_IMPARES,
                    detectadoEm = CRIADO_EM,
                ),
            ),
            quantidadePontos = pontos.size,
            isHoje = true,
        )
        return base(pontos).copy(
            inconsistenciaHoje = pendencia,
            // Popup já dispensado: a captura mostra a Home, não o diálogo sobre ela.
            inconsistenciaPopupDismissed = true,
            pendenciaDiaSelecionado = pendencia,
            pendenciasGerais = listOf(pendencia),
        )
    }

    fun diaFuturo() = base(data = DATA.plusDays(3))

    fun semPoderRegistrar() = base().copy(
        empregoAtivo = empregoPadrao().copy(ativo = false),
    )
}
