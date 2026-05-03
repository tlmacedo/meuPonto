package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate
import java.time.LocalTime

/**
 * Resultado da extração de dados de um comprovante via OCR.
 *
 * @property nsr Número Sequencial de Registro extraído
 * @property data Data extraída do comprovante
 * @property hora Hora extraída do comprovante
 * @property nomeTrabalhador Nome do trabalhador extraído
 * @property pis PIS do trabalhador extraído
 * @property cnpj CNPJ da empresa extraído
 * @property razaoSocial Razão social da empresa (obtida via banco de dados ou OCR)
 * @property imagemRecortadaPath Caminho local da imagem otimizada para o recorte
 * @property isDuplicado Flag indicando se este NSR já existe para o emprego
 * @property confianca Confiança média do reconhecimento (0.0 a 1.0)
 * @property camposValidados Conjunto de nomes de campos que passaram em validações de checksum/fiel
 *
 * @author Thiago
 * @since 10.1.0
 * @updated 14.2.0 - Adicionados campos de confiança e validação
 */
data class PontoOcrResult(
    val nsr: String? = null,
    val data: LocalDate? = null,
    val hora: LocalTime? = null,
    val nomeTrabalhador: String? = null,
    val pis: String? = null,
    val cnpj: String? = null,
    /** Razão social verificada via banco de dados (lookup por CNPJ) */
    val razaoSocial: String? = null,
    /** Nome da empresa extraído diretamente do texto OCR (sem verificação) */
    val nomeEmpresaOcr: String? = null,
    val imagemRecortadaPath: String? = null,
    val isDuplicado: Boolean = false,
    val confianca: Float = 0f,
    val camposValidados: Set<String> = emptySet<String>()
)
