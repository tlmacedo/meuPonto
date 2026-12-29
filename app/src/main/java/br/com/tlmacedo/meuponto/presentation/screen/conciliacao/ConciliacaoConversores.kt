package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DecisaoConciliacao
import java.time.LocalDate
import java.time.LocalDateTime
import br.com.tlmacedo.meuponto.R
import android.content.res.Resources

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
    agora: LocalDateTime,
    recursos: Resources
): ConversaoExtrato {
    val eventos = mutableListOf<ExtratoOficialEvento>()
    formularios.forEachIndexed { i, f ->
        val n = i + 1
        // Linha sem crédito, débito nem saldo não diz nada: recusada em vez de virar um evento 0/0 que pareceria registrado.
        if (f.credito.isBlank() && f.debito.isBlank() && f.saldoOficial.isBlank()) {
            return ConversaoExtrato.Invalido(recursos.getString(R.string.conc_evento_sem_valor, n))
        }
        val credito = TextoMinutos.analisar(f.credito.ifBlank { "0:00" })
        val debito = TextoMinutos.analisar(f.debito.ifBlank { "0:00" })
        val saldo = if (f.saldoOficial.isBlank()) null else TextoMinutos.analisar(f.saldoOficial, permitirNegativo = true)
        val problema = when {
            credito == null -> recursos.getString(R.string.conc_evento_credito_invalido, n)
            debito == null -> recursos.getString(R.string.conc_evento_debito_invalido, n)
            credito > TextoMinutos.TETO_EVENTO_MIN -> recursos.getString(R.string.conc_evento_credito_teto, n)
            debito > TextoMinutos.TETO_EVENTO_MIN -> recursos.getString(R.string.conc_evento_debito_teto, n)
            f.saldoOficial.isNotBlank() && saldo == null -> recursos.getString(R.string.conc_evento_saldo_invalido, n)
            f.status.isBlank() -> recursos.getString(R.string.conc_evento_sem_status, n)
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
internal fun converterDecisoes(formularios: List<DecisaoForm>, recursos: Resources): ConversaoDecisoes {
    val decisoes = mutableListOf<DecisaoConciliacao>()
    formularios.forEachIndexed { i, f ->
        val n = i + 1
        val minutos = TextoMinutos.analisar(f.minutos)
            ?: return ConversaoDecisoes.Invalida(recursos.getString(R.string.conc_decisao_sem_minutos, n))
        try {
            decisoes += DecisaoConciliacao(
                categoria = f.categoria, tipo = f.tipo, minutos = minutos,
                justificativa = f.justificativa.trim(), competencia = f.competencia.trim().ifBlank { null }
            )
        } catch (e: IllegalArgumentException) {
            val motivo = e.message ?: recursos.getString(R.string.conc_dados_invalidos)
            return ConversaoDecisoes.Invalida(recursos.getString(R.string.conc_decisao_erro, n, motivo))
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

/**
 * Texto do erro da lista, sempre com a próxima ação. Movimento de versão futura (backup de um app mais novo)
 * não some com "tentar de novo": pede para atualizar o app. Os demais são pontuais e podem se resolver.
 */
internal fun mensagemDaListaComAcao(e: Throwable, recursos: Resources, textos: Textos): String {
    val base = textos.deFalha(e) ?: recursos.getString(R.string.conc_erro_lista)
    val versaoFutura = e is MovimentoConciliacaoDesconhecidoException || e.cause is MovimentoConciliacaoDesconhecidoException
    val acao = if (versaoFutura) R.string.conc_atualize_app else R.string.conc_acao_lista
    return "$base " + recursos.getString(acao)
}

/** O usuário precisa saber o que de fato aconteceu: reverteu, reverteu sem ajuste ou já estava revertido. */
internal fun mensagemDaReversao(resultado: ResultadoReversao, recursos: Resources): String = recursos.getString(
    when (resultado) {
        ResultadoReversao.REVERTIDO -> R.string.conc_revertida
        ResultadoReversao.REVERTIDO_SEM_AJUSTE -> R.string.conc_revertida_sem_ajuste
        ResultadoReversao.JA_REVERTIDO -> R.string.conc_ja_revertido
        // Já vira falha no caso de uso; este ramo só existe para o `when` ser exaustivo.
        ResultadoReversao.NAO_ENCONTRADO -> R.string.conc_movimento_nao_encontrado
    }
)
