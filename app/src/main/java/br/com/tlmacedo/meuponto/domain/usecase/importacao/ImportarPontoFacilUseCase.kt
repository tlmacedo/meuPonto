// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/importacao/ImportarPontoFacilUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.importacao.ErroImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilDia
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilExtrato
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacao
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import timber.log.Timber
import java.time.LocalDateTime
import javax.inject.Inject

class ImportarPontoFacilUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
) {

    suspend operator fun invoke(
        extrato: PontoFacilExtrato,
        empregoId: Long,
        estrategia: EstrategiaConflitoPonto = EstrategiaConflitoPonto.PULAR,
    ): ResultadoImportacaoPontoFacil {
        var pontosImportados = 0
        var pontosIgnorados = 0
        var pontosSubstituidos = 0
        var ausenciasImportadas = 0
        var ausenciasIgnoradas = 0
        val pendencias = mutableListOf<PendenciaImportacao>()
        val erros = mutableListOf<ErroImportacao>()

        // Separate days with punches from days with special events
        val diasComBatidas = extrato.dias.filter { it.batidas.isNotEmpty() }
        val diasComEventos = extrato.dias.filter { it.eventoEspecial != null && it.batidas.isEmpty() }

        // 1. Import time punches
        for (dia in diasComBatidas) {
            try {
                val (imp, ign, sub) = importarBatidasDia(dia, empregoId, estrategia, pendencias)
                pontosImportados += imp
                pontosIgnorados += ign
                pontosSubstituidos += sub

                // Additional annotations on the same day (e.g. Ajuste manual alongside a Feriado or punches)
                for (evento in (listOfNotNull(dia.eventoEspecial) + dia.eventosAdicionais)) {
                    when (evento) {
                        is EventoEspecialPF.AjusteManual ->
                            pendencias.add(PendenciaImportacao(dia.data, evento.descricao, TipoPendenciaImportacao.AJUSTE_MANUAL))
                        is EventoEspecialPF.BancoZerado ->
                            pendencias.add(PendenciaImportacao(dia.data, "Banco de horas zerado", TipoPendenciaImportacao.BANCO_ZERADO))
                        is EventoEspecialPF.Desconhecido ->
                            pendencias.add(PendenciaImportacao(dia.data, evento.textoOriginal, TipoPendenciaImportacao.EVENTO_DESCONHECIDO))
                        else -> Unit
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao importar batidas do dia ${dia.data}")
                erros.add(ErroImportacao(dia.data, "Erro ao importar batidas: ${e.message}"))
            }
        }

        // 2. Import special events (absences, holidays)
        // Group consecutive Férias days into single absence records
        val grupos = agruparEventosConsecutivos(diasComEventos)
        for (grupo in grupos) {
            try {
                val (imp, ign, pend) = importarGrupoEvento(grupo, empregoId, pendencias)
                ausenciasImportadas += imp
                ausenciasIgnoradas += ign
                pendencias.addAll(pend)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao importar evento especial")
                erros.add(ErroImportacao(grupo.first().data, "Erro ao importar evento: ${e.message}"))
            }
        }

        return ResultadoImportacaoPontoFacil(
            diasProcessados = extrato.dias.size,
            pontosImportados = pontosImportados,
            pontosIgnorados = pontosIgnorados,
            pontosSubstituidos = pontosSubstituidos,
            ausenciasImportadas = ausenciasImportadas,
            ausenciasIgnoradas = ausenciasIgnoradas,
            pendencias = pendencias,
            erros = erros,
            periodoInicio = extrato.metadados.periodoInicio,
            periodoFim = extrato.metadados.periodoFim,
            appOrigem = "Ponto Fácil ${extrato.metadados.appVersao}",
            geradoEm = extrato.metadados.geradoEm,
        )
    }

    private suspend fun importarBatidasDia(
        dia: PontoFacilDia,
        empregoId: Long,
        estrategia: EstrategiaConflitoPonto,
        pendencias: MutableList<PendenciaImportacao>,
    ): Triple<Int, Int, Int> {
        var importados = 0
        var ignorados = 0
        var substituidos = 0

        if (dia.batidas.size % 2 != 0) {
            pendencias.add(PendenciaImportacao(
                data = dia.data,
                descricao = "Dia com ${dia.batidas.size} batida(s) — número ímpar. Verifique se falta uma entrada ou saída.",
                tipo = TipoPendenciaImportacao.BATIDA_IMPAR,
            ))
        }

        val pontosExistentes = pontoRepository.buscarPorEmpregoEData(empregoId, dia.data)

        for (batida in dia.batidas) {
            val dataHora = LocalDateTime.of(dia.data, batida.hora)

            // Deduplication: check by NSR first, then by exact dataHora
            val duplicadaPorNsr = batida.nsr != null &&
                    pontosExistentes.any { it.nsr == batida.nsr }
            val duplicadaPorDataHora = pontosExistentes.any { it.dataHora == dataHora }

            if (duplicadaPorNsr || duplicadaPorDataHora) {
                when (estrategia) {
                    EstrategiaConflitoPonto.PULAR -> {
                        ignorados++
                        continue
                    }
                    EstrategiaConflitoPonto.SOBRESCREVER -> {
                        val existente = pontosExistentes.find {
                            (batida.nsr != null && it.nsr == batida.nsr) || it.dataHora == dataHora
                        }
                        existente?.let {
                            pontoRepository.excluir(it)
                            substituidos++
                        }
                    }
                }
            }

            val novoPonto = Ponto(
                empregoId = empregoId,
                dataHora = dataHora,
                horaConsiderada = batida.hora,
                nsr = batida.nsr,
                latitude = batida.latitude,
                longitude = batida.longitude,
                isEditadoManualmente = false,
                observacao = "Importado do Ponto Fácil",
            )
            pontoRepository.inserir(novoPonto)
            importados++
        }

        return Triple(importados, ignorados, substituidos)
    }

    /**
     * Groups consecutive days with the same event type into a list-of-groups.
     * Férias days spanning multiple weeks are merged into one record.
     */
    private fun agruparEventosConsecutivos(dias: List<PontoFacilDia>): List<List<PontoFacilDia>> {
        if (dias.isEmpty()) return emptyList()

        val grupos = mutableListOf<MutableList<PontoFacilDia>>()
        var grupoAtual = mutableListOf(dias.first())

        for (i in 1 until dias.size) {
            val anterior = dias[i - 1]
            val atual = dias[i]
            val mesmaTipo = isMesmoTipoParaGrupo(anterior.eventoEspecial, atual.eventoEspecial)
            val consecutivo = anterior.data.plusDays(1) == atual.data ||
                    anterior.data.plusDays(2) == atual.data || // skip weekends
                    anterior.data.plusDays(3) == atual.data

            if (mesmaTipo && consecutivo) {
                grupoAtual.add(atual)
            } else {
                grupos.add(grupoAtual)
                grupoAtual = mutableListOf(atual)
            }
        }
        grupos.add(grupoAtual)
        return grupos
    }

    private fun isMesmoTipoParaGrupo(a: EventoEspecialPF?, b: EventoEspecialPF?): Boolean {
        if (a == null || b == null) return false
        return when {
            a is EventoEspecialPF.Ferias && b is EventoEspecialPF.Ferias -> true
            a is EventoEspecialPF.FeriadoOficial && b is EventoEspecialPF.FeriadoOficial -> false // Each holiday is independent
            else -> false
        }
    }

    private suspend fun importarGrupoEvento(
        grupo: List<PontoFacilDia>,
        empregoId: Long,
        existingPendencias: MutableList<PendenciaImportacao>,
    ): Triple<Int, Int, List<PendenciaImportacao>> {
        val novasPendencias = mutableListOf<PendenciaImportacao>()
        var importados = 0
        var ignorados = 0

        val dataInicio = grupo.first().data
        val dataFim = grupo.last().data
        val evento = grupo.first().eventoEspecial ?: return Triple(0, 0, emptyList())

        when (evento) {
            is EventoEspecialPF.AjusteManual -> {
                novasPendencias.add(
                    PendenciaImportacao(dataInicio, evento.descricao, TipoPendenciaImportacao.AJUSTE_MANUAL)
                )
                return Triple(0, 0, novasPendencias)
            }
            is EventoEspecialPF.BancoZerado -> {
                novasPendencias.add(
                    PendenciaImportacao(dataInicio, "Banco de horas zerado", TipoPendenciaImportacao.BANCO_ZERADO)
                )
                return Triple(0, 0, novasPendencias)
            }
            is EventoEspecialPF.Desconhecido -> {
                novasPendencias.add(
                    PendenciaImportacao(dataInicio, evento.textoOriginal, TipoPendenciaImportacao.EVENTO_DESCONHECIDO)
                )
                return Triple(0, 0, novasPendencias)
            }
            else -> Unit
        }

        val tipoAusencia = eventoParaTipoAusencia(evento)
        val observacao = eventoParaObservacao(evento)

        // Check for overlap before inserting
        val temSobreposicao = ausenciaRepository.existeSobreposicao(empregoId, dataInicio, dataFim)
        if (temSobreposicao) {
            ignorados += grupo.size
            return Triple(importados, ignorados, novasPendencias)
        }

        val ausencia = Ausencia(
            empregoId = empregoId,
            tipo = tipoAusencia,
            dataInicio = dataInicio,
            dataFim = dataFim,
            descricao = observacao,
            observacao = "Importado do Ponto Fácil",
        )
        ausenciaRepository.inserir(ausencia)
        importados++

        // Process additional events (e.g. Ajuste manual annotations on the same day)
        for (dia in grupo) {
            for (adicional in dia.eventosAdicionais) {
                when (adicional) {
                    is EventoEspecialPF.AjusteManual ->
                        novasPendencias.add(PendenciaImportacao(dia.data, adicional.descricao, TipoPendenciaImportacao.AJUSTE_MANUAL))
                    is EventoEspecialPF.BancoZerado ->
                        novasPendencias.add(PendenciaImportacao(dia.data, "Banco de horas zerado", TipoPendenciaImportacao.BANCO_ZERADO))
                    else -> Unit
                }
            }
        }

        return Triple(importados, ignorados, novasPendencias)
    }

    private fun eventoParaTipoAusencia(evento: EventoEspecialPF): TipoAusencia {
        return when (evento) {
            is EventoEspecialPF.FeriadoOficial -> TipoAusencia.Feriado.Oficial
            is EventoEspecialPF.FeriadoDiaPonte -> TipoAusencia.Feriado.DiaPonte
            is EventoEspecialPF.FeriadoSemana -> TipoAusencia.Feriado.Oficial
            is EventoEspecialPF.Ferias -> TipoAusencia.Ferias
            is EventoEspecialPF.FaltaSemAbono -> TipoAusencia.Falta.Injustificada
            is EventoEspecialPF.FolgaCompensacao -> TipoAusencia.CompensacaoBanco
            is EventoEspecialPF.DayOff -> TipoAusencia.DayOff
            else -> TipoAusencia.Feriado.Oficial
        }
    }

    private fun eventoParaObservacao(evento: EventoEspecialPF): String? {
        return when (evento) {
            is EventoEspecialPF.FeriadoOficial -> evento.nome
            is EventoEspecialPF.FeriadoDiaPonte -> evento.nome?.let { "Dia ponte: $it" }
            is EventoEspecialPF.FeriadoSemana -> evento.nome
            is EventoEspecialPF.Ferias -> if (evento.contaComoTrabalhado) "Férias (conta como hora trabalhada)" else null
            is EventoEspecialPF.FaltaSemAbono -> evento.obs
            is EventoEspecialPF.FolgaCompensacao -> evento.obs
            is EventoEspecialPF.DayOff -> evento.obs
            else -> null
        }
    }
}
