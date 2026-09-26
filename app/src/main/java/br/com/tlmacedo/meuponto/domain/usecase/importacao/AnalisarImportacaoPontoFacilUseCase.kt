package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.util.pluralizar
import br.com.tlmacedo.meuponto.domain.model.importacao.AnaliseImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.ConflitoAnalisePontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF
import br.com.tlmacedo.meuponto.domain.model.importacao.ItemIgnoradoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.ItemImportavelPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.MotivoIgnoradoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaAnalisePontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilDia
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilExtrato
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoAusenciaReconhecidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaAnalisePontoFacil
import timber.log.Timber
import javax.inject.Inject

/**
 * Analisa o extrato do Ponto Fácil sem gravar nada no banco.
 *
 * Regras fechadas no 17C:
 * - Batidas válidas são importáveis.
 * - Férias/feriados/folgas reconhecidos são importáveis como ausência/evento.
 * - Banco zerado, ajuste manual e batida ímpar são pendências.
 * - Eventos não reconhecidos são registrados em log e ignorados; registros,
 *   NSRs e metadados técnicos são tratados conforme a estratégia escolhida.
 * - "Nenhum ponto registrado!" já foi ignorado pelo parser; dias sem batidas/eventos
 *   ficam registrados como ignorados por ausência de registro no arquivo.
 */
class AnalisarImportacaoPontoFacilUseCase @Inject constructor() {

    operator fun invoke(extrato: PontoFacilExtrato): AnaliseImportacaoPontoFacil {
        val importaveis = mutableListOf<ItemImportavelPontoFacil>()
        val ignorados = mutableListOf<ItemIgnoradoPontoFacil>()
        val pendencias = mutableListOf<PendenciaAnalisePontoFacil>()
        val conflitos = mutableListOf<ConflitoAnalisePontoFacil>()

        var totalEventos = 0

        extrato.dias.forEach { dia ->
            dia.batidas.forEach { batida ->
                importaveis.add(
                    ItemImportavelPontoFacil.Batida(
                        data = dia.data,
                        hora = batida.hora,
                        nsr = batida.nsr,
                        isEntrada = batida.isEntrada,
                    )
                )
            }

            if (dia.batidas.size % 2 != 0) {
                pendencias.add(
                    PendenciaAnalisePontoFacil(
                        data = dia.data,
                        tipo = TipoPendenciaAnalisePontoFacil.BATIDA_IMPAR,
                        descricao = "Dia com ${pluralizar(dia.batidas.size, "batida", "batidas")}. Verifique se falta uma entrada ou saída.",
                    )
                )
            }

            val eventosDoDia = eventosDoDia(dia)
            totalEventos += eventosDoDia.size

            eventosDoDia.forEach { evento ->
                when (evento) {
                    is EventoEspecialPF.FeriadoOficial,
                    is EventoEspecialPF.FeriadoDiaPonte,
                    is EventoEspecialPF.FeriadoSemana -> {
                        importaveis.add(
                            ItemImportavelPontoFacil.AusenciaReconhecida(
                                data = dia.data,
                                tipo = TipoAusenciaReconhecidaPontoFacil.FERIADO,
                                descricao = descricaoEvento(evento),
                            )
                        )
                    }

                    is EventoEspecialPF.Ferias -> {
                        importaveis.add(
                            ItemImportavelPontoFacil.AusenciaReconhecida(
                                data = dia.data,
                                tipo = TipoAusenciaReconhecidaPontoFacil.FERIAS,
                                descricao = "Férias",
                            )
                        )
                    }

                    is EventoEspecialPF.FolgaCompensacao -> {
                        importaveis.add(
                            ItemImportavelPontoFacil.AusenciaReconhecida(
                                data = dia.data,
                                tipo = TipoAusenciaReconhecidaPontoFacil.FOLGA,
                                descricao = evento.obs ?: "Folga",
                            )
                        )
                    }

                    is EventoEspecialPF.DayOff -> {
                        importaveis.add(
                            ItemImportavelPontoFacil.AusenciaReconhecida(
                                data = dia.data,
                                tipo = TipoAusenciaReconhecidaPontoFacil.DAY_OFF,
                                descricao = evento.obs ?: "Day off",
                            )
                        )
                    }

                    is EventoEspecialPF.FaltaSemAbono -> {
                        importaveis.add(
                            ItemImportavelPontoFacil.AusenciaReconhecida(
                                data = dia.data,
                                tipo = TipoAusenciaReconhecidaPontoFacil.FALTA_SEM_ABONO,
                                descricao = evento.obs ?: "Falta sem abono",
                            )
                        )
                    }

                    is EventoEspecialPF.BancoZerado -> {
                        pendencias.add(
                            PendenciaAnalisePontoFacil(
                                data = dia.data,
                                tipo = TipoPendenciaAnalisePontoFacil.BANCO_ZERADO,
                                descricao = "Banco de horas zerado",
                            )
                        )
                    }

                    is EventoEspecialPF.AjusteManual -> {
                        pendencias.add(
                            PendenciaAnalisePontoFacil(
                                data = dia.data,
                                tipo = TipoPendenciaAnalisePontoFacil.AJUSTE_MANUAL,
                                descricao = evento.descricao,
                            )
                        )
                    }

                    is EventoEspecialPF.Desconhecido -> {
                        /*
                         * A estratégia de conflito decide o tratamento dos
                         * registros. Texto não reconhecido não pode transformar
                         * cada NSR/localização em uma decisão manual.
                         */
                        Timber.w(
                            "Ponto Fácil: evento não reconhecido ignorado na análise. " +
                                    "data=%s texto=%s",
                            dia.data,
                            evento.textoOriginal
                        )
                    }
                }
            }

            if (dia.batidas.isEmpty() && eventosDoDia.isEmpty()) {
                ignorados.add(
                    ItemIgnoradoPontoFacil(
                        data = dia.data,
                        motivo = MotivoIgnoradoPontoFacil.SEM_PONTO_REGISTRADO,
                        descricao = "Sem ponto registrado no arquivo. Nada será importado; o app calculará o saldo do dia conforme a jornada.",
                    )
                )
            }
        }

        val analise = AnaliseImportacaoPontoFacil(
            diasEncontrados = extrato.dias.size,
            diasComBatidas = extrato.dias.count { it.batidas.isNotEmpty() },
            batidasEncontradas = extrato.dias.sumOf { it.batidas.size },
            totalEventosReconhecidos = totalEventos,
            importaveis = importaveis,
            ignorados = ignorados,
            pendencias = pendencias.sortedWith(
                compareByDescending<PendenciaAnalisePontoFacil> { it.data }
                    .thenBy { it.tipo.name }
                    .thenBy { it.horario }
                    .thenBy { it.descricao }
            ),
            conflitos = conflitos,
        )

        Timber.i(
            "AnalisePontoFacil | dias=%d diasComBatidas=%d batidas=%d eventos=%d importaveis=%d ignorados=%d pendencias=%d conflitos=%d bancoZerado=%d ajusteManual=%d batidaImpar=%d",
            analise.diasEncontrados,
            analise.diasComBatidas,
            analise.batidasEncontradas,
            analise.totalEventosReconhecidos,
            analise.importaveis.size,
            analise.ignorados.size,
            analise.pendencias.size,
            analise.conflitos.size,
            analise.pendenciasBancoZerado,
            analise.pendenciasAjusteManual,
            analise.pendenciasBatidaImpar,
        )

        return analise
    }

