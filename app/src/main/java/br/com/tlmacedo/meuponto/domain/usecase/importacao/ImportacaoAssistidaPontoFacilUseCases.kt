package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.util.pluralizar
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.EventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.importacao.AnotacaoResolvidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.AuditoriaDecisaoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.AusenciaResolvidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.ErroImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoBancoHorasResolvidoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilBatida
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilDia
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilExtrato
import br.com.tlmacedo.meuponto.domain.model.importacao.PreviaResultadoDiaImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusDiaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoAnotacaoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.abs

class ConstruirSessaoImportacaoAssistidaPontoFacilUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
) {
    suspend operator fun invoke(
        extrato: PontoFacilExtrato,
        empregoId: Long,
        estrategia: EstrategiaConflitoPonto,
    ): SessaoImportacaoAssistidaPontoFacil {
        val dias = extrato.dias
            .sortedByDescending { it.data }
            .map { dia ->
                val pontosExistentes = pontoRepository.buscarPorEmpregoEData(empregoId, dia.data)
                val ausenciasExistentes = ausenciaRepository.buscarPorData(empregoId, dia.data)
                ImportacaoAssistidaPontoFacilEngine.construirDia(
                    dia = dia,
                    pontosExistentes = pontosExistentes,
                    ausenciasExistentes = ausenciasExistentes,
                    estrategia = estrategia,
                )
            }

        return SessaoImportacaoAssistidaPontoFacil(
            empregoId = empregoId,
            appOrigem = "Ponto Fácil ${extrato.metadados.appVersao}",
            periodoInicio = extrato.metadados.periodoInicio,
            periodoFim = extrato.metadados.periodoFim,
            geradoEm = ImportacaoAssistidaPontoFacilEngine.parseGeradoEm(extrato.metadados.geradoEm),
            estrategia = estrategia,
            dias = dias,
        )
    }
}

class ResolverPendenciaImportacaoAssistidaPontoFacilUseCase @Inject constructor() {
    operator fun invoke(
        sessao: SessaoImportacaoAssistidaPontoFacil,
        decisao: DecisaoPendenciaPontoFacil,
    ): SessaoImportacaoAssistidaPontoFacil {
        val ocorrencias = sessao.dias.flatMap { dia ->
            dia.pendencias
                .filter { it.id == decisao.pendenciaId }
                .map { pendencia -> dia.data to pendencia }
        }

        /*
         * Log temporário deste chamado.
         *
         * Permite distinguir:
         * - ID inexistente;
         * - ID duplicado;
         * - decisão aplicada sem mudança de status;
         * - sessão correta sendo atualizada.
         */
        Timber.i(
            "PontoFacilResolucao | sessao=%s decisao=%s pendenciaId=%s " +
                    "ocorrencias=%d dias=%d abertasAntes=%d",
            sessao.id,
            decisao::class.simpleName,
            decisao.pendenciaId,
            ocorrencias.size,
            sessao.dias.size,
            sessao.pendenciasAbertas
        )

        if (ocorrencias.isEmpty()) {
            val idsDisponiveis = sessao.dias
                .flatMap { dia ->
                    dia.pendencias.map { pendencia ->
                        "${dia.data}:${pendencia.id}:${pendencia.status}"
                    }
                }
                .joinToString("|")

            Timber.e(
                "PontoFacilResolucao | pendencia não encontrada. " +
                        "procurada=%s disponiveis=%s",
                decisao.pendenciaId,
                idsDisponiveis
            )
        }

        if (ocorrencias.size > 1) {
            Timber.e(
                "PontoFacilResolucao | pendencia duplicada. id=%s " +
                        "datas=%s",
                decisao.pendenciaId,
                ocorrencias.joinToString { it.first.toString() }
            )
        }

        val diasAtualizados = sessao.dias.map { dia ->
            if (dia.pendencias.none { it.id == decisao.pendenciaId }) {
                dia
            } else {
                ImportacaoAssistidaPontoFacilEngine.aplicarDecisao(
                    dia = dia,
                    decisao = decisao,
                    estrategia = sessao.estrategia,
                )
            }
        }

        val sessaoAtualizada = sessao.copy(
            dias = diasAtualizados
        )

        val statusDepois = sessaoAtualizada.dias
            .flatMap { it.pendencias }
            .firstOrNull { it.id == decisao.pendenciaId }
            ?.status

        Timber.i(
            "PontoFacilResolucao | pendenciaId=%s statusDepois=%s " +
                    "abertasDepois=%d podeConcluir=%s",
            decisao.pendenciaId,
            statusDepois,
            sessaoAtualizada.pendenciasAbertas,
            sessaoAtualizada.podeConcluirImportacao
        )

        return sessaoAtualizada
    }
}

class AplicarImportacaoAssistidaPontoFacilUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val eventoBancoHorasRepository: EventoBancoHorasRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
) {
    suspend operator fun invoke(sessao: SessaoImportacaoAssistidaPontoFacil): ResultadoImportacaoPontoFacil {
        var pontosImportados = 0
        var pontosIgnorados = 0
        var pontosSubstituidos = 0
        var ausenciasImportadas = 0
        var ausenciasIgnoradas = 0
        var eventosBancoImportados = 0
        var anotacoesImportadas = 0
        var itensIgnoradosPeloUsuario = 0
        val pendenciasAbertas = mutableListOf<PendenciaImportacao>()
        val erros = mutableListOf<ErroImportacao>()
        val auditoria = mutableListOf<AuditoriaDecisaoImportacaoPontoFacil>()

        sessao.dias.forEach { dia ->
            if (dia.temPendenciaAberta) {
                pendenciasAbertas += dia.pendencias.filter { it.status == StatusPendenciaImportacaoAssistida.ABERTA }
                    .map {
                        PendenciaImportacao(
                            data = it.data,
                            descricao = it.descricao,
                            tipo = ImportacaoAssistidaPontoFacilEngine.toPendenciaLegada(it.tipo),
                            horarioImportado = it.horarioReferencia,
                        )
                    }
                return@forEach
            }

            try {
                val previa = dia.previa

                val deveSubstituir =
                    sessao.estrategia == EstrategiaConflitoPonto.SOBRESCREVER_DIA || previa.substituirDadosDoDia
                if (deveSubstituir) {
                    pontosSubstituidos += pontoRepository.excluirTodosPorEmpregoEData(
                        sessao.empregoId,
                        dia.data
                    )
                    removerAusenciasImportadasDoPontoFacilNoDia(sessao.empregoId, dia.data)
                }

                val pontosExistentes =
                    if (deveSubstituir) emptyList() else pontoRepository.buscarPorEmpregoEData(
                        sessao.empregoId,
                        dia.data
                    )

                previa.batidasDetalhadasParaImportar.forEach { batida ->
                    val dataHora = LocalDateTime.of(dia.data, batida.hora)
                    val duplicataExata = pontosExistentes.any {
                        (batida.nsr != null && it.nsr == batida.nsr) || it.dataHora == dataHora
                    }
                    if (duplicataExata) {
                        pontosIgnorados++
                    } else {
                        pontoRepository.inserir(
                            Ponto(
                                empregoId = sessao.empregoId,
                                dataHora = dataHora,
                                horaConsiderada = batida.hora,
                                nsr = batida.nsr,
                                latitude = batida.latitude,
                                longitude = batida.longitude,
                                isEditadoManualmente = batida.nsr == null,
                                observacao = if (batida.nsr == null) {
                                    "Criado durante a revisão da importação do Ponto Fácil"
                                } else {
                                    "Importado do Ponto Fácil"
                                },
                            )
                        )
                        pontosImportados++
                    }
                }

                previa.ausenciasParaCriar.forEach { ausenciaResolvida ->
                    val existeSobreposicao = ausenciaRepository.existeSobreposicao(
                        empregoId = sessao.empregoId,
                        dataInicio = ausenciaResolvida.dataInicio,
                        dataFim = ausenciaResolvida.dataFim,
                    )
                    if (existeSobreposicao && !deveSubstituir) {
                        ausenciasIgnoradas++
                    } else {
                        ausenciaRepository.inserir(
                            ImportacaoAssistidaPontoFacilEngine.toAusencia(
                                ausenciaResolvida,
                                sessao.empregoId
                            )
                        )
                        ausenciasImportadas++
                    }
                }

                previa.eventosBancoParaCriar.forEach { eventoResolvido ->
                    eventoBancoHorasRepository.inserir(
                        EventoBancoHoras(
                            empregoId = sessao.empregoId,
                            dataHoraEvento = eventoResolvido.data.atTime(12, 0),
                            tipoEvento = eventoResolvido.tipoEvento,
                            saldoAnteriorMinutos = 0,
                            saldoNovoMinutos = eventoResolvido.deltaMinutos,
                            motivo = eventoResolvido.motivo,
                            observacao = eventoResolvido.observacao,
                            automatico = true,
                        )
                    )
                    eventosBancoImportados++
                }

                previa.anotacoesParaCriar.forEach { anotacao ->
                    ajusteSaldoRepository.inserir(
                        AjusteSaldo(
                            empregoId = sessao.empregoId,
                            data = anotacao.data,
                            minutos = 0,
                            tipo = TipoAjusteSaldo.INFORMATIVO,
                            justificativa = buildString {
                                if (anotacao.titulo.isNotBlank()) {
                                    append(anotacao.titulo)
                                    append(": ")
                                }
                                append(anotacao.descricao)
                                if (!contains("Ponto Fácil", ignoreCase = true)) {
                                    append(" (Importado do Ponto Fácil)")
                                }
                            }
                        )
                    )
                    anotacoesImportadas++
                }

                itensIgnoradosPeloUsuario += dia.pendencias.count {
                    it.status == StatusPendenciaImportacaoAssistida.IGNORADA ||
                            it.status == StatusPendenciaImportacaoAssistida.DESCARTADA
                }
                auditoria += ImportacaoAssistidaPontoFacilEngine.gerarAuditoria(sessao.id, dia)
            } catch (t: Throwable) {
                Timber.e(t, "Erro ao aplicar dia assistido %s", dia.data)
                erros += ErroImportacao(dia.data, "Erro ao aplicar dia ${dia.data}: ${t.message}")
            }
        }

        return ResultadoImportacaoPontoFacil(
            diasProcessados = sessao.dias.size,
            pontosImportados = pontosImportados,
            pontosIgnorados = pontosIgnorados,
            pontosSubstituidos = pontosSubstituidos,
            ausenciasImportadas = ausenciasImportadas,
            ausenciasIgnoradas = ausenciasIgnoradas,
            eventosBancoImportados = eventosBancoImportados,
            anotacoesImportadas = anotacoesImportadas,
            pendenciasResolvidas = auditoria.size,
            itensIgnoradosPeloUsuario = itensIgnoradosPeloUsuario,
            pendencias = pendenciasAbertas.sortedByDescending { it.data },
            erros = erros.sortedByDescending { it.data ?: LocalDate.MIN },
            auditoria = auditoria.sortedByDescending { it.data },
            periodoInicio = sessao.periodoInicio,
            periodoFim = sessao.periodoFim,
            appOrigem = sessao.appOrigem,
            geradoEm = sessao.geradoEm?.toString().orEmpty(),
        )
    }

    private suspend fun removerAusenciasImportadasDoPontoFacilNoDia(
        empregoId: Long,
        data: LocalDate,
    ) {
        val ausenciasDoDia = ausenciaRepository.buscarPorData(empregoId, data)
        ausenciasDoDia
            .filter { ImportacaoAssistidaPontoFacilEngine.isAusenciaImportadaDoPontoFacil(it) }
            .forEach { ausenciaRepository.excluirPorId(it.id) }
    }
}

