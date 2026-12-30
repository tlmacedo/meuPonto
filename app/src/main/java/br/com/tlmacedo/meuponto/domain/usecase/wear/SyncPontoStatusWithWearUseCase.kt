package br.com.tlmacedo.meuponto.domain.usecase.wear

import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.wear.WearSyncService
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalculoResumoVisualDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * CHM-20260823 (pedido de expansão da tela do relógio):
 * Calcula Trabalhado/Saldo do dia/Banco exatamente como
 * `WidgetUpdateWorker` (mesma origem que a Home usa), para os valores no
 * relógio baterem com os do app e do widget — em vez do cálculo de banco
 * mais simples que existia aqui antes.
 */
class SyncPontoStatusWithWearUseCase @Inject constructor(
    private val wearSyncService: WearSyncService,
    private val preferenciasRepository: PreferenciasRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val textos: Textos
) {
    suspend operator fun invoke(precisaAbrirApp: Boolean = false, motivoBloqueio: String? = null) {
        val empregoId = preferenciasRepository.obterEmpregoAtivoId() ?: return
        val hoje = LocalDate.now()

        val resumoDiaCompleto = obterResumoDiaCompletoUseCase(empregoId, hoje)
        val pontosOrdenados = resumoDiaCompleto.pontos.sortedBy { it.dataHora }
        val ultimoPonto = pontosOrdenados.lastOrNull()
        val emExpediente = pontosOrdenados.size % 2 == 1

        val temTurnoAberto = CalculoResumoVisualDiaUseCase.temTurnoAberto(
            quantidadePontos = pontosOrdenados.size,
            dataReferencia = hoje
        )

        val horasTrabalhadasVisualMinutos =
            CalculoResumoVisualDiaUseCase.horasTrabalhadasPorIntervalosMinutos(
                intervalos = resumoDiaCompleto.intervalos,
                dataReferencia = hoje,
                agora = LocalTime.now()
            )

        // Igual ao "Trabalhado" da Home/widget: soma o abono.
        val minutosTrabalhadosHoje =
            horasTrabalhadasVisualMinutos + resumoDiaCompleto.tempoAbonadoMinutos

        val saldoDiaMinutos = CalculoResumoVisualDiaUseCase.saldoDiaVisualMinutos(
            temTurnoAberto = temTurnoAberto,
            horasTrabalhadasVisualMinutos = horasTrabalhadasVisualMinutos,
            horasTrabalhadasConsolidadasMinutos = resumoDiaCompleto.horasTrabalhadasMinutos,
            tempoAbonadoMinutos = resumoDiaCompleto.tempoAbonadoMinutos,
            cargaHorariaEfetivaMinutos = resumoDiaCompleto.cargaHorariaEfetivaMinutos
        )

        // Mesma dupla chamada que a Home/widget usam para projetar o banco "ao vivo".
        val bancoAteHojeMinutos =
            calcularBancoHorasUseCase.calcularBancoHistoricoAteData(empregoId, hoje)
        val bancoAteVesperaMinutos =
            calcularBancoHorasUseCase.calcularBancoHistoricoAteData(empregoId, hoje.minusDays(1))

        val saldoTotalMinutos = CalculoResumoVisualDiaUseCase.bancoHorasVisualMinutos(
            temTurnoAberto = temTurnoAberto,
            bancoAteDataReferenciaMinutos = bancoAteHojeMinutos,
            bancoAteVesperaMinutos = bancoAteVesperaMinutos,
            saldoDiaVisualMinutos = saldoDiaMinutos
        )

        wearSyncService.syncPontoStatus(
            data = hoje.format(DateFormatters.DATA_CURTA),
            trabalhado = minutosTrabalhadosHoje.minutosParaHoraMinuto(),
            saldoDia = saldoDiaMinutos.minutosParaSaldoFormatado(),
            saldoAtual = saldoTotalMinutos.minutosParaSaldoFormatado(),
            ultimoPonto = ultimoPonto?.dataHora?.format(HORA_FORMATTER),
            // O relógio mostra o texto como chega: o rótulo é traduzido aqui, no idioma do app (C-88).
            ultimoTipo = ultimoPonto?.let {
                textos.de(TipoPonto.getTipoPorIndice(pontosOrdenados.size - 1).texto())
            },
            emExpediente = emExpediente,
            precisaAbrirApp = precisaAbrirApp,
            motivoBloqueio = motivoBloqueio
        )
    }

    private companion object {
        val HORA_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
