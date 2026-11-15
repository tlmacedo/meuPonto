package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.DadosCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.TurnoCompartilhamento
import br.com.tlmacedo.meuponto.domain.util.formatarDuracao
import br.com.tlmacedo.meuponto.domain.util.formatarSaldoComSinal
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

/**
 * Monta o texto do dia enviado à chefia/RH (WhatsApp, Teams).
 *
 * Regra: só formata valores já calculados; não recalcula jornada, saldo nem banco. Quem chama
 * entrega os valores visuais do card, para o texto nunca divergir da tela.
 * Dia sem turnos e sem ausência vira cabeçalho + "Sem registros" (nunca texto vazio).
 */
class GerarTextoCompartilhamentoDiaUseCase @Inject constructor() {

    operator fun invoke(dados: DadosCompartilhamentoDia, opcoes: OpcoesCompartilhamentoDia): String {
        val linhas = mutableListOf(cabecalho(dados))

        if (dados.turnos.isEmpty() && dados.descricaoAusencia == null) {
            linhas += "Sem registros"
            return linhas.joinToString("\n")
        }

        dados.descricaoAusencia?.let { linhas += "Dia: $it" }
        if (opcoes.horarios && dados.turnos.isNotEmpty()) {
            linhas += "Horários: " + dados.turnos.joinToString(" | ") { formatarTurno(it) }
            // Almoço/pausa: o tempo REAL e, se a tolerância mudou o valor, o considerado.
            dados.turnos.forEach { turno -> formatarPausa(turno)?.let { linhas += it } }
        }
        // O abono entra junto do trabalhado: é tempo computado que não foi trabalhado.
        if (opcoes.trabalhado && dados.abonadoMinutos > 0) {
            linhas += "Abonado: ${formatarDuracao(dados.abonadoMinutos)}"
        }
        if (opcoes.trabalhado) linhas += "Trabalhado: ${formatarDuracao(dados.trabalhadoMinutos)}"
        if (opcoes.saldoDia) linhas += "Saldo do dia: ${formatarSaldoComSinal(dados.saldoDiaMinutos)}"
        if (opcoes.bancoHoras) linhas += "Banco de horas: ${formatarSaldoComSinal(dados.bancoHorasMinutos)}"
        return linhas.joinToString("\n")
    }

    private fun cabecalho(dados: DadosCompartilhamentoDia): String {
        // "terça-feira" -> "terça": o modelo aprovado usa só o nome curto do dia.
        val diaSemana = dados.data.dayOfWeek
            .getDisplayName(TextStyle.FULL, LOCALE_PT_BR).substringBefore('-')
        val data = dados.data.format(FORMATO_DATA)
        return listOfNotNull(
            dados.nomeUsuario?.takeIf { it.isNotBlank() },
            "Ponto de $data ($diaSemana)",
            dados.nomeEmpresa?.takeIf { it.isNotBlank() }
        ).joinToString(" — ")
    }

    private fun formatarPausa(turno: TurnoCompartilhamento): String? {
        val real = turno.pausaAntesRealMinutos?.takeIf { it > 0 } ?: return null
        val considerada = turno.pausaAntesConsideradaMinutos
        val sufixo = if (considerada != null && considerada != real) " (considerado ${formatarDuracao(considerada)})" else ""
        return "Intervalo: ${formatarDuracao(real)}$sufixo"
    }

    private fun formatarTurno(turno: TurnoCompartilhamento): String {
        val entrada = turno.entrada.format(FORMATO_HORA)
        val saida = turno.saida?.let {
            it.format(FORMATO_HORA) + if (turno.saidaNoDiaSeguinte) " (+1)" else ""
        } ?: "em andamento"
        return "$entrada - $saida"
    }

    private companion object {
        val LOCALE_PT_BR: Locale = Locale("pt", "BR")
        val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
