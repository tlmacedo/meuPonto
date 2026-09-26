// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/importacao/ImportarPontoFacilUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.util.pluralizar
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.abs

class ImportarPontoFacilUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
) {

    suspend operator fun invoke(
        extrato: PontoFacilExtrato,
        empregoId: Long,
        estrategia: EstrategiaConflitoPonto = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
    ): ResultadoImportacaoPontoFacil {
        var pontosImportados = 0
        var pontosIgnorados = 0
        var pontosSubstituidos = 0
        var ausenciasImportadas = 0
        var ausenciasIgnoradas = 0
        val pendencias = mutableListOf<PendenciaImportacao>()
        val erros = mutableListOf<ErroImportacao>()

        val diasComBatidas = extrato.dias.filter { it.batidas.isNotEmpty() }
        val diasComEventos = extrato.dias.filter { it.eventoEspecial != null && it.batidas.isEmpty() }

        // 1. Importar batidas
        for (dia in diasComBatidas) {
            try {
                val (imp, ign, sub) = importarBatidasDia(dia, empregoId, estrategia, pendencias)
                pontosImportados += imp
                pontosIgnorados += ign
                pontosSubstituidos += sub


            } catch (e: Exception) {
                Timber.e(e, "Erro ao importar batidas do dia ${dia.data}")
                erros.add(ErroImportacao(dia.data, "Erro ao importar batidas: ${e.message}"))
            }
        }

        // 2. Importar somente eventos seguros e registrar pendências.
        //
        // 17C.3.1:
        // - Férias e feriados são importáveis automaticamente.
        // - Banco zerado, ajuste manual e evento desconhecido viram pendência.
        // - Processa evento principal e eventos adicionais do mesmo dia.
        // - Não usa agrupamento aqui para o relatório bater com a análise:
        //   cada dia/evento seguro conta como 1 ausência importada.
        for (dia in extrato.dias) {
            val eventos = eventosDoDiaParaImportacaoSegura(dia)
            if (eventos.isEmpty()) continue

            try {
                eventos.forEach { evento ->
                    val (imp, ign) = importarEventoSeguroOuPendencia(
                        dia = dia,
                        empregoId = empregoId,
                        evento = evento,
                        estrategia = estrategia,
                        pendencias = pendencias,
                    )
                    ausenciasImportadas += imp
                    ausenciasIgnoradas += ign
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao importar evento seguro/pendência do dia ${dia.data}")
                erros.add(ErroImportacao(dia.data, "Erro ao importar evento: ${e.message}"))
            }
        }

        val pendenciasOrdenadas = pendencias.sortedWith(
            compareByDescending<PendenciaImportacao> { it.data }
                .thenBy { it.tipo.name }
                .thenBy { it.horarioImportado ?: it.horarioExistente ?: LocalTime.MIN }
                .thenBy { it.descricao }
        )

        val errosOrdenados = erros.sortedWith(
            compareByDescending<ErroImportacao> { it.data ?: LocalDate.MIN }
                .thenBy { it.descricao }
        )

        Timber.i(
            "ImportarPontoFacilUseCase | fim seguro estrategia=%s pontosImportados=%d pontosIgnorados=%d pontosSubstituidos=%d ausenciasImportadas=%d ausenciasIgnoradas=%d pendencias=%d erros=%d",
            estrategia.name,
            pontosImportados,
            pontosIgnorados,
            pontosSubstituidos,
            ausenciasImportadas,
            ausenciasIgnoradas,
            pendenciasOrdenadas.size,
            errosOrdenados.size,
        )

        return ResultadoImportacaoPontoFacil(
            diasProcessados = extrato.dias.size,
            pontosImportados = pontosImportados,
            pontosIgnorados = pontosIgnorados,
            pontosSubstituidos = pontosSubstituidos,
            ausenciasImportadas = ausenciasImportadas,
            ausenciasIgnoradas = ausenciasIgnoradas,
            pendencias = pendenciasOrdenadas,
            erros = errosOrdenados,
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
            pendencias.add(
                PendenciaImportacao(
                    data = dia.data,
                    descricao = "Dia com ${pluralizar(dia.batidas.size, "batida", "batidas")} — número ímpar. Verifique se falta uma entrada ou saída.",
                    tipo = TipoPendenciaImportacao.BATIDA_IMPAR,
                )
            )
        }

        // Para SOBRESCREVER_DIA: apaga todos os pontos do dia antes de inserir
        var pontosExistentes = if (estrategia == EstrategiaConflitoPonto.SOBRESCREVER_DIA) {
            pontoRepository.excluirTodosPorEmpregoEData(empregoId, dia.data)
            substituidos += 0 // contabilizado como sub após inserção
            emptyList()
        } else {
            pontoRepository.buscarPorEmpregoEData(empregoId, dia.data)
        }

        for (batida in dia.batidas) {
            val dataHora = LocalDateTime.of(dia.data, batida.hora)

            if (estrategia == EstrategiaConflitoPonto.MANTER_ADICIONANDO) {
                val duplicataExata = pontosExistentes.any {
                    (batida.nsr != null && it.nsr == batida.nsr) || it.dataHora == dataHora
                }
                if (duplicataExata) {
                    ignorados++
                    continue
                }

                val existenteProximo = pontosExistentes.find { existing ->
                    abs(ChronoUnit.MINUTES.between(existing.dataHora, dataHora)) <= 5
                }
                if (existenteProximo != null) {
                    pendencias.add(
                        PendenciaImportacao(
                            data = dia.data,
                            descricao = "Batida próxima a registro existente: ${existenteProximo.horaConsiderada} (existente) × ${batida.hora} (importado) — verifique qual é o correto.",
                            tipo = TipoPendenciaImportacao.DUPLICATA_PROXIMA,
                            horarioExistente = existenteProximo.horaConsiderada,
                            horarioImportado = batida.hora,
                        )
                    )
                    continue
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
            if (estrategia == EstrategiaConflitoPonto.SOBRESCREVER_DIA) substituidos++ else importados++
        }

        // Para SOBRESCREVER_DIA os pontos inseridos são contados como importados no relatório
        if (estrategia == EstrategiaConflitoPonto.SOBRESCREVER_DIA) {
            importados = substituidos
            substituidos = 0
        }

        return Triple(importados, ignorados, substituidos)
    }

    /**
     * 17C.3 — Define o que é seguro para importação automática.
     *
     * Seguro:
     * - Batidas válidas.
     * - Férias.
     * - Feriados.
     *
     * Não seguro:
     * - Banco de horas zerado.
     * - Ajuste manual.
     * - Evento desconhecido.
     * - Batida ímpar.
     */
    private fun isEventoSeguroParaImportacaoAutomatica(evento: EventoEspecialPF?): Boolean {
        return when (evento) {
            is EventoEspecialPF.Ferias,
            is EventoEspecialPF.FeriadoOficial,
            is EventoEspecialPF.FeriadoDiaPonte,
            is EventoEspecialPF.FeriadoSemana -> true

            else -> false
        }
    }

    private fun eventosDoDiaParaImportacaoSegura(dia: PontoFacilDia): List<EventoEspecialPF> {
        return (listOfNotNull(dia.eventoEspecial) + dia.eventosAdicionais)
            .distinctBy(::chaveEventoParaImportacaoSegura)
    }

    private fun chaveEventoParaImportacaoSegura(evento: EventoEspecialPF): String {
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

    private suspend fun importarEventoSeguroOuPendencia(
        dia: PontoFacilDia,
        empregoId: Long,
        evento: EventoEspecialPF,
        estrategia: EstrategiaConflitoPonto,
        pendencias: MutableList<PendenciaImportacao>,
    ): Pair<Int, Int> {
        return when (evento) {
            is EventoEspecialPF.Ferias,
            is EventoEspecialPF.FeriadoOficial,
            is EventoEspecialPF.FeriadoDiaPonte,
            is EventoEspecialPF.FeriadoSemana -> {
                importarAusenciaSeguraDoDia(
                    dia = dia,
                    empregoId = empregoId,
                    evento = evento,
                    estrategia = estrategia,
                )
            }

            is EventoEspecialPF.BancoZerado -> {
                pendencias.add(
                    PendenciaImportacao(
                        data = dia.data,
                        descricao = "Banco de horas zerado",
                        tipo = TipoPendenciaImportacao.BANCO_ZERADO,
                    )
                )
                0 to 0
            }

            is EventoEspecialPF.AjusteManual -> {
                pendencias.add(
                    PendenciaImportacao(
                        data = dia.data,
                        descricao = evento.descricao,
                        tipo = TipoPendenciaImportacao.AJUSTE_MANUAL,
                    )
                )
                0 to 0
            }

            is EventoEspecialPF.Desconhecido -> {
                pendencias.add(
                    PendenciaImportacao(
                        data = dia.data,
                        descricao = evento.textoOriginal,
                        tipo = TipoPendenciaImportacao.EVENTO_DESCONHECIDO,
                    )
                )
                0 to 0
            }

            // Estes tipos ainda não entram como importação automática no 17C.3.
            // Podem ser liberados depois, com regra própria.
            is EventoEspecialPF.FolgaCompensacao,
            is EventoEspecialPF.DayOff,
            is EventoEspecialPF.FaltaSemAbono -> {
                pendencias.add(
                    PendenciaImportacao(
                        data = dia.data,
                        descricao = eventoParaObservacao(evento) ?: evento.toString(),
                        tipo = TipoPendenciaImportacao.EVENTO_DESCONHECIDO,
                    )
                )
                0 to 0
            }
        }
    }

    private suspend fun importarAusenciaSeguraDoDia(
        dia: PontoFacilDia,
        empregoId: Long,
        evento: EventoEspecialPF,
        estrategia: EstrategiaConflitoPonto,
    ): Pair<Int, Int> {
        if (estrategia == EstrategiaConflitoPonto.SOBRESCREVER_DIA) {
            removerAusenciasImportadasDoPontoFacilNoDia(
                empregoId = empregoId,
                data = dia.data,
            )
        }

        val temSobreposicao = ausenciaRepository.existeSobreposicao(
            empregoId = empregoId,
            dataInicio = dia.data,
            dataFim = dia.data,
        )

        if (temSobreposicao) {
            return 0 to 1
        }

        val ausencia = Ausencia(
            empregoId = empregoId,
            tipo = eventoParaTipoAusencia(evento),
            dataInicio = dia.data,
            dataFim = dia.data,
            descricao = eventoParaObservacao(evento),
            observacao = "Importado do Ponto Fácil",
        )

        ausenciaRepository.inserir(ausencia)

        Timber.i(
            "ImportarPontoFacilUseCase | ausencia segura importada data=%s tipo=%s",
            dia.data,
            evento::class.simpleName,
        )

        return 1 to 0
    }

    private suspend fun removerAusenciasImportadasDoPontoFacilNoDia(
        empregoId: Long,
        data: LocalDate,
    ): Int {
        val ausenciasDoDia = ausenciaRepository.buscarPorData(empregoId, data)

        val importadasPontoFacil = ausenciasDoDia.filter { ausencia ->
            isAusenciaImportadaDoPontoFacil(ausencia)
        }

        importadasPontoFacil.forEach { ausencia ->
            ausenciaRepository.excluirPorId(ausencia.id)
        }

        if (importadasPontoFacil.isNotEmpty()) {
            Timber.i(
                "ImportarPontoFacilUseCase | sobrescrever removeu ausencias importadas do Ponto Fácil data=%s quantidade=%d",
                data,
                importadasPontoFacil.size,
            )
        }

        return importadasPontoFacil.size
    }

    private fun isAusenciaImportadaDoPontoFacil(ausencia: Ausencia): Boolean {
        val observacao = ausencia.observacao.orEmpty()
        val descricao = ausencia.descricao.orEmpty()

        return observacao.contains("Ponto Fácil", ignoreCase = true) ||
                descricao.contains("Ponto Fácil", ignoreCase = true)
    }

    private fun agruparEventosConsecutivos(dias: List<PontoFacilDia>): List<List<PontoFacilDia>> {
        if (dias.isEmpty()) return emptyList()

        val grupos = mutableListOf<MutableList<PontoFacilDia>>()
        var grupoAtual = mutableListOf(dias.first())

        for (i in 1 until dias.size) {
            val anterior = dias[i - 1]
            val atual = dias[i]
            val mesmaTipo = isMesmoTipoParaGrupo(anterior.eventoEspecial, atual.eventoEspecial)
            val consecutivo = anterior.data.plusDays(1) == atual.data ||
                    anterior.data.plusDays(2) == atual.data ||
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
            a is EventoEspecialPF.FeriadoOficial && b is EventoEspecialPF.FeriadoOficial -> false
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
                val (imp, ign) = importarDeclaracoesParaGrupo(grupo, empregoId, evento.duracaoMinutos, evento.descricao)
                if (imp == 0 && ign == 0)
                    novasPendencias.add(PendenciaImportacao(dataInicio, evento.descricao, TipoPendenciaImportacao.AJUSTE_MANUAL))
                return Triple(imp, ign, novasPendencias)
            }
            is EventoEspecialPF.BancoZerado -> {
                novasPendencias.add(PendenciaImportacao(dataInicio, "Banco de horas zerado", TipoPendenciaImportacao.BANCO_ZERADO))
                return Triple(0, 0, novasPendencias)
            }
            is EventoEspecialPF.Desconhecido -> {
                val (imp, ign) = importarDeclaracoesParaGrupo(grupo, empregoId, evento.duracaoMinutos, evento.textoOriginal)
                if (imp == 0 && ign == 0)
                    novasPendencias.add(PendenciaImportacao(dataInicio, evento.textoOriginal, TipoPendenciaImportacao.EVENTO_DESCONHECIDO))
                return Triple(imp, ign, novasPendencias)
            }
            else -> Unit
        }

        val tipoAusencia = eventoParaTipoAusencia(evento)
        val observacao = eventoParaObservacao(evento)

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

        for (dia in grupo) {
            for (adicional in dia.eventosAdicionais) {
                when (adicional) {
                    is EventoEspecialPF.AjusteManual -> {
                        if (importarComoDeclaracao(dia.data, empregoId, adicional.duracaoMinutos, adicional.descricao))
                            importados++
                        else
                            novasPendencias.add(PendenciaImportacao(dia.data, adicional.descricao, TipoPendenciaImportacao.AJUSTE_MANUAL))
                    }
                    is EventoEspecialPF.BancoZerado ->
                        novasPendencias.add(PendenciaImportacao(dia.data, "Banco de horas zerado", TipoPendenciaImportacao.BANCO_ZERADO))
                    is EventoEspecialPF.Desconhecido -> {
                        if (importarComoDeclaracao(dia.data, empregoId, adicional.duracaoMinutos, adicional.textoOriginal))
                            importados++
                        else
                            novasPendencias.add(PendenciaImportacao(dia.data, adicional.textoOriginal, TipoPendenciaImportacao.EVENTO_DESCONHECIDO))
                    }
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

    private suspend fun importarComoDeclaracao(
        data: LocalDate,
        empregoId: Long,
        duracaoMinutos: Int?,
        motivo: String,
    ): Boolean {
        val minutos = duracaoMinutos ?: return false
        val ausencia = Ausencia.criarDeclaracao(
            empregoId = empregoId,
            data = data,
            horaInicio = LocalTime.of(0, 0),
            duracaoDeclaracaoMinutos = minutos,
            duracaoAbonoMinutos = minutos,
            motivo = "Importado do Ponto Fácil: $motivo",
        )
        ausenciaRepository.inserir(ausencia)
        return true
    }

    private suspend fun importarDeclaracoesParaGrupo(
        grupo: List<PontoFacilDia>,
        empregoId: Long,
        duracaoMinutos: Int?,
        motivo: String,
    ): Pair<Int, Int> {
        val minutos = duracaoMinutos ?: return Pair(0, 0)
        var importados = 0
        var ignorados = 0
        for (dia in grupo) {
            val temSobreposicao = ausenciaRepository.existeSobreposicao(empregoId, dia.data, dia.data)
            if (temSobreposicao) { ignorados++; continue }
            val ausencia = Ausencia.criarDeclaracao(
                empregoId = empregoId,
                data = dia.data,
                horaInicio = LocalTime.of(0, 0),
                duracaoDeclaracaoMinutos = minutos,
                duracaoAbonoMinutos = minutos,
                motivo = "Importado do Ponto Fácil: $motivo",
            )
            ausenciaRepository.inserir(ausencia)
            importados++
        }
        return Pair(importados, ignorados)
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