internal object ImportacaoAssistidaPontoFacilEngine {
    fun construirDia(
        dia: PontoFacilDia,
        pontosExistentes: List<Ponto>,
        ausenciasExistentes: List<Ausencia>,
        estrategia: EstrategiaConflitoPonto,
    ): DiaImportacaoAssistidaPontoFacil {
        val eventosArquivo = deduplicarEventosDoDia(dia)
        val pendencias = mutableListOf<PendenciaImportacaoAssistidaPontoFacil>()

        if (dia.batidas.size % 2 != 0) {
            pendencias += PendenciaImportacaoAssistidaPontoFacil(
                data = dia.data,
                tipo = TipoPendenciaImportacaoAssistida.BATIDA_IMPAR,
                descricao = "Dia com ${pluralizar(dia.batidas.size, "batida", "batidas")}. Verifique se falta uma entrada ou saída.",
            )
        }

        eventosArquivo.forEach { evento ->
            when (evento) {
                is EventoEspecialPF.BancoZerado -> pendencias += PendenciaImportacaoAssistidaPontoFacil(
                    data = dia.data,
                    tipo = TipoPendenciaImportacaoAssistida.BANCO_ZERADO,
                    descricao = "Banco de horas zerado",
                    detalheOriginal = "Banco de horas zerado conforme extrato do Ponto Fácil.",
                )

                is EventoEspecialPF.AjusteManual -> pendencias += PendenciaImportacaoAssistidaPontoFacil(
                    data = dia.data,
                    tipo = TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL,
                    descricao = evento.descricao,
                    detalheOriginal = evento.descricao,
                    duracaoSugeridaMinutos = evento.duracaoMinutos?.toLong(),
                )

                is EventoEspecialPF.Desconhecido -> {
                    /*
                     * Eventos desconhecidos não controlam a gravação dos pontos.
                     * NSR, localização e registros seguem a estratégia global.
                     */
                    Timber.w(
                        "Ponto Fácil: evento desconhecido ignorado na sessão. " +
                                "data=%s texto=%s",
                        dia.data,
                        evento.textoOriginal
                    )
                }

                else -> Unit
            }
        }

        /*
         * A existência de ausência no app não transforma cada batida em
         * pendência. A estratégia escolhida governa os registros:
         *
         * - SOBRESCREVER_DIA substitui os pontos e remove somente ausências
         *   anteriormente importadas pelo Ponto Fácil;
         * - MANTER_ADICIONANDO preserva os dados atuais e adiciona registros
         *   novos, sem apagar ausências cadastradas manualmente.
         */

        /*
         * Em MANTER_ADICIONANDO, duplicatas exatas podem ser descartadas
         * automaticamente, mas batidas muito próximas de um registro existente
         * continuam exigindo confirmação do usuário para evitar importação
         * acidental de um registro duplicado com horário ligeiramente diferente.
         */
        if (estrategia == EstrategiaConflitoPonto.MANTER_ADICIONANDO) {
            dia.batidas.forEach { batida ->
                val dataHoraImportada = dia.data.atTime(batida.hora)
                val duplicataExata = pontosExistentes.any {
                    it.dataHora == dataHoraImportada || (batida.nsr != null && batida.nsr == it.nsr)
                }

                if (!duplicataExata) {
                    val existenteProximo = pontosExistentes
                        .sortedBy { it.dataHora }
                        .firstOrNull {
                            abs(ChronoUnit.MINUTES.between(it.dataHora, dataHoraImportada)) <= 5
                        }

                    if (existenteProximo != null) {
                        pendencias += PendenciaImportacaoAssistidaPontoFacil(
                            data = dia.data,
                            tipo = TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL,
                            descricao = "Batida próxima a registro existente: ${existenteProximo.horaConsiderada} (existente) x ${batida.hora} (importado).",
                            detalheOriginal = "Registro existente ${existenteProximo.horaConsiderada} e importado ${batida.hora}.",
                        )
                    }
                }
            }
        }

        val diaAssistido = DiaImportacaoAssistidaPontoFacil(
            data = dia.data,
            batidasArquivo = dia.batidas.map { it.hora },
            batidasArquivoDetalhadas = dia.batidas,
            eventosArquivo = eventosArquivo,
            pontosExistentesApp = pontosExistentes.sortedBy { it.dataHora },
            ausenciasExistentesApp = ausenciasExistentes.sortedBy { it.dataInicio },
            status = if (pendencias.isEmpty()) StatusDiaImportacaoAssistida.PRONTO_AUTOMATICO else StatusDiaImportacaoAssistida.COM_PENDENCIA,
            pendencias = pendencias,
        )
        return recalcularDia(diaAssistido, estrategia)
    }

