// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/importacao/SessaoImportacaoAssistidaPontoFacil.kt
package br.com.tlmacedo.meuponto.domain.model.importacao

import br.com.tlmacedo.meuponto.domain.model.EventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

/**
 * Representa uma sessão de importação assistida do Ponto Fácil.
 *
 * Esta estrutura não grava dados no banco por si só.
 * Ela serve para:
 * - organizar os dias do arquivo;
 * - separar dias prontos, ignorados e com pendência;
 * - registrar decisões tomadas pelo usuário;
 * - permitir prévia antes da persistência final;
 * - gerar auditoria da importação.
 */
data class SessaoImportacaoAssistidaPontoFacil(
    val id: String = UUID.randomUUID().toString(),
    val empregoId: Long,
    val appOrigem: String,
    val periodoInicio: LocalDate?,
    val periodoFim: LocalDate?,
    val geradoEm: LocalDateTime?,
    val criadoEm: LocalDateTime = LocalDateTime.now(),
    val estrategia: EstrategiaConflitoPonto,
    val dias: List<DiaImportacaoAssistidaPontoFacil>,
) {
    val totalDias: Int
        get() = dias.size

    val diasProntosAutomaticamente: Int
        get() = dias.count { it.status == StatusDiaImportacaoAssistida.PRONTO_AUTOMATICO }

    val diasComPendencia: Int
        get() = dias.count { it.status == StatusDiaImportacaoAssistida.COM_PENDENCIA }

    val pendenciasAbertas: Int
        get() = dias.sumOf { dia ->
            dia.pendencias.count { it.status == StatusPendenciaImportacaoAssistida.ABERTA }
        }

    val pendenciasResolvidas: Int
        get() = dias.sumOf { dia ->
            dia.pendencias.count { it.status.isFinalizada }
        }

    val podeConcluirImportacao: Boolean
        get() = pendenciasAbertas == 0
}

/**
 * Representa um dia dentro da sessão assistida.
 */
data class DiaImportacaoAssistidaPontoFacil(
    val data: LocalDate,
    val batidasArquivo: List<LocalTime>,
    val batidasArquivoDetalhadas: List<PontoFacilBatida> = emptyList(),
    val eventosArquivo: List<EventoEspecialPF>,
    val pontosExistentesApp: List<Ponto> = emptyList(),
    val ausenciasExistentesApp: List<Ausencia> = emptyList(),
    val eventosBancoExistentesApp: List<EventoBancoHoras> = emptyList(),
    val status: StatusDiaImportacaoAssistida,
    val pendencias: List<PendenciaImportacaoAssistidaPontoFacil> = emptyList(),
    val decisoes: List<DecisaoPendenciaPontoFacil> = emptyList(),
    val previa: PreviaResultadoDiaImportacaoPontoFacil = PreviaResultadoDiaImportacaoPontoFacil(),
) {
    val temPendenciaAberta: Boolean
        get() = pendencias.any { it.status == StatusPendenciaImportacaoAssistida.ABERTA }

    val pendenciasOrdenadas: List<PendenciaImportacaoAssistidaPontoFacil>
        get() = pendencias.sortedWith(
            compareByDescending<PendenciaImportacaoAssistidaPontoFacil> { it.data }
                .thenBy { it.tipo.name }
                .thenBy { it.horarioReferencia ?: LocalTime.MIN }
                .thenBy { it.descricao }
        )
}

/**
 * Pendência resolvível pelo usuário no fluxo assistido.
 */
data class PendenciaImportacaoAssistidaPontoFacil(
    val id: String = UUID.randomUUID().toString(),
    val data: LocalDate,
    val tipo: TipoPendenciaImportacaoAssistida,
    val descricao: String,
    val detalheOriginal: String? = null,
    val horarioReferencia: LocalTime? = null,
    val duracaoSugeridaMinutos: Long? = null,
    val status: StatusPendenciaImportacaoAssistida = StatusPendenciaImportacaoAssistida.ABERTA,
    val decisao: DecisaoPendenciaPontoFacil? = null,
)

/**
 * Prévia do que será aplicado ao dia após decisões do usuário.
 */
data class PreviaResultadoDiaImportacaoPontoFacil(
    val batidasParaImportar: List<LocalTime> = emptyList(),
    val batidasDetalhadasParaImportar: List<PontoFacilBatida> = emptyList(),
    val batidasIgnoradas: List<LocalTime> = emptyList(),
    val ausenciasParaCriar: List<AusenciaResolvidaPontoFacil> = emptyList(),
    val anotacoesParaCriar: List<AnotacaoResolvidaPontoFacil> = emptyList(),
    val eventosBancoParaCriar: List<EventoBancoHorasResolvidoPontoFacil> = emptyList(),
    val manterDadosAtuaisDoApp: Boolean = false,
    val substituirDadosDoDia: Boolean = false,
)

/**
 * Representa uma ausência que será criada a partir da resolução de pendência.
 *
 * Exemplo:
 * - Ajuste manual convertido em declaração.
 * - Ajuste manual convertido em atestado.
 * - Ajuste manual convertido em outra ausência escolhida pelo usuário.
 */
data class AusenciaResolvidaPontoFacil(
    val tipoAusencia: TipoAusencia,
    val dataInicio: LocalDate,
    val dataFim: LocalDate,
    val horaInicio: LocalTime? = null,
    val horaFim: LocalTime? = null,
    val duracaoMinutos: Long? = null,
    val observacao: String,
)

