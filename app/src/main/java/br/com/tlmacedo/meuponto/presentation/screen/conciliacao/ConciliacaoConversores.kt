package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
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
