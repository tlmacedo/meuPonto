// path: app/src/main/java/br/com/tlmacedo/meuponto/data/service/OcrService.kt
package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import br.com.tlmacedo.meuponto.data.local.database.dao.PontoDao
import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.util.ImageProcessor
import br.com.tlmacedo.meuponto.util.ValidationUtils
import br.com.tlmacedo.meuponto.util.foto.ImageOrientationCorrector
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Serviço de OCR para extração de dados de comprovantes de ponto.
 *
 * Melhorias:
 * - Normalização de texto antes das heurísticas (corrige erros sistemáticos de OCR).
 * - isComprovantePonto mais tolerante a variações de impressão.
 * - Primeira tentativa em grayscale/contraste suave, binário apenas como fallback.
 * - Máximo de 2 passes de OCR por recorte; reciclagem explícita de bitmaps.
 */
@Singleton

/*
 * REGRA DO OCR:
 * O OCR deve preencher somente Hora e NSR.
 * Não deve validar comprovante como bloqueio.
 * Não deve bloquear por NSR duplicado.
 * Não deve extrair, retornar ou alterar a data do ponto.
 */

class OcrService @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val orientationCorrector: ImageOrientationCorrector,
    private val empregoRepository: EmpregoRepository,
    private val pontoDao: PontoDao,
) {

    // Modelo Latin (suporta bem pt‑BR)
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    // =====================================================================
    // PÚBLICO
    // =====================================================================

    /**
     * Extrai somente NSR e Hora de uma imagem que pode conter
     * um ou mais comprovantes de ponto.
     *
     * Fluxo:
     *  1. OCR na imagem inteira para localizar blocos de comprovantes.
     *  2. Agrupa blocos por comprovante.
     *  3. Para cada grupo:
     *     - recorta com padding,
     *     - tentativa 1: OCR em grayscale/contraste,
     *     - se não reconhecer comprovante, tentativa 2: OCR binário,
     *     - normaliza texto,
     *     - extrai campos,
     *     - gera imagem com destaques e salva em cache.
     */
    suspend fun extrairDadosMultiplosComprovantes(
        uri: Uri,
        horariosHabituais: List<LocalTime> = emptyList(),
        empregoId: Long
    ): List<PontoOcrResult> = withContext(Dispatchers.Default) {
        try {
            val originalBitmap = orientationCorrector.loadBitmapWithCorrectOrientation(uri)
                ?: return@withContext emptyList()

            // 1) OCR na imagem inteira para localizar comprovantes
            val firstPassText = recognizer
                .process(InputImage.fromBitmap(originalBitmap, 0))
                .await()

            val gruposDeBlocos = agruparBlocosPorComprovante(firstPassText)
            val resultados = mutableListOf<PontoOcrResult>()

            for (grupo in gruposDeBlocos) {
                val boundingBox = calcularBoundingBox(grupo) ?: continue

                // Recorte com pequena margem
                val padding = (boundingBox.width() * 0.05f).toInt()
                val left = (boundingBox.left - padding).coerceAtLeast(0)
                val top = (boundingBox.top - padding).coerceAtLeast(0)
                val right = (boundingBox.right + padding).coerceAtMost(originalBitmap.width)
                val bottom = (boundingBox.bottom + padding).coerceAtMost(originalBitmap.height)

                val cropped = Bitmap.createBitmap(
                    originalBitmap,
                    left,
                    top,
                    right - left,
                    bottom - top
                )

                // 2) Preparar três versões do recorte para passes de OCR:
                //    - displayBitmap: grayscale + contraste moderado (exibição + pass 1)
                //    - sharpBitmap: grayscale + contraste alto (pass 2)
                //    - binaryBitmap: binarizado com blur (pass 3, último recurso)
                val displayBitmap = ImageProcessor.applyOcrFilters(
                    src = cropped,
                    contrast = 1.4f,
                    binarize = false,
                    blurBeforeBinary = false
                )

                val sharpBitmap = ImageProcessor.applyOcrFilters(
                    src = cropped,
                    contrast = 1.8f,
                    binarize = false,
                    blurBeforeBinary = false
                )

                val binaryBitmap = ImageProcessor.applyOcrFilters(
                    src = cropped,
                    contrast = 1.6f,
                    binarize = true,
                    blurBeforeBinary = true
                )

                // 3) Pass 1: grayscale/contraste moderado
                var mlText = recognizer
                    .process(InputImage.fromBitmap(displayBitmap, 0))
                    .await()
                var fullTextRaw = mlText.text
                var fullText = normalizarTextoOcr(fullTextRaw)

                Timber.d("OCR_TEXT (GRAY): texto extraído com ${fullText.length} caractere(s)")

                // 4) Pass 2: contraste alto
                if (!isComprovantePonto(fullText)) {
                    mlText = recognizer
                        .process(InputImage.fromBitmap(sharpBitmap, 0))
                        .await()
                    fullTextRaw = mlText.text
                    fullText = normalizarTextoOcr(fullTextRaw)

                    Timber.d("OCR_TEXT (SHARP_FALLBACK): texto extraído com ${fullText.length} caractere(s)")
                }

                // 5) Pass 3: binário
                if (!isComprovantePonto(fullText)) {
                    mlText = recognizer
                        .process(InputImage.fromBitmap(binaryBitmap, 0))
                        .await()
                    fullTextRaw = mlText.text
                    fullText = normalizarTextoOcr(fullTextRaw)

                    Timber.d("OCR_TEXT (BINARY_FALLBACK): texto extraído com ${fullText.length} caractere(s)")
                }

                // 6) Validação bloqueante desativada.
                // O OCR deve apenas preencher os campos extraídos (Hora/NSR quando houver),
                // sem impedir o fluxo por heurística de "parece comprovante".
                if (!isComprovantePonto(fullText)) {
                    Timber.w("OCR: texto não reconhecido como comprovante, mas campos mínimos serão extraídos mesmo assim.")
                }

                // 7) Extração de campos principais
                val nsr = extrairNsr(fullText)
                val data = extrairData(fullText)
                val hora = extrairHoraMelhorada(fullText, horariosHabituais)
                val nome = extrairNomeTrabalhador(fullText)
                val pis = extrairPis(fullText)
                val cnpj = extrairCnpj(fullText)
                val nomeEmpresaOcr = extrairNomeEmpresa(fullText)

                Timber.d("OCR campos extraídos — nsr=${nsr != null} | data=${data != null} | hora=${hora != null} | nome=${nome != null} | empresa=${nomeEmpresaOcr != null} | cnpj=${cnpj != null}")

                // 8) Validações de integridade e confiança
                val camposValidados = mutableSetOf<String>()
                if (ValidationUtils.validarPis(pis)) camposValidados.add("pis")
                if (ValidationUtils.validarCnpj(cnpj)) camposValidados.add("cnpj")
                if (nsr != null && nsr.length in 1..9) camposValidados.add("nsr")
                if (hora != null) camposValidados.add("hora")
                if (!nome.isNullOrBlank()) camposValidados.add("nome")
                if (!nomeEmpresaOcr.isNullOrBlank()) camposValidados.add("empresa")

                val totalCamposEsperados = 7f
                val confianca =
                    (camposValidados.size.toFloat() / totalCamposEsperados).coerceIn(0f, 1f)

                val finalBitmap = displayBitmap

                val isDuplicado = false

                // 10) Salvar imagem recortada em cache
                val tempFile = salvarBitmapEmCache(finalBitmap)

                // 11) Razão social: preferir lookup por CNPJ; fallback para OCR direto
                var razaoSocial: String? = null
                if (cnpj != null) {
                    val empregador = empregoRepository.buscarPorCnpj(cnpj)
                    razaoSocial = empregador?.razaoSocial ?: empregador?.nome
                }

                // Apenas adiciona resultado se tiver pelo menos hora ou NSR
                if (nsr != null || hora != null) {
                    resultados.add(
                        PontoOcrResult(
                            nsr = nsr,
                            data = null,
                            hora = hora,
                            nomeTrabalhador = nome,
                            pis = pis,
                            cnpj = cnpj,
                            razaoSocial = razaoSocial,
                            nomeEmpresaOcr = nomeEmpresaOcr,
                            imagemRecortadaPath = tempFile.absolutePath,
                            isDuplicado = isDuplicado,
                            confianca = confianca,
                            camposValidados = camposValidados
                        )
                    )
                }

                if (finalBitmap !== displayBitmap) finalBitmap.recycle()
                sharpBitmap.recycle()
                binaryBitmap.recycle()
                displayBitmap.recycle()
                cropped.recycle()
            }

            originalBitmap.recycle()
            resultados
        } catch (e: Exception) {
            Timber.e(e, "Erro ao processar OCR de comprovante")
            emptyList()
        }
    }

    // =====================================================================
    // NORMALIZAÇÃO DE TEXTO
    // =====================================================================

    /**
     * Normaliza texto bruto de OCR para reduzir erros sistemáticos:
     * - Corrige variações comuns (CONPROVANTE, N5R, etc.).
     * - Remove caracteres de controle estranhos.
     * - Unifica espaçamentos.
     */
    private fun normalizarTextoOcr(text: String): String {
        var t = text
            .replace('\u00A0', ' ')  // non-breaking space
            .replace(Regex("[\\r\\f]+"), "\n")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("[|]+"), "|")

        // variações de COMPROVANTE
        t = t.replace(Regex("\\bCON[PF]ROVANTE\\b", RegexOption.IGNORE_CASE), "COMPROVANTE")
            .replace(Regex("\\bCOMPROVANE\\b", RegexOption.IGNORE_CASE), "COMPROVANTE")

        // variações de NSR (N5R, N8R, N.S.R., N° prefixando número)
        t = t.replace(Regex("N[5S8B]\\s*R(?=[:\\s\\d])", RegexOption.IGNORE_CASE), "NSR")
            .replace(Regex("N\\.\\s*S\\.\\s*R\\.", RegexOption.IGNORE_CASE), "NSR")
            .replace(Regex("N[°o]\\s*(?=\\d{4,9})", RegexOption.IGNORE_CASE), "NSR ")
            .replace(Regex("NSR\\s*[.=]\\s*(?=\\d)", RegexOption.IGNORE_CASE), "NSR:")

        // label TRABALHADOR
        t = t.replace(Regex("\\bTRABALHADOR[.=\\-:]", RegexOption.IGNORE_CASE), "TRABALHADOR:")

        // confusão OCR letra O → 0 e I/l → 1 dentro de sequências numéricas
        t = t.replace(Regex("(?<=[0-9])O(?=[0-9])"), "0")
        t = t.replace(Regex("(?<=[0-9])[Il](?=[0-9])"), "1")

        // formato de hora "08 h 30" ou "8h30" → "08:30"
        t = t.replace(Regex("\\b(\\d{1,2})\\s*[hH]\\s*(\\d{2})\\b")) {
            "${it.groupValues[1].padStart(2, '0')}:${it.groupValues[2]}"
        }

        // unificar variantes de bullet "•" (usado em comprovantes de ponto eletrônico)
        t = t.replace("·", "•")   // U+00B7 middle dot
            .replace("‧", "•")   // U+2027 hyphenation point
            .replace("●", "•")
            .replace("·", "•")

        return t.trim()
    }

    // =====================================================================
    // HEURÍSTICAS DE DETECÇÃO DE COMPROVANTE
    // =====================================================================

    /**
     * Verifica se o texto parece ser um comprovante de ponto.
     * Mais generoso com erros de OCR, mas ainda restritivo para evitar falsos positivos.
     */
    private fun isComprovantePonto(text: String): Boolean {
        val t = text.uppercase()

        val temLabelComprovante =
            t.contains("COMPROVANTE") ||
                    t.contains("CONPROVANTE") ||
                    t.contains("COMPROVANE") ||
                    t.contains("COMPROVANTE DE REGISTRO") ||
                    t.contains("REGISTRO DE PONTO") ||
                    t.contains("REGISTRO DE FREQUENCIA") ||
                    t.contains("FREQUÊNCIA")

        val temPalavrasChave =
            t.contains("REGISTRO") ||
                    t.contains("PONTO") ||
                    t.contains("NSR") ||
                    t.contains("TRABALHADOR") ||
                    t.contains("PIS") ||
                    t.contains("REP")

        val temData = Regex("\\b\\d{2}[/\\-]\\d{2}[/\\-]\\d{2,4}\\b").containsMatchIn(t)
        val temHora = Regex("\\b([01]?[0-9]|2[0-3]):[0-5][0-9]\\b").containsMatchIn(t)
        val temNsr = Regex("NSR[:\\s.]?\\d{1,9}").containsMatchIn(t)

        // Caminho principal: label + palavras-chave + data
        if (temLabelComprovante && temPalavrasChave && temData) return true

        // Caminho alternativo: NSR + data + hora (comprovante sem label claro)
        if (temNsr && temData && temHora) return true

        return false
    }

    // =====================================================================
    // EXTRAÇÃO DE CAMPOS
    // =====================================================================

    /**
     * Extrai NSR exigindo label explícito no texto (NSR:, NSR., etc.).
     * Converte os dígitos para Long antes de retornar como String, eliminando
     * zeros à esquerda de forma natural (ex: "000126392" → "126392").
     * NSR válido: inteiro positivo de até 9 dígitos (≤ 999.999.999).
     */
    private fun extrairNsr(text: String): String? {
        // Coletar sequências que sabidamente não são NSR para excluir da busca
        val excluirPattern = Pattern.compile("\\b(\\d{17}|\\d{14}|\\d{11}|\\d{8})\\b")
        val excluirMatcher = excluirPattern.matcher(text)
        val sequenciasExcluir = mutableSetOf<String>()
        while (excluirMatcher.find()) {
            excluirMatcher.group(1)?.let { sequenciasExcluir.add(it) }
        }

        val patterns = listOf(
            // NSR: label + dígitos contíguos (ex: "NSR:000126392")
            Pattern.compile("NSR[:\\s.]*(\\d{1,9})(?!\\d)", Pattern.CASE_INSENSITIVE),
            // NSR: label + dígitos com espaços (OCR às vezes separa os dígitos)
            Pattern.compile("NSR[:\\s.]*((\\d\\s*){1,9})(?!\\d)", Pattern.CASE_INSENSITIVE),
        )

        for (pattern in patterns) {
            val matcher = pattern.matcher(text)
            while (matcher.find()) {
                val rawDigitos = (matcher.group(1) ?: continue).replace(Regex("\\s"), "")
                if (rawDigitos.length > 9) continue
                if (sequenciasExcluir.any { it.contains(rawDigitos) }) continue
                val valor = rawDigitos.toLongOrNull() ?: continue
                if (valor <= 0L || valor > 999_999_999L) continue
                return valor.toString()
            }
        }
        return null
    }

    private fun extrairData(text: String): LocalDate? {
        val hoje = LocalDate.now()
        val limitePassado = hoje.minusYears(5)

        val patterns = listOf(
            Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b"),
            Pattern.compile("\\b(\\d{2}-\\d{2}-\\d{4})\\b"),
            Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{2})\\b")
        )
        val formatters = listOf(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yy")
        )

        for (i in patterns.indices) {
            val matcher = patterns[i].matcher(text)
            while (matcher.find()) {
                val dateStr = matcher.group(1) ?: continue
                try {
                    val data = LocalDate.parse(dateStr, formatters[i])
                    // rejeita datas futuras ou muito antigas (>5 anos)
                    if (!data.isAfter(hoje) && !data.isBefore(limitePassado)) return data
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    private fun extrairNomeTrabalhador(text: String): String? {
        val lines = text.lines()

        // 1) labels típicos
        val labels = listOf("NOME", "TRABALHADOR", "NOME DO TRABALHADOR", "EMPREGADO")
        for (line in lines) {
            val upper = line.uppercase()
            for (label in labels) {
                if (upper.contains("$label:") || (upper.startsWith(label) && upper.length > label.length + 4)) {
                    val nomeExtraido = if (upper.contains(":")) {
                        line.substringAfter(":").trim()
                    } else {
                        line.substring(label.length).trim()
                    }
                    val nomeLimpo = nomeExtraido.split(Regex("[-/|]")).first().trim()
                    if (nomeLimpo.length >= 5 &&
                        nomeLimpo.matches(
                            Regex(
                                "^[A-Z\\sÁÉÍÓÚÀÈÌÒÙÂÊÎÔÛÃÕÇ]+$",
                                RegexOption.IGNORE_CASE
                            )
                        )
                    ) {
                        return nomeLimpo.uppercase()
                    }
                }
            }
        }

        // 2) Padrão "NOME • EMPRESA •" (comprovantes de REP tipo INNER REP PLUS)
        for (line in lines) {
            if (!line.contains("•")) continue
            val partes = line.split("•").map { it.trim() }.filter { it.isNotBlank() }
            if (partes.isNotEmpty()) {
                val candidato = partes[0]
                if (candidato.length in 5..60 &&
                    candidato.count { it.isDigit() } == 0 &&
                    candidato.matches(
                        Regex(
                            "^[A-ZÁÉÍÓÚÀÈÌÒÙÂÊÎÔÛÃÕÇ\\s]+$",
                            RegexOption.IGNORE_CASE
                        )
                    )
                ) {
                    return candidato.trim().uppercase()
                }
            }
        }

        // 3) fallback: linha que pareça nome (sem separadores especiais)
        for (line in lines) {
            val cleaned = line.trim()
            if (cleaned.isEmpty()) continue

            val upper = cleaned.uppercase()
            if (upper.startsWith("COMPROVANTE") ||
                upper.startsWith("CNPJ") ||
                upper.startsWith("CPF") ||
                upper.startsWith("AV.") ||
                upper.startsWith("RUA") ||
                cleaned.count { it.isDigit() } > 5
            ) continue

            val possivelNome = cleaned.split(Regex("[-|•]")).first().trim()
            if (possivelNome.matches(
                    Regex("^[A-ZÁÉÍÓÚÂÊÎÔÛÃÕÇ\\s]{8,50}$", RegexOption.IGNORE_CASE)
                )
            ) {
                return possivelNome.uppercase()
            }
        }
        return null
    }

    private fun extrairPis(text: String): String? {
        // aceita PIS com espaços entre dígitos (OCR às vezes espaça)
        val pattern = Pattern.compile(
            "PIS[/NF]*[:\\s.]*((?:\\d\\s*){10,12})",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            val digits = matcher.group(1)?.replace("\\s".toRegex(), "") ?: return null
            if (digits.length == 11) {
                // formata como NNN.NNNNN.NN-N
                return "${digits.substring(0, 3)}.${digits.substring(3, 8)}.${
                    digits.substring(
                        8,
                        10
                    )
                }-${digits.substring(10)}"
            }
            return digits.take(11)
        }
        return null
    }

    private fun extrairCnpj(text: String): String? {
        val pattern = Pattern.compile("\\b(\\d{2}\\.?\\d{3}\\.?\\d{3}/?\\d{4}-?\\d{2})\\b")
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            return matcher.group(1)?.replace(Regex("[^0-9]"), "")
        }
        return null
    }

    /**
     * Extrai o nome da empresa diretamente do texto OCR.
     * Estratégias em ordem de confiança:
     *  1. Label explícito (EMPREGADOR:, EMPRESA:, RAZÃO SOCIAL:)
     *  2. Linha imediatamente antes do CNPJ
     *  3. Primeira linha com texto longo antes de palavras-chave do comprovante
     */
    private fun extrairNomeEmpresa(text: String): String? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }

        // 1) Labels explícitos
        val labelsEmpresa = listOf(
            "EMPREGADOR", "EMPRESA", "RAZÃO SOCIAL", "RAZAO SOCIAL",
            "NOME DA EMPRESA", "NOME DO EMPREGADOR", "EMPREGADORA"
        )
        for (line in lines) {
            val upper = line.uppercase()
            for (label in labelsEmpresa) {
                if (upper.contains("$label:")) {
                    val extraido = line.substringAfter(":").trim()
                    if (extraido.length >= 3) return limparNomeEmpresa(extraido)
                }
            }
        }

        // 2) Linha antes do CNPJ
        for (i in lines.indices) {
            if (lines[i].uppercase().contains("CNPJ")) {
                val candidata = lines.getOrNull(i - 1) ?: continue
                if (candidata.length >= 4 && candidata.count { it.isDigit() } <= 2) {
                    return limparNomeEmpresa(candidata)
                }
            }
        }

        // 2b) Padrão "NOME • EMPRESA •" (INNER REP PLUS BIO PROX)
        for (line in lines) {
            if (!line.contains("•")) continue
            val partes = line.split("•").map { it.trim() }.filter { it.isNotBlank() }
            if (partes.size >= 2) {
                val candidato = partes[1]
                if (candidato.length in 3..80 && candidato.count { it.isDigit() } <= 2) {
                    return limparNomeEmpresa(candidato)
                }
            }
        }

        // 3) Primeira linha significativa antes de palavras-chave do comprovante
        val palavrasChaveInicio = setOf(
            "COMPROVANTE", "NSR", "DATA", "HORA", "REGISTRO", "TRABALHADOR", "PIS", "CNPJ"
        )
        for (line in lines) {
            val upper = line.uppercase()
            if (palavrasChaveInicio.any { upper.startsWith(it) }) break
            // linha longa sem muitos dígitos → provável cabeçalho com nome da empresa
            if (line.length >= 5 && line.count { it.isDigit() } <= 3) {
                return limparNomeEmpresa(line)
            }
        }

        return null
    }

    private fun limparNomeEmpresa(raw: String): String {
        val semDelimitadores = raw.substringBefore("|").substringBefore("\n").trim()
        val semEspacosDuplos = buildString {
            var lastWasSpace = false
            for (ch in semDelimitadores.uppercase()) {
                if (ch == ' ') {
                    if (!lastWasSpace) append(ch)
                    lastWasSpace = true
                } else {
                    append(ch)
                    lastWasSpace = false
                }
            }
        }
        return semEspacosDuplos.take(80)
    }

    /**
     * Extração de hora com:
     * - remoção de datas para não confundir 11/03 com 11:03;
     * - preferência por horários perto dos horários habituais;
     * - filtro para não pegar pedaços de outros números.
     */
    private fun extrairHoraMelhorada(
        text: String,
        horariosHabituais: List<LocalTime>
    ): LocalTime? {
        val textoSemDatas = text
            .replace(Regex("\\b\\d{2}[/.-]\\d{2}[/.-]\\d{4}\\b"), " [DATA] ")
            .replace(Regex("\\b\\d{2}/\\d{2}/\\d{2}\\b"), " [DATA] ")

        val horasEncontradas = mutableListOf<LocalTime>()

        // Caso especial: hora imediatamente antes de "REP"
        val patternRep =
            Pattern.compile("(\\d{2}[:.,\\s]\\s*\\d{2})\\s*REP", Pattern.CASE_INSENSITIVE)
        val matcherRep = patternRep.matcher(textoSemDatas)
        if (matcherRep.find()) {
            val horaStr = matcherRep.group(1)
            try {
                val partes = horaStr!!.split(Regex("[:.,\\s]")).filter { it.isNotBlank() }
                if (partes.size >= 2) {
                    val h = partes[0].toInt()
                    val m = partes[1].toInt()
                    return LocalTime.of(h, m)
                }
            } catch (_: Exception) {
            }
        }

        // Busca geral de hora
        val pattern = Pattern.compile(
            "\\b([01]?[0-9]|2[0-3])[:.,\\s]\\s*([0-5][0-9])(?:[:.,\\s]\\s*([0-5][0-9]))?\\b"
        )
        val matcher = pattern.matcher(textoSemDatas)

        while (matcher.find()) {
            try {
                val hStr = matcher.group(1)
                val mStr = matcher.group(2)
                if (hStr != null && mStr != null) {
                    val h = hStr.toInt()
                    val m = mStr.toInt()
                    val s = matcher.group(3)?.toInt() ?: 0

                    val start = matcher.start()
                    val end = matcher.end()
                    val charAntes = if (start > 0) textoSemDatas[start - 1] else ' '
                    val charDepois = if (end < textoSemDatas.length) textoSemDatas[end] else ' '

                    // evita capturar dentro de números maiores
                    if (charAntes.isDigit() || charDepois.isDigit()) continue

                    horasEncontradas.add(LocalTime.of(h, m, s))
                }
            } catch (_: Exception) {
            }
        }

        if (horasEncontradas.isEmpty()) return null

        // Se houver horários habituais, usa o mais próximo (até 3h de diferença)
        if (horariosHabituais.isNotEmpty()) {
            val melhor = horasEncontradas.minByOrNull { encontrada ->
                horariosHabituais.minOf { habitual ->
                    java.time.Duration.between(encontrada, habitual).abs().toMinutes()
                }
            }

            melhor?.let { encontrada ->
                val menorDiffHoras = horariosHabituais.minOf { habitual ->
                    java.time.Duration.between(encontrada, habitual).abs().toHours()
                }
                if (menorDiffHoras <= 3) return encontrada
            }
        }

        // fallback: primeiro horário diferente de meia‑noite
        return horasEncontradas.find { it != LocalTime.MIDNIGHT } ?: horasEncontradas.firstOrNull()
    }

    // =====================================================================
    // SUPORTE – bounding boxes, highlights, cache
    // =====================================================================

    private fun agruparBlocosPorComprovante(visionText: Text): List<List<Text.TextBlock>> {
        val blocos = visionText.textBlocks.sortedBy { it.boundingBox?.top ?: 0 }
        if (blocos.isEmpty()) return emptyList()

        val grupos = mutableListOf<MutableList<Text.TextBlock>>()
        var grupoAtual = mutableListOf<Text.TextBlock>()

        for (bloco in blocos) {
            val texto = bloco.text.uppercase()
            if (texto.contains("COMPROVANTE") && grupoAtual.isNotEmpty()) {
                grupos.add(grupoAtual)
                grupoAtual = mutableListOf()
            }
            grupoAtual.add(bloco)
        }
        if (grupoAtual.isNotEmpty()) grupos.add(grupoAtual)
        return grupos
    }

    private fun calcularBoundingBox(blocos: List<Text.TextBlock>): Rect? {
        if (blocos.isEmpty()) return null
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = Int.MIN_VALUE
        var bottom = Int.MIN_VALUE

        for (bloco in blocos) {
            bloco.boundingBox?.let { box ->
                left = minOf(left, box.left)
                top = minOf(top, box.top)
                right = maxOf(right, box.right)
                bottom = maxOf(bottom, box.bottom)
            }
        }
        return Rect(left, top, right, bottom)
    }

    private fun coletarRetangulosRelevantes(
        text: Text,
        nsr: String?,
        data: LocalDate?,
        hora: LocalTime?,
        nome: String?
    ): List<Rect> {
        val rects = mutableListOf<Rect>()
        val dataStr = data?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        val dataCurta = data?.format(DateTimeFormatter.ofPattern("dd/MM/yy"))
        val horaStr = hora?.format(DateTimeFormatter.ofPattern("HH:mm"))

        for (block in text.textBlocks) {
            for (line in block.lines) {
                val l = normalizarTextoOcr(line.text).uppercase()

                if (nsr != null && (l.contains("NSR") || l.contains(nsr))) {
                    line.boundingBox?.let { rects.add(it) }
                }

                if (data != null &&
                    (l.contains(dataStr ?: "") ||
                            l.contains(dataCurta ?: "") ||
                            (l.contains("/") && l.length >= 8))
                ) {
                    line.boundingBox?.let { rects.add(it) }
                }

                if (horaStr != null &&
                    (l.contains(horaStr) ||
                            (l.contains(":") && l.length in 4..8))
                ) {
                    line.boundingBox?.let { rects.add(it) }
                }

                if (nome != null && l.contains(nome.uppercase())) {
                    line.boundingBox?.let { rects.add(it) }
                }
            }
        }

        return rects
    }

    private suspend fun salvarBitmapEmCache(bitmap: Bitmap): File = withContext(Dispatchers.IO) {
        val fileName = "ocr_crop_${UUID.randomUUID()}.jpg"
        val tempFile = File(context.cacheDir, fileName)
        java.io.FileOutputStream(tempFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        tempFile
    }
}