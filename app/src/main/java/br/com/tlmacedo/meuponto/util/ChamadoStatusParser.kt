package br.com.tlmacedo.meuponto.util

import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import java.text.Normalizer
import java.util.Locale

/**
 * Único ponto de leitura de status persistidos ou recebidos por integrações.
 *
 * O banco e os contratos continuam gravando o nome canônico do enum. A leitura,
 * porém, aceita nomes históricos para que backups e eventos antigos não
 * interrompam a projeção dos chamados.
 */
object ChamadoStatusParser {

    fun parse(value: String?): StatusChamado? {
        val normalized = normalize(value) ?: return null
        return ALIASES[normalized]
            ?: StatusChamado.entries.firstOrNull { it.name == normalized }
    }

    fun canonicalName(value: String?): String? = parse(value)?.name

    private fun normalize(value: String?): String? {
        val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return Normalizer.normalize(trimmed, Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
            .uppercase(Locale.ROOT)
            .replace("[^A-Z0-9]+".toRegex(), "_")
            .trim('_')
    }

    private val ALIASES: Map<String, StatusChamado> = mapOf(
        "FECHADO" to StatusChamado.RESOLVIDO,
        "SOLUCAO_INSTALADA_AGUARDANDO_TESTE" to StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
        "AGUARDANDO_VALIDACAO" to StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
        "CORRIGIDO_AGUARDANDO_RELEASE" to StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
        "RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO" to StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
        "RETORNO_DISPONIVEL" to StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
        "RECEBIDO" to StatusChamado.ENVIADO_PARA_EQUIPE,
        "EM_TRIAGEM" to StatusChamado.ENVIADO_PARA_EQUIPE,
    )
}
