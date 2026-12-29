package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.io.File
import java.text.Normalizer

/** Resultado único por chamado, acompanhado dos campos que justificam a correspondência. */
data class ChamadoSearchResult(
    val chamado: Chamado,
    val score: Int,
    /** `@StringRes` dos campos que casaram. */
    val camposEncontrados: List<Int>,
)

private data class ChamadoSearchField(
    @StringRes val labelRes: Int,
    val text: String,
    val weight: Int,
)

/**
 * Pesquisa local tolerante a acentos e múltiplos termos. Todos os termos precisam existir
 * no documento do chamado, ainda que apareçam em campos diferentes.
 *
 * [rotulo] devolve o rótulo de categoria, prioridade e status no idioma do app (C-88): a pessoa busca pelo
 * texto que vê na tela.
 */
fun pesquisarChamados(
    chamados: List<Chamado>,
    historicos: Map<Long, List<HistoricoChamado>>,
    query: String,
    rotulo: (ChaveTexto) -> String,
): List<ChamadoSearchResult> {
    val normalizedQuery = query.normalizarBuscaChamado()
    if (normalizedQuery.isBlank()) return emptyList()

    val terms = normalizedQuery.split(' ').filter { it.isNotBlank() }.distinct()
    // Cada rótulo é resolvido uma vez por consulta: a busca roda a cada tecla e passa por todos os chamados
    // e por todo o histórico, e resolver por recurso a cada campo pesava na lista (revisão do Codex, C-88 PR 6).
    val rotulosDaConsulta = HashMap<ChaveTexto, String>()
    val rotuloUmaVez: (ChaveTexto) -> String = { chave -> rotulosDaConsulta.getOrPut(chave) { rotulo(chave) } }
    return chamados.mapNotNull { chamado ->
        val fields = chamado.camposPesquisaveis(historicos[chamado.id].orEmpty(), rotuloUmaVez)
        val matched = mutableListOf<ChamadoSearchField>()
        var score = 0

        for (term in terms) {
            val best = fields.mapNotNull { field ->
                val normalized = field.text.normalizarBuscaChamado()
                if (!normalized.contains(term)) return@mapNotNull null
                val bonus = when {
                    normalized == term -> 80
                    normalized.startsWith(term) -> 40
                    else -> 0
                }
                field to (field.weight + bonus)
            }.maxByOrNull { it.second } ?: return@mapNotNull null

            matched += best.first
            score += best.second
        }

        val phraseBonus = fields.maxOfOrNull { field ->
            if (field.text.normalizarBuscaChamado()
                    .contains(normalizedQuery)
            ) field.weight / 2 else 0
        } ?: 0

        val camposCorrespondentes = fields
            .filter { field ->
                val normalized = field.text.normalizarBuscaChamado()
                terms.any(normalized::contains)
            }
            .sortedByDescending { it.weight }

        ChamadoSearchResult(
            chamado = chamado,
            score = score + phraseBonus,
            camposEncontrados = camposCorrespondentes
                .map { it.labelRes }
                .distinct()
                .take(3),
        )
    }.groupBy { it.chamado.id }
        .values
        .mapNotNull { resultados ->
            resultados.maxWithOrNull(
                compareBy<ChamadoSearchResult> { it.score }
                    .thenBy { it.chamado.atualizadoEm }
                    .thenBy { it.chamado.identificador }
            )
        }
        .sortedWith(
            compareByDescending<ChamadoSearchResult> { it.score }
                .thenByDescending { it.chamado.atualizadoEm }
                .thenBy { it.chamado.identificador }
        )
}