    fun aplicarDecisao(
        dia: DiaImportacaoAssistidaPontoFacil,
        decisao: DecisaoPendenciaPontoFacil,
        estrategia: EstrategiaConflitoPonto,
    ): DiaImportacaoAssistidaPontoFacil {
        val pendenciasAtualizadas = dia.pendencias.map { pendencia ->
            if (pendencia.id != decisao.pendenciaId) pendencia
            else pendencia.copy(
                status = statusPorDecisao(decisao),
                decisao = decisao,
            )
        }
        val decisoesAtualizadas = dia.decisoes
            .filterNot { it.pendenciaId == decisao.pendenciaId } + decisao

        return recalcularDia(
            dia.copy(
                pendencias = pendenciasAtualizadas,
                decisoes = decisoesAtualizadas,
            ),
            estrategia = estrategia,
        )
    }

    fun recalcularDia(
        dia: DiaImportacaoAssistidaPontoFacil,
        estrategia: EstrategiaConflitoPonto,
    ): DiaImportacaoAssistidaPontoFacil {
        val batidasExistentes =
            dia.pontosExistentesApp.sortedBy { it.dataHora }.map { it.horaConsiderada }
        val duplicatasExatas = if (estrategia == EstrategiaConflitoPonto.MANTER_ADICIONANDO) {
            dia.batidasArquivoDetalhadas.filter { batida ->
                dia.pontosExistentesApp.any {
                    it.dataHora == dia.data.atTime(batida.hora) || (batida.nsr != null && batida.nsr == it.nsr)
                }
            }
        } else {
            emptyList()
        }

        var batidasDetalhadas = dia.batidasArquivoDetalhadas
        val batidasIgnoradas = mutableListOf<LocalTime>()
        val ausenciasParaCriar = mutableListOf<AusenciaResolvidaPontoFacil>()
        val anotacoesParaCriar = mutableListOf<AnotacaoResolvidaPontoFacil>()
        val eventosBancoParaCriar = mutableListOf<EventoBancoHorasResolvidoPontoFacil>()
        var manterDadosAtuais = false
        var substituirDadosDoDia = estrategia == EstrategiaConflitoPonto.SOBRESCREVER_DIA

        if (estrategia == EstrategiaConflitoPonto.MANTER_ADICIONANDO) {
            batidasIgnoradas += duplicatasExatas.map { it.hora }
            batidasDetalhadas = batidasDetalhadas.filterNot { batida ->
                duplicatasExatas.any { it.hora == batida.hora && it.nsr == batida.nsr }
            }
        }

        dia.eventosArquivo.mapNotNull { eventoParaAusenciaSegura(it, dia.data) }
            .forEach { ausenciaSegura ->
                val conflito = dia.ausenciasExistentesApp.any { existente ->
                    existente.ativo && !existente.dataInicio.isAfter(ausenciaSegura.dataFim) && !existente.dataFim.isBefore(
                        ausenciaSegura.dataInicio
                    )
                }
                if (!conflito || substituirDadosDoDia) {
                    ausenciasParaCriar += ausenciaSegura
                }
            }

        dia.pendencias.mapNotNull { it.decisao }.forEach { decisao ->
            when (decisao) {
                is DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado -> {
                    anotacoesParaCriar += AnotacaoResolvidaPontoFacil(
                        data = dia.data,
                        tipo = TipoAnotacaoImportacaoPontoFacil.BANCO_HORAS_ZERADO,
                        titulo = "Banco de horas zerado",
                        descricao = decisao.observacao,
                    )
                    eventosBancoParaCriar += EventoBancoHorasResolvidoPontoFacil(
                        data = dia.data,
                        tipoEvento = TipoEventoBancoHoras.IMPORTACAO,
                        deltaMinutos = 0,
                        motivo = "Banco de horas zerado informado na importação",
                        observacao = decisao.observacao,
                    )
                }

                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> {
                    val horaInicioFinal = decisao.horaInicio ?: run {
                        val todas = if (substituirDadosDoDia) {
                            batidasDetalhadas.map { it.hora }
                        } else {
                            (batidasDetalhadas.map { it.hora } + batidasExistentes).distinct()
                        }.sorted()
                        if (todas.size % 2 == 0) todas.lastOrNull() else todas.dropLast(1)
                            .lastOrNull()
                    }
                    ausenciasParaCriar += AusenciaResolvidaPontoFacil(
                        tipoAusencia = decisao.tipoAusencia,
                        dataInicio = decisao.dataInicio,
                        dataFim = decisao.dataFim,
                        horaInicio = horaInicioFinal,
                        horaFim = decisao.horaFim,
                        duracaoMinutos = decisao.duracaoMinutos,
                        observacao = decisao.observacao,
                    )
                }

                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> {
                    eventosBancoParaCriar += EventoBancoHorasResolvidoPontoFacil(
                        data = decisao.data,
                        tipoEvento = TipoEventoBancoHoras.AJUSTE_MANUAL,
                        deltaMinutos = decisao.minutos,
                        motivo = "Ajuste manual do Ponto Fácil",
                        observacao = decisao.observacao,
                    )
                }

                is DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao -> {
                    anotacoesParaCriar += AnotacaoResolvidaPontoFacil(
                        data = dia.data,
                        tipo = TipoAnotacaoImportacaoPontoFacil.AJUSTE_MANUAL_INFORMATIVO,
                        titulo = "Ajuste manual",
                        descricao = decisao.observacao,
                    )
                }

                is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto -> {
                    batidasDetalhadas = (batidasDetalhadas + PontoFacilBatida(
                        hora = decisao.horarioNovoPonto,
                        nsr = null,
                        latitude = null,
                        longitude = null,
                        isEntrada = batidasDetalhadas.size % 2 == 0,
                    )).sortedBy { it.hora }
                }

                is DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida -> {
                    val alvo = if (decisao.removerUltimaBatida) {
                        batidasDetalhadas.maxByOrNull { it.hora }
                    } else {
                        batidasDetalhadas.firstOrNull { it.hora == decisao.horarioRemovido }
                    }
                    if (alvo != null) {
                        batidasDetalhadas = batidasDetalhadas - alvo
                        batidasIgnoradas += alvo.hora
                    }
                }

                is DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar -> {
                    batidasIgnoradas += batidasDetalhadas.map { it.hora }
                    batidasDetalhadas = emptyList()
                }

                is DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp -> {
                    manterDadosAtuais = true
                    batidasIgnoradas += batidasDetalhadas.map { it.hora }
                    batidasDetalhadas = emptyList()
                }

                is DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo -> {
                    substituirDadosDoDia = true
                }

                is DecisaoPendenciaPontoFacil.IgnorarBancoZerado,
                is DecisaoPendenciaPontoFacil.IgnorarAjusteManual,
                is DecisaoPendenciaPontoFacil.IgnorarPendencia -> Unit
            }
        }

        val possuiBloqueioAbertoDeBatidas = dia.pendencias.any {
            it.status == StatusPendenciaImportacaoAssistida.ABERTA &&
                    it.tipo in setOf(
                TipoPendenciaImportacaoAssistida.BATIDA_IMPAR,
                TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL,
                TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE,
            )
        }

        val previa = PreviaResultadoDiaImportacaoPontoFacil(
            batidasParaImportar = if (possuiBloqueioAbertoDeBatidas || manterDadosAtuais) emptyList() else batidasDetalhadas.map { it.hora }
                .sorted(),
            batidasDetalhadasParaImportar = if (possuiBloqueioAbertoDeBatidas || manterDadosAtuais) emptyList() else batidasDetalhadas.sortedBy { it.hora },
            batidasIgnoradas = batidasIgnoradas.sorted(),
            ausenciasParaCriar = ausenciasParaCriar.distinct(),
            anotacoesParaCriar = anotacoesParaCriar.distinct(),
            eventosBancoParaCriar = eventosBancoParaCriar.distinct(),
            manterDadosAtuaisDoApp = manterDadosAtuais,
            substituirDadosDoDia = substituirDadosDoDia,
        )

        val status = when {
            dia.pendencias.any { it.status == StatusPendenciaImportacaoAssistida.ABERTA } -> StatusDiaImportacaoAssistida.COM_PENDENCIA
            previa.batidasParaImportar.isEmpty() &&
                    previa.ausenciasParaCriar.isEmpty() &&
                    previa.anotacoesParaCriar.isEmpty() &&
                    previa.eventosBancoParaCriar.isEmpty() -> StatusDiaImportacaoAssistida.IGNORADO_PELO_USUARIO

            dia.decisoes.isNotEmpty() -> StatusDiaImportacaoAssistida.PRONTO_PARA_IMPORTAR
            else -> StatusDiaImportacaoAssistida.PRONTO_AUTOMATICO
        }

        return dia.copy(
            status = status,
            previa = previa,
        )
    }

