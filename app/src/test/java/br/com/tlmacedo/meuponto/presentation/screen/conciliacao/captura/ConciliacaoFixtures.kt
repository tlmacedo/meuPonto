package br.com.tlmacedo.meuponto.presentation.screen.conciliacao.captura

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaParaConciliar
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DivergenciaDia
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.PreviaConciliacao
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoUiState
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.DecisaoForm
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.EventoExtratoForm
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/** Dados de teste da conciliação: o roteiro do dia 15/10 (app 01h48, oficial 03h36, diferença 01h48). */
internal object ConciliacaoFixtures {
    val mes: YearMonth = YearMonth.of(2026, 10)
    val dia15: LocalDate = LocalDate.of(2026, 10, 15)

    val dias = listOf(
        DiaParaConciliar(
            data = LocalDate.of(2026, 10, 16), retidoPendenteMin = 10, appMin = 0, oficialMin = null,
            diferencaMin = null, temMovimentos = false, temExtrato = false
        ),
        DiaParaConciliar(
            data = dia15, retidoPendenteMin = 213, appMin = 108, oficialMin = 216,
            diferencaMin = 108, temMovimentos = false, temExtrato = true
        ),
        DiaParaConciliar(
            data = LocalDate.of(2026, 10, 14), retidoPendenteMin = 0, appMin = 60, oficialMin = 50,
            diferencaMin = -10, temMovimentos = true, temExtrato = true
        )
    )

    val lista = ConciliacaoUiState(
        empregoNome = "Empresa Exemplo", mes = mes, podeAvancarMes = true,
        carregandoLista = false, dias = dias
    )

    val listaVazia = lista.copy(dias = emptyList())
    val listaComErro = lista.copy(erroLista = "Não foi possível carregar os dias do mês.")

    private val extrato = ExtratoOficialEvento(
        id = 1, empregoId = 1, data = dia15, codigoEvento = "0123", descricao = "Hora extra 50%",
        minutosCredito = 216, minutosDebito = 0, saldoOficialMin = 458, statusOficial = "OK",
        criadoEm = LocalDateTime.of(2026, 10, 16, 9, 0)
    )

    /** Dia 15/10 aberto, com extrato já registrado e divergência de 01h48. */
    val diaAberto = lista.copy(
        diaSelecionado = dia15,
        divergencia = DivergenciaDia(data = dia15, appMin = 108, oficialMin = 216, retidoPendenteMin = 213),
        extratoRegistrado = listOf(extrato)
    )

    private val decisao = DecisaoForm(
        id = 1, categoria = CategoriaHora.DIURNA, tipo = TipoMovimentoConciliacao.RESTITUIDO,
        minutos = "01:48", justificativa = "Diferença entre o extrato oficial e o app em 15/10"
    )

    private val movimentoPrevia = ConciliacaoMovimento(
        empregoId = 1, dataReferencia = dia15, categoria = CategoriaHora.DIURNA,
        tipo = TipoMovimentoConciliacao.RESTITUIDO, minutos = 108, chaveIdempotencia = "1|2026-10-15|DIURNA|RESTITUIDO|108",
        extratoEventoId = null, competencia = null, justificativa = decisao.justificativa, ajusteSaldoId = null,
        criadoEm = LocalDateTime.of(2026, 10, 16, 9, 5), revertidoEm = null
    )

    /** Dia aberto com decisão digitada e prévia vigente (banco 05h50 → 07h38). */
    val diaComPrevia = diaAberto.copy(
        eventosForm = listOf(
            EventoExtratoForm(id = 1, codigo = "0123", descricao = "Hora extra 50%", credito = "03:36", saldoOficial = "07:38")
        ),
        decisoesForm = listOf(decisao),
        previa = PreviaConciliacao(
            movimentos = listOf(movimentoPrevia), bancoAntesMin = 350, bancoDepoisMin = 458, jaAplicado = false
        )
    )

    /** Dia aberto com um movimento já aplicado (para a ação Reverter). */
    val diaComAplicado = diaAberto.copy(
        movimentos = listOf(movimentoPrevia.copy(id = 7, ajusteSaldoId = 3))
    )
}
