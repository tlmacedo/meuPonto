// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

/**
 * Exporta relatório para CSV com dados auditáveis.
 *
 * Mantém duas entradas para compatibilidade:
 * - RelatorioMensal: usado pela tela nova de Relatórios V2.
 * - ResumoPeriodo: usado por fluxos existentes, como HistoryViewModel.
 *
 * Regra contábil:
 * tempo considerado total = tempo real trabalhado + tempo abonado.
 */
class ExportarRelatorioCsvUseCase @Inject constructor() {

    private companion object {
        /*
         * O BOM UTF-8 melhora a compatibilidade com Excel/Sheets ao abrir o CSV
         * diretamente, preservando acentos em textos como "Sábado" e "Ocorrência".
         */
        private const val UTF8_BOM = "\uFEFF"
    }

    private val localePtBR = Locale.forLanguageTag("pt-BR")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localePtBR)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", localePtBR)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", localePtBR)

    operator fun invoke(relatorio: GerarRelatorioMensalUseCase.RelatorioMensal): String {
        val sb = StringBuilder(UTF8_BOM)

        sb.append("Relatório;${escapar(relatorio.tituloRelatorio)}\n")
        sb.append("Tipo;${relatorio.tipoRelatorio.name}\n")
        sb.append(
            "Período;${relatorio.dataInicio.format(dateFormatter)} a ${
                relatorio.dataFim.format(
                    dateFormatter
                )
            }\n"
        )
        appendMetadadosPadrao(sb)
        sb.append("\n")

        appendCabecalho(sb)

        var saldoBanco = relatorio.saldoInicialBancoMinutos

        relatorio.dias.forEach { dia ->
            saldoBanco += dia.saldoDiaMinutos
            sb.append(formatarLinha(dia, saldoBanco))
            sb.append("\n")
        }

        sb.append("\n")
        appendTotais(
            sb = sb,
            totalEsperadoFormatado = relatorio.totalEsperadoFormatado,
            totalTrabalhadoFormatado = relatorio.totalTrabalhadoFormatado,
            totalAbonadoFormatado = relatorio.totalAbonadoFormatado,
            totalConsideradoFormatado = relatorio.totalConsideradoFormatado,
            saldoPeriodoFormatado = relatorio.saldoFormatado,
            saldoBancoFinalFormatado = saldoBanco.minutosParaSaldoFormatado()
        )

        return sb.toString()
    }

    /**
     * Sobrecarga mantida para telas antigas que ainda trabalham com ResumoPeriodo.
     *
     * Isso evita quebrar HistoryViewModel enquanto a migração completa dos relatórios
     * não for concluída.
     */
    operator fun invoke(resumo: GerarResumoPeriodoUseCase.ResumoPeriodo): String {
        val sb = StringBuilder(UTF8_BOM)

        sb.append("Relatório;Resumo do Período\n")
        sb.append("Tipo;PERIODO\n")
        sb.append(
            "Período;${resumo.dataInicio.format(dateFormatter)} a ${
                resumo.dataFim.format(
                    dateFormatter
                )
            }\n"
        )
        appendMetadadosPadrao(sb)
        sb.append("\n")

        appendCabecalho(sb)

        var saldoBanco = 0

        resumo.resumos.forEach { dia ->
            saldoBanco += dia.saldoDiaMinutos
            sb.append(formatarLinha(dia, saldoBanco))
            sb.append("\n")
        }

        val totalConsiderado = resumo.totalTrabalhadoMinutos + resumo.totalAbonadoMinutos

        sb.append("\n")
        appendTotais(
            sb = sb,
            totalEsperadoFormatado = resumo.totalEsperadoMinutos.minutosParaHoraMinuto(),
            totalTrabalhadoFormatado = resumo.totalTrabalhadoMinutos.minutosParaHoraMinuto(),
            totalAbonadoFormatado = resumo.totalAbonadoMinutos.minutosParaHoraMinuto(),
            totalConsideradoFormatado = totalConsiderado.minutosParaHoraMinuto(),
            saldoPeriodoFormatado = resumo.saldoPeriodoMinutos.minutosParaSaldoFormatado(),
            saldoBancoFinalFormatado = saldoBanco.minutosParaSaldoFormatado()
        )

        return sb.toString()
    }

    private fun appendMetadadosPadrao(sb: StringBuilder) {
        sb.append("Gerado em;${LocalDateTime.now().format(dateTimeFormatter)}\n")
        sb.append("Codificação;UTF-8\n")
        sb.append("Separador;Ponto e vírgula (;)\n")
    }

    private fun appendCabecalho(sb: StringBuilder) {
        sb.append("Data;Dia da semana;Pontos reais;Pontos considerados;Jornada;Trabalhado real;Abonado;Considerado total;Saldo do dia;Saldo banco;Ocorrência\n")
    }

    private fun appendTotais(
        sb: StringBuilder,
        totalEsperadoFormatado: String,
        totalTrabalhadoFormatado: String,
        totalAbonadoFormatado: String,
        totalConsideradoFormatado: String,
        saldoPeriodoFormatado: String,
        saldoBancoFinalFormatado: String
    ) {
        sb.append("TOTAL;;;;")
        sb.append(totalEsperadoFormatado)
        sb.append(";")
        sb.append(totalTrabalhadoFormatado)
        sb.append(";")
        sb.append(totalAbonadoFormatado)
        sb.append(";")
        sb.append(totalConsideradoFormatado)
        sb.append(";")
        sb.append(saldoPeriodoFormatado)
        sb.append(";")
        sb.append(saldoBancoFinalFormatado)
        sb.append(";\n")
    }

    private fun formatarLinha(
        dia: ResumoDiaCompleto,
        saldoBancoMinutos: Int
    ): String {
        val data = dia.data.format(dateFormatter)
        val diaSemana = formatarDiaSemana(dia)
        val pontosReais = formatarPontosReais(dia)
        val pontosConsiderados = formatarPontosConsideradosSeDiferentes(dia)
        val jornada = dia.cargaHorariaEfetivaMinutos.minutosParaHoraMinuto()
        val trabalhado = dia.horasTrabalhadasMinutos.minutosParaHoraMinuto()
        val abonado = dia.tempoAbonadoMinutos.minutosParaHoraMinuto()
        val consideradoTotal = dia.totalComputadoMinutos.minutosParaHoraMinuto()
        val saldo = dia.saldoDiaMinutos.minutosParaSaldoFormatado()
        val saldoBanco = saldoBancoMinutos.minutosParaSaldoFormatado()
        val ocorrencia = if (dia.isSemRegistroPassadoEmDiaUtil) {
            TEXTO_SEM_REGISTRO
        } else {
            dia.descricaoDiaEspecial ?: ""
        }

        return listOf(
            data,
            diaSemana,
            pontosReais,
            pontosConsiderados,
            jornada,
            trabalhado,
            abonado,
            consideradoTotal,
            saldo,
            saldoBanco,
            ocorrencia
        ).joinToString(";") { escapar(it) }
    }

    private fun formatarDiaSemana(dia: ResumoDiaCompleto): String =
        dia.data.dayOfWeek
            .getDisplayName(TextStyle.FULL, localePtBR)
            .replaceFirstChar { it.uppercase(localePtBR) }

    private fun formatarPontosReais(dia: ResumoDiaCompleto): String =
        dia.pontos
            .sortedBy { it.dataHora }
            .joinToString(" ") { ponto ->
                ponto.dataHora.toLocalTime().format(timeFormatter)
            }

    private fun formatarPontosConsideradosSeDiferentes(dia: ResumoDiaCompleto): String {
        val existeDiferenca = dia.pontos.any { ponto ->
            ponto.dataHora.toLocalTime() != ponto.horaConsiderada
        }

        if (!existeDiferenca) return ""

        return dia.pontos
            .sortedBy { it.dataHoraEfetiva }
            .joinToString(" ") { ponto ->
                ponto.horaConsiderada.format(timeFormatter)
            }
    }

    private fun escapar(valor: String): String {
        val precisaEscapar = valor.contains(";") || valor.contains("\"") || valor.contains("\n")
        if (!precisaEscapar) return valor

        return "\"" + valor.replace("\"", "\"\"") + "\""
    }
}

/** Texto de ocorrência/motivo para dia útil passado sem ponto e sem ausência (saldo neutro, 0h). */
internal const val TEXTO_SEM_REGISTRO = "Sem registro"