    fun gerarAuditoria(
        sessaoId: String,
        dia: DiaImportacaoAssistidaPontoFacil,
    ): List<AuditoriaDecisaoImportacaoPontoFacil> =
        dia.pendencias.mapNotNull { pendencia ->
            val decisao = pendencia.decisao ?: return@mapNotNull null
            AuditoriaDecisaoImportacaoPontoFacil(
                sessaoId = sessaoId,
                data = dia.data,
                pendenciaId = pendencia.id,
                tipoPendencia = pendencia.tipo,
                acao = decisao::class.simpleName.orEmpty(),
                valorOriginal = pendencia.detalheOriginal ?: pendencia.descricao,
                valorAplicado = resumoDaDecisao(decisao),
                observacao = observacaoDaDecisao(decisao),
                criadoEm = decisao.tomadaEm,
            )
        }

    fun inferirMinutosAjuste(texto: String, minutosSugeridos: Long?): Int {
        val base = (minutosSugeridos ?: extrairMinutosDoTexto(texto) ?: 0L).toInt()
        val sinal = inferirSinalSaldo(texto) ?: 1
        return base * sinal
    }

    fun inferirSinalSaldo(texto: String): Int? {
        // Palavras procuradas no texto do extrato (comparação), não frase para a pessoa.
        val normalized = texto.lowercase()
        val positivos =
            listOf(textoTecnico("crédito"), "credito", "abono", "extra", "somar", "adicionar", "favor")
        val negativos =
            listOf(textoTecnico("débito"), "debito", "desconto", "atraso", "falta", "descontar", "retirar")
        return when {
            positivos.any { normalized.contains(it) } && !negativos.any { normalized.contains(it) } -> 1
            negativos.any { normalized.contains(it) } && !positivos.any { normalized.contains(it) } -> -1
            else -> null
        }
    }