private fun Chamado.camposPesquisaveis(
    historico: List<HistoricoChamado>,
    rotulo: (ChaveTexto) -> String,
): List<ChamadoSearchField> = buildList {
    fun addField(@StringRes labelRes: Int, value: Any?, weight: Int) {
        value?.toString()?.takeIf { it.isNotBlank() }
            ?.let { add(ChamadoSearchField(labelRes, it, weight)) }
    }

    addField(
        R.string.chamado_busca_campo_identificador,
        listOfNotNull(identificador, codigoPublico, remoteId).joinToString(" "),
        1_000
    )
    addField(R.string.chamado_busca_campo_titulo, titulo, 900)
    addField(R.string.chamado_busca_campo_descricao, descricao, 780)
    addField(R.string.chamado_passos, passosParaReproduzir, 740)
    addField(R.string.chamado_busca_campo_resposta, resposta, 700)

    val analysisText = analiseTecnicaJson.flattenJsonForSearch()
    addField(R.string.chamado_busca_campo_analise, analysisText, 680)

    historico.forEach { item ->
        addField(
            R.string.chamado_busca_campo_historico,
            listOfNotNull(
                item.mensagem,
                item.autor,
                item.statusAnterior?.name,
                item.statusAnterior?.let(rotulo),
                item.statusNovo.name,
                rotulo(item.statusNovo),
                UserDateTimeFormatter.formatDateTime(item.criadoEm),
            ).joinToString(" "),
            650,
        )
    }

    addField(R.string.chamado_categoria, "${categoria.name} ${rotulo(categoria)}", 540)
    addField(
        R.string.chamado_status,
        "${status.name} ${rotulo(status)} ${status.searchAliases()}",
        540,
    )
    addField(R.string.chamado_prioridade, "${prioridade.name} ${rotulo(prioridade)}", 520)
    addField(R.string.chamado_busca_campo_solicitante, "$usuarioNome $usuarioEmail", 480)
    addField(R.string.chamado_busca_campo_dispositivo, deviceInfo.flattenJsonForSearch().ifBlank { deviceInfo.orEmpty() }, 460)
    addField(R.string.chamado_busca_campo_anexos, anexos.orEmpty().joinToString(" ") { File(it).name }, 450)
    addField(
        R.string.chamado_busca_campo_versao,
        listOfNotNull(solucaoDisponivelVersionName, solucaoDisponivelVersionCode).joinToString(" "),
        450,
    )
    addField(
        R.string.chamado_busca_campo_avaliacao,
        listOfNotNull(avaliacaoNota?.nota, avaliacaoComentario).joinToString(" "),
        420,
    )
    addField(
        R.string.chamado_busca_campo_datas,
        listOfNotNull(
            UserDateTimeFormatter.formatDateTime(criadoEm),
            UserDateTimeFormatter.formatDateTime(atualizadoEm),
            resolvidoEm?.let { UserDateTimeFormatter.formatDateTime(it) },
            recebidoEmRemoto?.let { UserDateTimeFormatter.formatRemote(it) },
            atualizadoEmRemoto?.let { UserDateTimeFormatter.formatRemote(it) },
            analiseAtualizadaEmRemoto?.let { UserDateTimeFormatter.formatRemote(it) },
            verificadoCompletoEm?.let { UserDateTimeFormatter.formatRemote(it) },
            lastSyncedAt?.let { UserDateTimeFormatter.formatRemote(it) },
            updateAlertadoEm?.let { UserDateTimeFormatter.formatDateTime(it) },
            avaliadoEm?.let { UserDateTimeFormatter.formatDateTime(it) },
        ).joinToString(" "),
        400,
    )
    addField(
        R.string.chamado_busca_campo_sincronizacao,
        listOfNotNull(
            syncStatus,
            estadoIntegridade,
            estadoVerificacaoIntegridade,
            detalheVerificacaoIntegridade,
        ).joinToString(" "),
        380,
    )
}

private fun String?.flattenJsonForSearch(): String {
    val raw = this?.trim().orEmpty()
    if (raw.isBlank()) return ""
    val parsed = runCatching { JsonParser.parseString(raw) }.getOrNull() ?: return raw
    val values = mutableListOf<String>()
    parsed.collectJsonSearchValues(values, depth = 0)
    return values.joinToString(" ")
}

private fun JsonElement.collectJsonSearchValues(target: MutableList<String>, depth: Int) {
    if (depth > 8 || target.size >= 256) return
    when {
        isJsonObject -> asJsonObject.entrySet().forEach { (key, value) ->
            if (SENSITIVE_JSON_KEYS.any { key.contains(it, ignoreCase = true) }) return@forEach
            target += key
            value.collectJsonSearchValues(target, depth + 1)
        }

        isJsonArray -> asJsonArray.forEach { it.collectJsonSearchValues(target, depth + 1) }
        isJsonPrimitive -> target += asJsonPrimitive.toString().trim('"')
    }
}

fun String.normalizarBuscaChamado(): String = Normalizer
    .normalize(this, Normalizer.Form.NFD)
    .replace("\\p{Mn}+".toRegex(), "")
    .lowercase()
    .replace("[^a-z0-9]+".toRegex(), " ")
    .trim()
    .replace("\\s+".toRegex(), " ")

private val SENSITIVE_JSON_KEYS =
    setOf("token", "secret", "senha", "password", "hash", "path", "caminho")

private fun br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.searchAliases(): String =
    when (this) {
        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.ABERTO ->
            "novo criado local pendente"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.PACOTE_EXPORTADO ->
            "zip gerado exportado"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.ENVIADO_PARA_EQUIPE ->
            "recebido suporte equipe técnica"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.EM_ANALISE ->
            "triagem analisando análise técnica"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.AGUARDANDO_USUARIO ->
            "aguardando retorno resposta usuário"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.RESPONDIDO_PELO_USUARIO ->
            "retorno enviado usuário respondeu"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ->
            "corrigido aguardando publicação release versão"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ->
            "resolvido aguardando teste validação usuário"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.REABERTO ->
            "reabertura reaberto"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.RESOLVIDO ->
            "fechado concluído encerrado"

        br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado.CANCELADO ->
            "cancelamento cancelado"
    }
