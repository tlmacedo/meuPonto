// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.texto.texto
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
 *
 * Os textos fixos saem no idioma do app, por [Textos] (C-88). Separador, ordem das colunas, codificação,
 * formato de data e nome técnico do tipo (`PERIODO_RH`, `PERIODO`) não mudam com o idioma.
 */
class ExportarRelatorioCsvUseCase @Inject constructor(private val textos: Textos) {

    private companion object {
        /*
         * O BOM UTF-8 melhora a compatibilidade com Excel/Sheets ao abrir o CSV
         * diretamente, preservando acentos em textos como "Sábado" e "Ocorrência".
         */
        private const val UTF8_BOM = "\uFEFF"

        /** Nome técnico do tipo do resumo de período; como o nome do enum, não é traduzido. */
        private const val TIPO_PERIODO = "PERIODO"
    }

    private val localePtBR = Locale.forLanguageTag("pt-BR")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localePtBR)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", localePtBR)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", localePtBR)

    operator fun invoke(relatorio: GerarRelatorioMensalUseCase.RelatorioMensal): String {
        val sb = StringBuilder(UTF8_BOM)

        appendLinha(sb, TextoRelatorio.CSV_LINHA_RELATORIO.texto(escapar(textos.de(relatorio.titulo))))
        appendLinha(sb, TextoRelatorio.CSV_LINHA_TIPO.texto(relatorio.tipoRelatorio.name))
        appendLinha(
            sb,
            TextoRelatorio.CSV_LINHA_PERIODO.texto(
                relatorio.dataInicio.format(dateFormatter),
                relatorio.dataFim.format(dateFormatter)
            )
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

        appendLinha(
            sb,
            TextoRelatorio.CSV_LINHA_RELATORIO.texto(escapar(textos.de(TextoRelatorio.TITULO_RESUMO_PERIODO.texto())))
        )
        appendLinha(sb, TextoRelatorio.CSV_LINHA_TIPO.texto(TIPO_PERIODO))
        appendLinha(
            sb,
            TextoRelatorio.CSV_LINHA_PERIODO.texto(
                resumo.dataInicio.format(dateFormatter),
                resumo.dataFim.format(dateFormatter)
            )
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
        appendLinha(sb, TextoRelatorio.CSV_LINHA_GERADO_EM.texto(LocalDateTime.now().format(dateTimeFormatter)))
        appendLinha(sb, TextoRelatorio.CSV_LINHA_CODIFICACAO.texto())
        appendLinha(sb, TextoRelatorio.CSV_LINHA_SEPARADOR.texto())
    }

    /** Resolve a frase no idioma do app e fecha a linha do arquivo. */
    private fun appendLinha(sb: StringBuilder, linha: TextoDominio) {
        sb.append(textos.de(linha)).append("\n")
    }

    private fun appendCabecalho(sb: StringBuilder) {
        appendLinha(sb, TextoRelatorio.CSV_CABECALHO.texto())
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
            textos.de(TextoRelatorio.SEM_REGISTRO.texto())
        } else {
            dia.descricaoDiaEspecial?.resolver(textos) ?: ""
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
