// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/importacao/ParsearExtratoXlsxUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilBatida
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilDia
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilExtrato
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilMetadados
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import org.w3c.dom.Element
import timber.log.Timber
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parseia o arquivo .xlsx exportado pelo app "Ponto Fácil" sem dependências extras.
 * O XLSX é um ZIP de XMLs — usamos ZipInputStream + DOM padrão do Android.
 */
class ParsearExtratoXlsxUseCase @Inject constructor() {

    companion object {
        private val MESES_PT = mapOf(
            "jan" to Month.JANUARY, "fev" to Month.FEBRUARY, "mar" to Month.MARCH,
            "abr" to Month.APRIL, "mai" to Month.MAY, "jun" to Month.JUNE,
            "jul" to Month.JULY, "ago" to Month.AUGUST, "set" to Month.SEPTEMBER,
            "out" to Month.OCTOBER, "nov" to Month.NOVEMBER, "dez" to Month.DECEMBER,
        )

        // "qui., 01 jan. 2026"
        private val REGEX_DATA_DIA = Regex("""^\w+\.\,?\s+(\d{1,2})\s+(\w+)\.\s+(\d{4})$""")

        // "11/01/2026 - 10/02/2026"
        private val REGEX_DATA_CICLO = Regex("""^\d{2}/\d{2}/\d{4}\s*-\s*\d{2}/\d{2}/\d{4}$""")

        // "01/jan./2026 - 14/mai./2026"
        private val REGEX_PERIODO_EXTRATO = Regex("""^(\d{2})/(\w+)\./(\d{4})\s*-\s*(\d{2})/(\w+)\./(\d{4})$""")

        // "06:45\nNSR: 000120851\n3°5'34.52\"S   60°1'14.87\"W"
        private val REGEX_BATIDA = Regex("""^(\d{2}:\d{2})\s*[✓✓]?\s*(?:\nNSR:\s*(\w+))?(?:\n(.+))?$""", RegexOption.DOT_MATCHES_ALL)

        // DMS coordinates: 3°5'34.52"S   60°1'14.87"W
        private val REGEX_COORDS = Regex("""(\d+)°(\d+)'([\d.]+)"([NS])\s+(\d+)°(\d+)'([\d.]+)"([EW])""")

        // "Gerado por Ponto Fácil (v3.2.22) em 14/05/2026 22:31"
        private val REGEX_CABECALHO = Regex("""^Gerado por Ponto Fácil \((v[\d.]+)\) em (.+)$""")

        // "+01:30" or "-02:15" — signed duration in ajuste manual / unknown events
        private val REGEX_DURACAO_AJUSTE = Regex("""[+-](\d{1,3}):(\d{2})""")

        // Durações auxiliares do extrato: "05h 47m", "+ 00h 04m", "- 02h 25m".
        // Não são batidas e não devem virar pendência.
        private val REGEX_DURACAO_AUXILIAR_HM =
            Regex("""^[+-]?\s*\d{1,3}\s*h\s*\d{1,2}\s*m$""", RegexOption.IGNORE_CASE)
        private val REGEX_SALDO_AUXILIAR_HORA = Regex("""^[+-]\s*\d{1,3}:\d{2}$""")

        // Marcadores lidos no extrato (comparados com o conteúdo do arquivo): não são frase para a pessoa.
        private val MARKER_PONTO_FACIL = textoTecnico("Ponto fácil")
        private val MARKER_RESUMO = textoTecnico("Resumo:")
        private const val MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024
    }