    fun parseGeradoEm(value: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(value) }.getOrNull()

    fun toPendenciaLegada(tipo: TipoPendenciaImportacaoAssistida): TipoPendenciaImportacao =
        when (tipo) {
            TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> TipoPendenciaImportacao.BANCO_ZERADO
            TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> TipoPendenciaImportacao.AJUSTE_MANUAL
            TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> TipoPendenciaImportacao.BATIDA_IMPAR
            TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL -> TipoPendenciaImportacao.DUPLICATA_PROXIMA
            TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE,
            TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> TipoPendenciaImportacao.EVENTO_DESCONHECIDO
        }

    fun isAusenciaImportadaDoPontoFacil(ausencia: Ausencia): Boolean {
        val observacao = ausencia.observacao.orEmpty()
        val descricao = ausencia.descricao.orEmpty()
        return observacao.contains("Ponto Fácil", ignoreCase = true) ||
                descricao.contains("Ponto Fácil", ignoreCase = true) ||
                observacao.contains("(Importado do Ponto Fácil)", ignoreCase = true)
    }

    private fun statusPorDecisao(decisao: DecisaoPendenciaPontoFacil): StatusPendenciaImportacaoAssistida =
        when (decisao) {
            is DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado,
            is DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao -> StatusPendenciaImportacaoAssistida.APROVADA_COM_ANOTACAO

            is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> StatusPendenciaImportacaoAssistida.CONVERTIDA_EM_AUSENCIA
            is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto,
            is DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida,
            is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> StatusPendenciaImportacaoAssistida.AJUSTADA_COM_BATIDA_MANUAL

            is DecisaoPendenciaPontoFacil.IgnorarBancoZerado,
            is DecisaoPendenciaPontoFacil.IgnorarAjusteManual,
            is DecisaoPendenciaPontoFacil.IgnorarPendencia,
            is DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar -> StatusPendenciaImportacaoAssistida.IGNORADA

            is DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp,
            is DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo -> StatusPendenciaImportacaoAssistida.RESOLVIDA
        }