/**
 * Representa uma anotação/evento informativo criado a partir da importação.
 *
 * Exemplo:
 * - Banco de horas zerado aprovado pelo usuário.
 */
data class AnotacaoResolvidaPontoFacil(
    val data: LocalDate,
    val tipo: TipoAnotacaoImportacaoPontoFacil,
    val titulo: String,
    val descricao: String,
)

data class EventoBancoHorasResolvidoPontoFacil(
    val data: LocalDate,
    val tipoEvento: TipoEventoBancoHoras,
    val deltaMinutos: Int,
    val motivo: String,
    val observacao: String? = null,
)

/**
 * Decisão tomada pelo usuário para resolver uma pendência.
 */
sealed interface DecisaoPendenciaPontoFacil {
    val pendenciaId: String
    val tomadaEm: LocalDateTime

    data class AprovarAnotacaoBancoZerado(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val observacao: String = "Banco de horas zerado conforme importação do Ponto Fácil.",
    ) : DecisaoPendenciaPontoFacil

    data class IgnorarBancoZerado(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val motivo: String? = null,
    ) : DecisaoPendenciaPontoFacil

    data class ConverterAjusteManualEmAusencia(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val tipoAusencia: TipoAusencia,
        val dataInicio: LocalDate,
        val dataFim: LocalDate,
        val horaInicio: LocalTime? = null,
        val horaFim: LocalTime? = null,
        val duracaoMinutos: Long? = null,
        val observacao: String,
    ) : DecisaoPendenciaPontoFacil

    data class AprovarAjusteManualComoAnotacao(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val observacao: String = "Ajuste manual identificado no Ponto Fácil.",
    ) : DecisaoPendenciaPontoFacil

    data class ConverterAjusteManualEmSaldoBanco(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val data: LocalDate,
        val minutos: Int,
        val inferenciaAutomatica: Boolean,
        val observacao: String,
    ) : DecisaoPendenciaPontoFacil

    data class IgnorarAjusteManual(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val motivo: String? = null,
    ) : DecisaoPendenciaPontoFacil

    data class CorrigirBatidaImparAdicionandoPonto(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val data: LocalDate,
        val horarioNovoPonto: LocalTime,
        val observacao: String = "Ponto criado manualmente para corrigir batida ímpar da importação Ponto Fácil.",
    ) : DecisaoPendenciaPontoFacil

    data class CorrigirBatidaImparRemovendoBatida(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val data: LocalDate,
        val horarioRemovido: LocalTime,
        val removerUltimaBatida: Boolean = true,
        val observacao: String = "Batida removida da importação para corrigir quantidade ímpar.",
    ) : DecisaoPendenciaPontoFacil

    data class IgnorarDiaComBatidaImpar(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val motivo: String? = null,
    ) : DecisaoPendenciaPontoFacil

    data class ManterDadosAtuaisDoApp(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val motivo: String? = null,
    ) : DecisaoPendenciaPontoFacil

    data class SubstituirDadosDoDiaPeloArquivo(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val observacao: String? = null,
    ) : DecisaoPendenciaPontoFacil

    data class IgnorarPendencia(
        override val pendenciaId: String,
        override val tomadaEm: LocalDateTime = LocalDateTime.now(),
        val motivo: String? = null,
    ) : DecisaoPendenciaPontoFacil
}

/**
 * Auditoria gerada a partir das decisões tomadas na sessão.
 */
data class AuditoriaDecisaoImportacaoPontoFacil(
    val id: String = UUID.randomUUID().toString(),
    val sessaoId: String,
    val data: LocalDate,
    val pendenciaId: String,
    val tipoPendencia: TipoPendenciaImportacaoAssistida,
    val acao: String,
    val valorOriginal: String? = null,
    val valorAplicado: String? = null,
    val observacao: String? = null,
    val criadoEm: LocalDateTime = LocalDateTime.now(),
)

enum class StatusDiaImportacaoAssistida {
    PRONTO_AUTOMATICO,
    COM_PENDENCIA,
    RESOLVIDO_MANUALMENTE,
    IGNORADO_PELO_USUARIO,
    DESCARTADO_POR_REGRA,
    PRONTO_PARA_IMPORTAR,
    IMPORTADO,
    ERRO,
}

enum class StatusPendenciaImportacaoAssistida(
    val isFinalizada: Boolean,
) {
    ABERTA(false),
    RESOLVIDA(true),
    IGNORADA(true),
    APROVADA_COM_ANOTACAO(true),
    CONVERTIDA_EM_AUSENCIA(true),
    AJUSTADA_COM_BATIDA_MANUAL(true),
    DESCARTADA(true),
}

enum class TipoPendenciaImportacaoAssistida {
    BANCO_ZERADO,
    AJUSTE_MANUAL,
    BATIDA_IMPAR,
    DUPLICATA_PROVAVEL,
    CONFLITO_AUSENCIA_EXISTENTE,
    EVENTO_DESCONHECIDO,
}

enum class TipoAnotacaoImportacaoPontoFacil {
    BANCO_HORAS_ZERADO,
    AJUSTE_MANUAL_INFORMATIVO,
    OBSERVACAO_IMPORTACAO,
}