    operator fun invoke(inputStream: InputStream, fileSizeBytes: Long = -1L): Result<PontoFacilExtrato> {
        if (fileSizeBytes > MAX_FILE_SIZE_BYTES) {
            return TextoImportacao.ARQUIVO_MUITO_GRANDE
                .texto(fileSizeBytes / 1_048_576, MAX_FILE_SIZE_BYTES / 1_048_576)
                .comoFalha()
        }

        return try {
            val bytesMap = mutableMapOf<String, ByteArray>()

            ZipInputStream(inputStream.buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name in listOf("xl/sharedStrings.xml", "xl/worksheets/sheet1.xml")) {
                        bytesMap[entry.name] = zip.readBytes()
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val sharedStringsBytes = bytesMap["xl/sharedStrings.xml"]
                ?: return TextoImportacao.ENTRADA_AUSENTE_NO_ZIP.texto("xl/sharedStrings.xml").comoFalha()
            val sheetBytes = bytesMap["xl/worksheets/sheet1.xml"]
                ?: return TextoImportacao.ENTRADA_AUSENTE_NO_ZIP.texto("xl/worksheets/sheet1.xml").comoFalha()

            val factory = DocumentBuilderFactory.newInstance().also { f ->
                runCatching {
                    f.setFeature("http://xml.org/sax/features/external-general-entities", false)
                    f.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                    f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                }
                f.isExpandEntityReferences = false
            }
            val sharedStrings = parseSharedStrings(factory, sharedStringsBytes)
            val extrato = parseSheet(factory, sheetBytes, sharedStrings)

            Result.success(extrato)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao parsear extrato Ponto Fácil")
            // A causa entra como argumento: falha com frase própria é resolvida no idioma do app; as demais
            // seguem com a mensagem crua, como antes.
            TextoImportacao.LEITURA_FALHOU.texto(e.comoArgumento()).comoFalha(e)
        }
    }

    private fun parseSharedStrings(factory: DocumentBuilderFactory, bytes: ByteArray): List<String> {
        val doc = factory.newDocumentBuilder().parse(bytes.inputStream())
        doc.documentElement.normalize()
        val strings = mutableListOf<String>()
        val siNodes = doc.getElementsByTagName("si")
        for (i in 0 until siNodes.length) {
            val si = siNodes.item(i) as Element
            val tNodes = si.getElementsByTagName("t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent)
            }
            strings.add(sb.toString())
        }
        return strings
    }

    private fun parseSheet(
        factory: DocumentBuilderFactory,
        bytes: ByteArray,
        sharedStrings: List<String>,
    ): PontoFacilExtrato {
        val doc = factory.newDocumentBuilder().parse(bytes.inputStream())
        doc.documentElement.normalize()

        // Build row → column → value map
        val rows = mutableMapOf<Int, MutableMap<String, String>>()
        val rowNodes = doc.getElementsByTagName("row")
        for (i in 0 until rowNodes.length) {
            val rowElem = rowNodes.item(i) as Element
            val rowNum = rowElem.getAttribute("r").toIntOrNull() ?: continue
            val cellMap = mutableMapOf<String, String>()
            val cells = rowElem.getElementsByTagName("c")
            for (j in 0 until cells.length) {
                val cell = cells.item(j) as Element
                val ref = cell.getAttribute("r")
                val col = ref.replace(Regex("\\d"), "")
                val type = cell.getAttribute("t")
                val vNodes = cell.getElementsByTagName("v")
                if (vNodes.length > 0) {
                    val raw = vNodes.item(0).textContent
                    cellMap[col] = if (type == "s") sharedStrings.getOrElse(raw.toInt()) { "" } else raw
                }
            }
            if (cellMap.isNotEmpty()) rows[rowNum] = cellMap
        }

        // Validate file is from Ponto Fácil
        val row1B = rows[1]?.get("B") ?: ""
        val row4B = rows[4]?.get("B") ?: ""
        val isPontoFacil = REGEX_CABECALHO.containsMatchIn(row1B) || row4B == MARKER_PONTO_FACIL
        if (!isPontoFacil) {
            throw FalhaDominio(TextoImportacao.ARQUIVO_NAO_RECONHECIDO.texto())
        }

        // Parse metadata
        val metaMatch = REGEX_CABECALHO.find(row1B)
        val appVersao = metaMatch?.groupValues?.get(1) ?: "desconhecida"
        val geradoEm = metaMatch?.groupValues?.get(2) ?: ""

        // Parse period from row 3 (e.g. "01/jan./2026 - 14/mai./2026")
        val row3B = rows[3]?.get("B") ?: ""
        val (periodoInicio, periodoFim) = parsePeriodoExtrato(row3B)

        // Parse day entries
        val dias = mutableListOf<PontoFacilDia>()
        var diaAtual: LocalDate? = null
        var batidasDia = mutableListOf<PontoFacilBatida>()
        var eventoEspecial: EventoEspecialPF? = null
        var eventosAdicionais = mutableListOf<EventoEspecialPF>()
        var isEntradaProxima = true

        fun salvarDiaAtual() {
            diaAtual?.let { data ->
                dias.add(PontoFacilDia(data, batidasDia.toList(), eventoEspecial, eventosAdicionais.toList()))
                diaAtual = null
                batidasDia = mutableListOf()
                eventoEspecial = null
                eventosAdicionais = mutableListOf()
                isEntradaProxima = true
            }
        }

        fun registrarEvento(evento: EventoEspecialPF?) {
            if (evento == null) return
            if (eventoEspecial == null) {
                eventoEspecial = evento
            } else {
                eventosAdicionais.add(evento)
            }
        }

        val sortedRows = rows.keys.sorted()
        for (rowNum in sortedRows) {
            val row = rows[rowNum] ?: continue
            val colB = row["B"]?.trim() ?: ""
            val valoresDados = colunasDadosLinha(row)

            Timber.d(
                "ParsearXlsx | row=%d colB='%s' dados='%s'",
                rowNum,
                colB,
                valoresDados.joinToString(" | "),
            )

            // Date range header (cycle header) — skip
            if (REGEX_DATA_CICLO.matches(colB)) continue

            // Column header row — skip
            if (colB == "Data" && valoresDados.any { it == "Entrada" }) continue

            // "Resumo" section (end of period) — skip
            if (colB == "Resumo") continue

            // Day date row
            val dataMatch = REGEX_DATA_DIA.find(colB)
            if (dataMatch != null) {
                // Save previous day
                salvarDiaAtual()
                diaAtual = parseDia(dataMatch)

                if (valoresDados.any(::isLinhaResumoDoExtrato)) {
                    salvarDiaAtual()
                    continue
                }

                processarLinhaDados(valoresDados, isEntradaProxima, diaAtual!!, batidasDia)
                    ?.let { (batidas, eventos, nextEntrada) ->
                        batidasDia.addAll(batidas)
                        eventos.forEach(::registrarEvento)
                        isEntradaProxima = nextEntrada
                    }
                continue
            }

            // Resumo: row — closes the day and must never generate batida.
            if (valoresDados.any(::isLinhaResumoDoExtrato)) {
                salvarDiaAtual()
                continue
            }

            // Linha de continuação sem data em B.
            if (diaAtual != null && valoresDados.isNotEmpty()) {
                processarLinhaDados(valoresDados, isEntradaProxima, diaAtual!!, batidasDia)
                    ?.let { (batidas, eventos, nextEntrada) ->
                        batidasDia.addAll(batidas)
                        eventos.forEach(::registrarEvento)
                        isEntradaProxima = nextEntrada
                    }
            }
        }

        // Save last day if not closed by Resumo:
        salvarDiaAtual()

        Timber.i(
            "ParsearXlsx | resumo dias=%d diasComBatidas=%d totalBatidas=%d diasComEventos=%d eventos=%d",
            dias.size,
            dias.count { it.batidas.isNotEmpty() },
            dias.sumOf { it.batidas.size },
            dias.count { it.eventoEspecial != null || it.eventosAdicionais.isNotEmpty() },
            dias.sumOf { (if (it.eventoEspecial != null) 1 else 0) + it.eventosAdicionais.size },
        )

        return PontoFacilExtrato(
            metadados = PontoFacilMetadados(appVersao, geradoEm, periodoInicio, periodoFim),
            dias = dias,
        )
    }

    /**
     * Retorna valores úteis das colunas de dados do extrato.
     *
     * C e D geralmente são entrada/saída.
     * E..H podem conter duração, saldo ou eventos repetidos por célula mesclada.
     */
    private fun colunasDadosLinha(row: Map<String, String>): List<String> {
        return listOf("C", "D", "E", "F", "G", "H")
            .mapNotNull { coluna -> row[coluna]?.trim()?.takeIf { it.isNotBlank() } }
    }

    /**
     * Processa todos os valores úteis da linha.
     *
     * Regras:
     * - HH:mm é batida, exceto "00:00" e linhas de resumo.
     * - "05h 47m" e saldos são auxiliares, não pendências.
     * - "Nenhum ponto registrado!" é ignorado.
     * - Eventos repetidos na mesma linha são deduplicados.
     */
    private fun processarLinhaDados(
        valores: List<String>,
        isEntradaProxima: Boolean,
        data: LocalDate,
        batidasDia: MutableList<PontoFacilBatida>,
    ): Triple<List<PontoFacilBatida>, List<EventoEspecialPF>, Boolean>? {
        val valoresValidos = valores
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (valoresValidos.isEmpty()) return null

        // Linha de resumo deve fechar o dia no loop principal e nunca gerar batida.
        if (valoresValidos.any(::isLinhaResumoDoExtrato)) return null

        val novasBatidas = mutableListOf<PontoFacilBatida>()
        val eventos = mutableListOf<EventoEspecialPF>()
        val eventosJaRegistrados = linkedSetOf<String>()
        var proximaIsEntrada = isEntradaProxima

        for (valor in valoresValidos) {
            if (
                isLinhaResumoDoExtrato(valor) ||
                isLinhaEstruturalDoExtrato(valor) ||
                isEventoIgnoravelDoPontoFacil(valor) ||
                isMetadadoTecnicoBatida(valor) ||
                isValorAuxiliarDoExtrato(valor)
            ) {
                continue
            }

            val batida = parseBatidaValor(valor, proximaIsEntrada)
            if (batida != null) {
                novasBatidas.add(batida)
                proximaIsEntrada = !proximaIsEntrada
                continue
            }

            val textoEvento = normalizarTextoEventoVisual(valor)

            if (
                isLinhaResumoDoExtrato(textoEvento) ||
                isLinhaEstruturalDoExtrato(textoEvento) ||
                isEventoIgnoravelDoPontoFacil(textoEvento) ||
                isMetadadoTecnicoBatida(textoEvento) ||
                isValorAuxiliarDoExtrato(textoEvento)
            ) {
                continue
            }

            val evento = parseEventoEspecial(textoEvento) ?: continue
            val chave = chaveEventoEspecial(evento)

            if (eventosJaRegistrados.add(chave)) {
                eventos.add(evento)
            }
        }

        return Triple(novasBatidas, eventos, proximaIsEntrada)
    }

    /**
     * Extrai uma batida do valor de célula do Ponto Fácil.
     *
     * Aceita:
     * - "08:11"
     * - "08:11 ✓"
     * - "08:11\nNSR: 000123"
     */
    private fun parseBatidaValor(
        valor: String,
        isEntrada: Boolean,
    ): PontoFacilBatida? {
        val normalizado = valor
            .trim()
            .replace("\u00A0", " ")

        if (normalizado.isBlank()) return null
        if (isValorAuxiliarDoExtrato(normalizado)) return null
        if (isLinhaResumoDoExtrato(normalizado)) return null
        if (isLinhaEstruturalDoExtrato(normalizado)) return null
        if (isEventoIgnoravelDoPontoFacil(normalizado)) return null

        if (normalizado.trimStart().startsWith("+") || normalizado.trimStart().startsWith("-")) {
            return null
        }

        val horaMatch = Regex("""(?<!\d)(\d{1,2}):(\d{2})(?!\d)""")
            .find(normalizado)
            ?: return null

        val horaInt = horaMatch.groupValues[1].toIntOrNull() ?: return null
        val minutoInt = horaMatch.groupValues[2].toIntOrNull() ?: return null

        if (horaInt !in 0..23 || minutoInt !in 0..59) return null

        // "00:00" aparece em linhas de resumo. Mesmo que escape, não deve virar ponto.
        if (horaInt == 0 && minutoInt == 0) return null

        val hora = LocalTime.of(horaInt, minutoInt)

        val nsr = Regex("""NSR:\s*(\w+)""", RegexOption.IGNORE_CASE)
            .find(normalizado)
            ?.groupValues
            ?.getOrNull(1)
            ?.takeIf { it.isNotBlank() }

        val coordsRaw = normalizado
            .lines()
            .firstOrNull { linha -> REGEX_COORDS.containsMatchIn(linha) }

        val (lat, lon) = parseCoordenadas(coordsRaw)

        return PontoFacilBatida(
            hora = hora,
            nsr = nsr,
            latitude = lat,
            longitude = lon,
            isEntrada = isEntrada,
        )
    }

    /**
     * Processes column C (and D for exit) and returns parsed batidas + optional event + next isEntrada flag.
     */
    private fun isValorAuxiliarDoExtrato(valor: String): Boolean {
        val normalizado = valor
            .trim()
            .replace("\u00A0", " ")
            .replace(Regex("\\s+"), " ")

        if (normalizado.isBlank()) return true

        return REGEX_DURACAO_AUXILIAR_HM.matches(normalizado) ||
                REGEX_SALDO_AUXILIAR_HORA.matches(normalizado)
    }

    private fun isLinhaResumoDoExtrato(valor: String): Boolean {
        val normalizado = valor
            .trim()
            .lowercase()
            .replace("\u00A0", " ")
            .replace(Regex("\\s+"), " ")

        return normalizado == MARKER_RESUMO.lowercase() ||
                normalizado.startsWith("resumo:")
    }

    private fun isLinhaEstruturalDoExtrato(valor: String): Boolean {
        val normalizado = valor
            .trim()
            .lowercase()
            .replace("\u00A0", " ")
            .replace(Regex("\\s+"), " ")

        if (normalizado.isBlank()) return true
        if (isLinhaResumoDoExtrato(normalizado)) return true

        if (normalizado == "data") return true
        if (normalizado == "entrada") return true
        if (normalizado == "saída" || normalizado == "saida") return true
        if (normalizado.startsWith("trab.")) return true
        if (normalizado.startsWith("saldo")) return true
        if (normalizado == "banco de horas") return true
        if (normalizado.startsWith("trabalhado no")) return true
        if (normalizado.startsWith("horas e adicionais")) return true
        if (normalizado.startsWith("horas normais")) return true
        if (normalizado.startsWith("horas extras")) return true
        if (normalizado.startsWith("intervalo")) return true

        // "janeiro/2026", "fevereiro/2026" etc.
        if (Regex("""^[a-zç]+/\d{4}$""").matches(normalizado)) return true

        return false
    }

    /**
     * Eventos que o Ponto Fácil informa, mas que não devem gerar ponto,
     * ausência nem pendência no Meu Ponto.
     */
    private fun isEventoIgnoravelDoPontoFacil(valor: String): Boolean {
        val normalizado = valor
            .trim()
            .lowercase()
            .replace("\u00A0", " ")
            .replace(Regex("\\s+"), " ")

        return normalizado.contains("nenhum ponto registrado")
    }

    /**
     * Identifica células auxiliares pertencentes a uma batida.
     *
     * Algumas versões do Ponto Fácil exportam hora, NSR, endereço e
     * coordenadas em células separadas. Quando a célula não contém a hora,
     * ela não representa um evento especial e não deve gerar pendência.
     */
    private fun isMetadadoTecnicoBatida(valor: String): Boolean {
        val normalizado = valor
            .trim()
            .replace("\u00A0", " ")

        if (normalizado.isBlank()) return false

        val linhas = normalizado
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val possuiNsr = linhas.any {
            it.startsWith("NSR:", ignoreCase = true)
        }

        val possuiCoordenadas = linhas.any {
            REGEX_COORDS.containsMatchIn(it)
        }

        /*
         * NSR e coordenadas são metadados inequívocos de registro.
         * Endereço sozinho não é descartado para evitar esconder um evento
         * textual legítimo exportado pelo Ponto Fácil.
         */
        return possuiNsr || possuiCoordenadas
    }

    private fun normalizarTextoEventoVisual(texto: String): String {
        val partes = texto
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (partes.isEmpty()) return texto.trim()

        val unicos = partes.distinct()
        return if (unicos.size == 1) unicos.first() else partes.joinToString("\n")
    }

    private fun chaveEventoEspecial(evento: EventoEspecialPF): String {
        return when (evento) {
            is EventoEspecialPF.AjusteManual -> "AJUSTE_MANUAL:${evento.descricao.normalizarChaveEvento()}:${evento.duracaoMinutos}"
            is EventoEspecialPF.BancoZerado -> "BANCO_ZERADO"
            is EventoEspecialPF.DayOff -> "DAY_OFF:${evento.obs.normalizarChaveEvento()}"
            is EventoEspecialPF.Desconhecido -> "DESCONHECIDO:${evento.textoOriginal.normalizarChaveEvento()}:${evento.duracaoMinutos}"
            is EventoEspecialPF.FaltaSemAbono -> "FALTA_SEM_ABONO:${evento.obs.normalizarChaveEvento()}"
            is EventoEspecialPF.FeriadoDiaPonte -> "FERIADO_DIA_PONTE:${evento.nome.normalizarChaveEvento()}"
            is EventoEspecialPF.FeriadoOficial -> "FERIADO_OFICIAL:${evento.nome.normalizarChaveEvento()}"
            is EventoEspecialPF.FeriadoSemana -> "FERIADO_SEMANA:${evento.nome.normalizarChaveEvento()}"
            is EventoEspecialPF.Ferias -> "FERIAS:${evento.contaComoTrabalhado}"
            is EventoEspecialPF.FolgaCompensacao -> "FOLGA_COMPENSACAO:${evento.obs.normalizarChaveEvento()}"
        }
    }

    private fun String?.normalizarChaveEvento(): String {
        return this
            ?.trim()
            ?.lowercase()
            ?.replace(Regex("\\s+"), " ")
            .orEmpty()
    }

    private fun processarColunaC(
        colC: String,
        colD: String,
        isEntradaProxima: Boolean,
        data: LocalDate,
        batidasDia: MutableList<PontoFacilBatida>,
    ): Triple<List<PontoFacilBatida>, EventoEspecialPF?, Boolean>? {
        val novasBatidas = mutableListOf<PontoFacilBatida>()
        var evento: EventoEspecialPF? = null
        var proximaIsEntrada = isEntradaProxima

        val batidaMatch = REGEX_BATIDA.find(colC)
        if (batidaMatch != null) {
            // It's a punch entry
            val hora = parseHora(batidaMatch.groupValues[1]) ?: return null
            val nsr = batidaMatch.groupValues[2].takeIf { it.isNotBlank() }
            val coordsRaw = batidaMatch.groupValues[3].takeIf { it.isNotBlank() }
            val (lat, lon) = parseCoordenadas(coordsRaw)

            novasBatidas.add(PontoFacilBatida(hora, nsr, lat, lon, isEntrada = proximaIsEntrada))
            proximaIsEntrada = !proximaIsEntrada

            // Column D may have the exit punch
            if (colD.isNotBlank()) {
                val saidaMatch = REGEX_BATIDA.find(colD)
                if (saidaMatch != null) {
                    val horaSaida = parseHora(saidaMatch.groupValues[1])
                    if (horaSaida != null) {
                        val nsrSaida = saidaMatch.groupValues[2].takeIf { it.isNotBlank() }
                        val coordsSaida = saidaMatch.groupValues[3].takeIf { it.isNotBlank() }
                        val (latS, lonS) = parseCoordenadas(coordsSaida)
                        novasBatidas.add(PontoFacilBatida(horaSaida, nsrSaida, latS, lonS, isEntrada = proximaIsEntrada))
                        proximaIsEntrada = !proximaIsEntrada
                    }
                }
            }
        } else {
            // It's a special event
            evento = parseEventoEspecial(colC)
        }

        return Triple(novasBatidas, evento, proximaIsEntrada)
    }

    private fun parseDia(match: MatchResult): LocalDate? {
        return try {
            val dia = match.groupValues[1].toInt()
            val mesStr = match.groupValues[2].lowercase().take(3)
            val ano = match.groupValues[3].toInt()
            val mes = MESES_PT[mesStr] ?: return null
            LocalDate.of(ano, mes, dia)
        } catch (e: Exception) {
            null
        }
    }

    private fun parseHora(text: String): LocalTime? {
        return try {
            val parts = text.trim().split(":")
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        } catch (e: Exception) {
            null
        }
    }

    private fun parseCoordenadas(raw: String?): Pair<Double?, Double?> {
        if (raw.isNullOrBlank()) return Pair(null, null)
        val m = REGEX_COORDS.find(raw) ?: return Pair(null, null)
        return try {
            val lat = dmsToDecimal(
                m.groupValues[1].toDouble(),
                m.groupValues[2].toDouble(),
                m.groupValues[3].toDouble(),
                m.groupValues[4],
            )
            val lon = dmsToDecimal(
                m.groupValues[5].toDouble(),
                m.groupValues[6].toDouble(),
                m.groupValues[7].toDouble(),
                m.groupValues[8],
            )
            Pair(lat, lon)
        } catch (e: Exception) {
            Pair(null, null)
        }
    }

    private fun dmsToDecimal(graus: Double, min: Double, seg: Double, dir: String): Double {
        val decimal = graus + min / 60.0 + seg / 3600.0
        return if (dir == "S" || dir == "W") -decimal else decimal
    }

    private fun parseEventoEspecial(texto: String): EventoEspecialPF {
        val linhas = texto.split("\n")
        val principal = linhas[0].trim()
        val obs = linhas.getOrNull(1)?.trim()

        return when {
            principal.startsWith("Feriado / dia todo") && obs != null && obs.contains("Dia Ponte") ->
                EventoEspecialPF.FeriadoDiaPonte(obs.removePrefix("Dia Ponte").trim().removeSurrounding("(", ")").trim().takeIf { it.isNotEmpty() })

            principal.startsWith("Feriado / dia todo") && obs != null && obs.contains("Semana santa") ->
                EventoEspecialPF.FeriadoSemana(obs)

            principal.startsWith("Feriado / dia todo") ->
                EventoEspecialPF.FeriadoOficial(obs?.takeIf { it.isNotBlank() })

            principal.startsWith("Férias / considerar como hora trabalhada") ->
                EventoEspecialPF.Ferias(contaComoTrabalhado = true)

            principal.startsWith("Férias") ->
                EventoEspecialPF.Ferias()

            principal.startsWith("Falta sem abono") ->
                EventoEspecialPF.FaltaSemAbono(obs)

            principal.startsWith("Folga / sem compensar com o banco de horas") ->
                EventoEspecialPF.DayOff(obs)

            principal.startsWith("Folga / compensando com o banco de horas") ->
                EventoEspecialPF.FolgaCompensacao(obs)

            principal.startsWith("Folga") ->
                EventoEspecialPF.FolgaCompensacao(obs)

            principal.startsWith("Ajuste manual") ->
                EventoEspecialPF.AjusteManual(texto, parseDuracaoMinutos(texto))

            principal.startsWith("Banco de horas zerado") ->
                EventoEspecialPF.BancoZerado

            else -> EventoEspecialPF.Desconhecido(texto, parseDuracaoMinutos(texto))
        }
    }

    private fun parseDuracaoMinutos(texto: String): Int? {
        val m = REGEX_DURACAO_AJUSTE.find(texto) ?: return null
        return try {
            m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
        } catch (e: Exception) {
            null
        }
    }

    private fun parsePeriodoExtrato(texto: String): Pair<LocalDate?, LocalDate?> {
        val m = REGEX_PERIODO_EXTRATO.find(texto) ?: return Pair(null, null)
        return try {
            val inicio = LocalDate.of(
                m.groupValues[3].toInt(),
                MESES_PT[m.groupValues[2].lowercase().take(3)] ?: return Pair(null, null),
                m.groupValues[1].toInt(),
            )
            val fim = LocalDate.of(
                m.groupValues[6].toInt(),
                MESES_PT[m.groupValues[5].lowercase().take(3)] ?: return Pair(null, null),
                m.groupValues[4].toInt(),
            )
            Pair(inicio, fim)
        } catch (e: Exception) {
            Pair(null, null)
        }
    }
}