    private fun resumoDaDecisao(decisao: DecisaoPendenciaPontoFacil): String =
        when (decisao) {
            is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia ->
                "${decisao.tipoAusencia.descricao} ${decisao.dataInicio} ${decisao.duracaoMinutos ?: ""}".trim()

            is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco ->
                "${decisao.minutos}min"

            is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto ->
                "Adicionar ${decisao.horarioNovoPonto}"

            is DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida ->
                "Remover ${decisao.horarioRemovido}"

            else -> decisao::class.simpleName.orEmpty()
        }

    private fun observacaoDaDecisao(decisao: DecisaoPendenciaPontoFacil): String? =
        when (decisao) {
            is DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado -> decisao.observacao
            is DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao -> decisao.observacao
            is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.observacao
            is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> decisao.observacao
            is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto -> decisao.observacao
            is DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida -> decisao.observacao
            is DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo -> decisao.observacao
            is DecisaoPendenciaPontoFacil.IgnorarAjusteManual -> decisao.motivo
            is DecisaoPendenciaPontoFacil.IgnorarBancoZerado -> decisao.motivo
            is DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar -> decisao.motivo
            is DecisaoPendenciaPontoFacil.IgnorarPendencia -> decisao.motivo
            is DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp -> decisao.motivo
        }

    private fun extrairMinutosDoTexto(texto: String): Long? {
        val regexHoras = Regex("""(\d{1,2})h(?:(\d{1,2}))?""")
        val matchHoras = regexHoras.find(texto.lowercase())
        if (matchHoras != null) {
            val horas = matchHoras.groupValues[1].toLongOrNull() ?: 0L
            val minutos = matchHoras.groupValues[2].toLongOrNull() ?: 0L
            return horas * 60 + minutos
        }
        val regexPadrao = Regex("""(\d{1,2}):(\d{2})""")
        val matchPadrao = regexPadrao.find(texto)
        if (matchPadrao != null) {
            val horas = matchPadrao.groupValues[1].toLongOrNull() ?: 0L
            val minutos = matchPadrao.groupValues[2].toLongOrNull() ?: 0L
            return horas * 60 + minutos
        }
        return null
    }

    private fun eventoParaAusenciaSegura(evento: EventoEspecialPF): AusenciaResolvidaPontoFacil? =
        when (evento) {
            is EventoEspecialPF.FeriadoOficial -> AusenciaResolvidaPontoFacil(
                tipoAusencia = TipoAusencia.Feriado.Oficial,
                dataInicio = LocalDate.MIN,
                dataFim = LocalDate.MIN,
                observacao = evento.nome ?: "Feriado importado do Ponto Fácil",
            )

            is EventoEspecialPF.FeriadoDiaPonte -> AusenciaResolvidaPontoFacil(
                tipoAusencia = TipoAusencia.Feriado.DiaPonte,
                dataInicio = LocalDate.MIN,
                dataFim = LocalDate.MIN,
                observacao = evento.nome ?: "Dia ponte importado do Ponto Fácil",
            )

            is EventoEspecialPF.FeriadoSemana -> AusenciaResolvidaPontoFacil(
                tipoAusencia = TipoAusencia.Feriado.Oficial,
                dataInicio = LocalDate.MIN,
                dataFim = LocalDate.MIN,
                observacao = evento.nome ?: "Feriado importado do Ponto Fácil",
            )

            is EventoEspecialPF.Ferias -> AusenciaResolvidaPontoFacil(
                tipoAusencia = TipoAusencia.Ferias,
                dataInicio = LocalDate.MIN,
                dataFim = LocalDate.MIN,
                observacao = "Férias importadas do Ponto Fácil",
            )

            is EventoEspecialPF.DayOff -> AusenciaResolvidaPontoFacil(
                tipoAusencia = TipoAusencia.DayOff,
                dataInicio = LocalDate.MIN,
                dataFim = LocalDate.MIN,
                observacao = evento.obs ?: "Day off importado do Ponto Fácil",
            )

            is EventoEspecialPF.FolgaCompensacao -> AusenciaResolvidaPontoFacil(
                tipoAusencia = TipoAusencia.CompensacaoBanco,
                dataInicio = LocalDate.MIN,
                dataFim = LocalDate.MIN,
                observacao = evento.obs ?: "Compensação importada do Ponto Fácil",
            )

            is EventoEspecialPF.FaltaSemAbono -> AusenciaResolvidaPontoFacil(
                tipoAusencia = TipoAusencia.Falta.Injustificada,
                dataInicio = LocalDate.MIN,
                dataFim = LocalDate.MIN,
                observacao = evento.obs ?: "Falta sem abono importada do Ponto Fácil",
            )

            else -> null
        }

