package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DecisaoConciliacao
import java.time.LocalDate
import java.time.LocalDateTime

/** Resultado de converter as linhas digitadas do extrato em eventos de domínio. */
internal sealed interface ConversaoExtrato {
    data class Valido(val eventos: List<ExtratoOficialEvento>) : ConversaoExtrato
    data class Invalido(val mensagem: String) : ConversaoExtrato
}

/**
 * Valida e converte as linhas do extrato (texto HH:mm) em eventos; a primeira falha vira mensagem em pt-BR
 * dizendo qual evento é. Teto de 24:00 por crédito/débito; o saldo oficial acumula e não tem teto.
 */
internal fun converterEventosDoExtrato(
    formularios: List<EventoExtratoForm>,
    empregoId: Long,
    data: LocalDate,
    agora: LocalDateTime
): ConversaoExtrato {
    val eventos = mutableListOf<ExtratoOficialEvento>()
    formularios.forEachIndexed { i, f ->
        val n = i + 1
        // Linha sem crédito, débito nem saldo não diz nada: recusada em vez de virar um evento 0/0 que pareceria registrado.
        if (f.credito.isBlank() && f.debito.isBlank() && f.saldoOficial.isBlank()) {
            return ConversaoExtrato.Invalido("Evento $n: informe crédito, débito ou saldo oficial.")
        }
        val credito = TextoMinutos.analisar(f.credito.ifBlank { "0:00" })
        val debito = TextoMinutos.analisar(f.debito.ifBlank { "0:00" })
        val saldo = if (f.saldoOficial.isBlank()) null else TextoMinutos.analisar(f.saldoOficial, permitirNegativo = true)
        val problema = when {
            credito == null -> "Evento $n do extrato: crédito inválido; use o formato HH:mm."
            debito == null -> "Evento $n do extrato: débito inválido; use o formato HH:mm."
            credito > TextoMinutos.TETO_EVENTO_MIN -> "Evento $n do extrato: o crédito passa de 24:00; confira o valor digitado."
            debito > TextoMinutos.TETO_EVENTO_MIN -> "Evento $n do extrato: o débito passa de 24:00; confira o valor digitado."
            f.saldoOficial.isNotBlank() && saldo == null -> "Evento $n do extrato: saldo oficial inválido; use HH:mm (aceita sinal de menos)."
            f.status.isBlank() -> "Evento $n do extrato: informe o status."
            else -> null
        }
        if (problema != null) return ConversaoExtrato.Invalido(problema)
        eventos += ExtratoOficialEvento(
            empregoId = empregoId, data = data, codigoEvento = f.codigo.trim(), descricao = f.descricao.trim(),
            minutosCredito = credito!!, minutosDebito = debito!!, saldoOficialMin = saldo,
            statusOficial = f.status.trim(), criadoEm = agora
        )
    }
    return ConversaoExtrato.Valido(eventos)
}

/** Resultado de converter as linhas de decisão digitadas em decisões de domínio. */
internal sealed interface ConversaoDecisoes {
    data class Valida(val decisoes: List<DecisaoConciliacao>) : ConversaoDecisoes
    data class Invalida(val mensagem: String) : ConversaoDecisoes
}

/**
 * Converte as linhas de decisão em decisões de domínio. Os minutos de uma decisão são sempre positivos
 * (o sinal vem do tipo), então "-01:00" é recusado; a validação do domínio (que já fala em pt-BR) vira a
 * mensagem, apenas dizendo qual decisão é.
 */
internal fun converterDecisoes(formularios: List<DecisaoForm>): ConversaoDecisoes {
    val decisoes = mutableListOf<DecisaoConciliacao>()
    formularios.forEachIndexed { i, f ->
        val n = i + 1
        val minutos = TextoMinutos.analisar(f.minutos)
            ?: return ConversaoDecisoes.Invalida("Decisão $n: informe os minutos no formato HH:mm.")
        try {
            decisoes += DecisaoConciliacao(
                categoria = f.categoria, tipo = f.tipo, minutos = minutos,
                justificativa = f.justificativa.trim(), competencia = f.competencia.trim().ifBlank { null }
            )
        } catch (e: IllegalArgumentException) {
            return ConversaoDecisoes.Invalida("Decisão $n: ${e.message ?: "dados inválidos."}")
        }
    }
    return ConversaoDecisoes.Valida(decisoes)
}

/**
 * Duas linhas dizem a mesma decisão? Compara os minutos pelo valor ("1:48" e "01:48" são iguais), não pelo
 * texto, além de categoria, tipo, competência e justificativa (sem espaços nas pontas). Ignora o [DecisaoForm.id].
 */
internal fun DecisaoForm.mesmaDecisaoQue(outra: DecisaoForm): Boolean =
    categoria == outra.categoria && tipo == outra.tipo &&
        TextoMinutos.analisar(minutos).let { it != null && it == TextoMinutos.analisar(outra.minutos) } &&
        competencia.trim() == outra.competencia.trim() && justificativa.trim() == outra.justificativa.trim()

internal const val MSG_LISTA = "Não foi possível listar os dias para conciliação."
internal const val ACAO_LISTA = "Toque em Tentar de novo; se persistir, atualize o app."

/**
 * Texto do erro da lista, sempre com a próxima ação. Movimento de versão futura (backup de um app mais novo)
 * não some com "tentar de novo": pede para atualizar o app. Os demais são pontuais e podem se resolver.
 */
internal fun mensagemDaListaComAcao(e: Throwable): String {
    val base = e.message ?: MSG_LISTA
    val versaoFutura = e is MovimentoConciliacaoDesconhecidoException || e.cause is MovimentoConciliacaoDesconhecidoException
    return "$base " + if (versaoFutura) "Atualize o app para conciliar este mês." else ACAO_LISTA
}

/** O usuário precisa saber o que de fato aconteceu: reverteu, reverteu sem ajuste ou já estava revertido. */
internal fun mensagemDaReversao(resultado: ResultadoReversao): String = when (resultado) {
    ResultadoReversao.REVERTIDO -> "Conciliação revertida."
    ResultadoReversao.REVERTIDO_SEM_AJUSTE ->
        "Conciliação revertida; o ajuste original já não existia e nada foi creditado ou debitado."
    ResultadoReversao.JA_REVERTIDO -> "Esse movimento já estava revertido; nada foi alterado."
    // Já vira falha no caso de uso; este ramo só existe para o `when` ser exaustivo.
    ResultadoReversao.NAO_ENCONTRADO -> "Movimento de conciliação não encontrado."
}