    private fun eventosDoDia(dia: PontoFacilDia): List<EventoEspecialPF> {
        return (listOfNotNull(dia.eventoEspecial) + dia.eventosAdicionais)
            .distinctBy(::chaveEvento)
    }

    private fun chaveEvento(evento: EventoEspecialPF): String {
        return when (evento) {
            is EventoEspecialPF.AjusteManual -> "AJUSTE:${
                evento.descricao.trim().lowercase()
            }:${evento.duracaoMinutos}"

            is EventoEspecialPF.BancoZerado -> "BANCO_ZERADO"
            is EventoEspecialPF.DayOff -> "DAY_OFF:${evento.obs.orEmpty().trim().lowercase()}"
            is EventoEspecialPF.Desconhecido -> "DESCONHECIDO:${
                evento.textoOriginal.trim().lowercase()
            }:${evento.duracaoMinutos}"

            is EventoEspecialPF.FaltaSemAbono -> "FALTA:${evento.obs.orEmpty().trim().lowercase()}"
            is EventoEspecialPF.FeriadoDiaPonte -> "FERIADO_PONTE:${
                evento.nome.orEmpty().trim().lowercase()
            }"

            is EventoEspecialPF.FeriadoOficial -> "FERIADO_OFICIAL:${
                evento.nome.orEmpty().trim().lowercase()
            }"

            is EventoEspecialPF.FeriadoSemana -> "FERIADO_SEMANA:${
                evento.nome.orEmpty().trim().lowercase()
            }"

            is EventoEspecialPF.Ferias -> "FERIAS:${evento.contaComoTrabalhado}"
            is EventoEspecialPF.FolgaCompensacao -> "FOLGA:${
                evento.obs.orEmpty().trim().lowercase()
            }"
        }
    }

    private fun descricaoEvento(evento: EventoEspecialPF): String {
        return when (evento) {
            is EventoEspecialPF.FeriadoOficial -> evento.nome ?: "Feriado"
            is EventoEspecialPF.FeriadoDiaPonte -> evento.nome ?: "Feriado / dia ponte"
            is EventoEspecialPF.FeriadoSemana -> evento.nome ?: "Feriado"
            else -> evento.toString()
        }
    }
}