    private fun deduplicarEventosDoDia(dia: PontoFacilDia): List<EventoEspecialPF> =
        (listOfNotNull(dia.eventoEspecial) + dia.eventosAdicionais).distinctBy { evento ->
            when (evento) {
                is EventoEspecialPF.AjusteManual -> "AJUSTE:${
                    evento.descricao.lowercase().trim()
                }:${evento.duracaoMinutos}"

                is EventoEspecialPF.BancoZerado -> "BANCO_ZERADO"
                is EventoEspecialPF.DayOff -> "DAY_OFF:${evento.obs.orEmpty().lowercase().trim()}"
                is EventoEspecialPF.Desconhecido -> "DESCONHECIDO:${
                    evento.textoOriginal.lowercase().trim()
                }:${evento.duracaoMinutos}"

                is EventoEspecialPF.FaltaSemAbono -> "FALTA:${
                    evento.obs.orEmpty().lowercase().trim()
                }"

                is EventoEspecialPF.FeriadoDiaPonte -> "FERIADO_PONTE:${
                    evento.nome.orEmpty().lowercase().trim()
                }"

                is EventoEspecialPF.FeriadoOficial -> "FERIADO_OFICIAL:${
                    evento.nome.orEmpty().lowercase().trim()
                }"

                is EventoEspecialPF.FeriadoSemana -> "FERIADO_SEMANA:${
                    evento.nome.orEmpty().lowercase().trim()
                }"

                is EventoEspecialPF.Ferias -> "FERIAS:${evento.contaComoTrabalhado}"
                is EventoEspecialPF.FolgaCompensacao -> "FOLGA:${
                    evento.obs.orEmpty().lowercase().trim()
                }"
            }
        }

    fun toAusencia(ausencia: AusenciaResolvidaPontoFacil, empregoId: Long): Ausencia =
        when (ausencia.tipoAusencia) {
            TipoAusencia.Declaracao -> Ausencia.criarDeclaracao(
                empregoId = empregoId,
                data = ausencia.dataInicio,
                horaInicio = ausencia.horaInicio ?: LocalTime.MIDNIGHT,
                duracaoDeclaracaoMinutos = (ausencia.duracaoMinutos ?: 0).toInt(),
                duracaoAbonoMinutos = (ausencia.duracaoMinutos ?: 0).toInt(),
                motivo = ausencia.observacao,
            )

            TipoAusencia.Atestado -> Ausencia.criarAtestado(
                empregoId = empregoId,
                dataInicio = ausencia.dataInicio,
                dataFim = ausencia.dataFim,
                motivo = ausencia.observacao,
            )

            TipoAusencia.Falta.Justificada -> Ausencia.criarFaltaJustificada(
                empregoId = empregoId,
                dataInicio = ausencia.dataInicio,
                dataFim = ausencia.dataFim,
                motivo = ausencia.observacao,
            )

            TipoAusencia.Falta.Injustificada -> Ausencia.criarFaltaInjustificada(
                empregoId = empregoId,
                dataInicio = ausencia.dataInicio,
                dataFim = ausencia.dataFim,
                observacao = ausencia.observacao,
            )

            else -> Ausencia(
                empregoId = empregoId,
                tipo = ausencia.tipoAusencia,
                dataInicio = ausencia.dataInicio,
                dataFim = ausencia.dataFim,
                descricao = ausencia.tipoAusencia.descricao,
                observacao = ausencia.observacao,
                horaInicio = ausencia.horaInicio,
                duracaoDeclaracaoMinutos = ausencia.duracaoMinutos?.toInt(),
                duracaoAbonoMinutos = ausencia.duracaoMinutos?.toInt(),
            )
        }

    private fun eventoParaAusenciaSegura(
        evento: EventoEspecialPF,
        data: LocalDate
    ): AusenciaResolvidaPontoFacil? =
        eventoParaAusenciaSegura(evento)?.copy(dataInicio = data, dataFim = data)
}
