package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.io.File
import java.text.Normalizer

/** Resultado único por chamado, acompanhado dos campos que justificam a correspondência. */
data class ChamadoSearchResult(
    val chamado: Chamado,
    val score: Int,
    val camposEncontrados: List<String>,
)

private data class ChamadoSearchField(
    val label: String,
    val text: String,
    val weight: Int,
)

/**
 * Pesquisa local tolerante a acentos e múltiplos termos. Todos os termos precisam existir
 * no documento do chamado, ainda que apareçam em campos diferentes.
 */
fun pesquisarChamados(
    chamados: List<Chamado>,
    historicos: Map<Long, List<HistoricoChamado>>,
    query: String,
): List<ChamadoSearchResult> {
    val normalizedQuery = query.normalizarBuscaChamado()
    if (normalizedQuery.isBlank()) return emptyList()

    val terms = normalizedQuery.split(' ').filter { it.isNotBlank() }.distinct()
    return chamados.mapNotNull { chamado ->
        val fields = chamado.camposPesquisaveis(historicos[chamado.id].orEmpty())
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
                .map { it.label }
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
): List<ChamadoSearchField> = buildList {
    fun addField(label: String, value: Any?, weight: Int) {
        value?.toString()?.takeIf { it.isNotBlank() }
            ?.let { add(ChamadoSearchField(label, it, weight)) }
    }

    addField(
        "Identificador",
        listOfNotNull(identificador, codigoPublico, remoteId).joinToString(" "),
        1_000
    )
    addField("Título", titulo, 900)
    addField("Descrição", descricao, 780)
    addField("Passos para reproduzir", passosParaReproduzir, 740)
    addField("Resposta da equipe", resposta, 700)

    val analysisText = analiseTecnicaJson.flattenJsonForSearch()
    addField("Análise técnica", analysisText, 680)

    historico.forEach { item ->
        addField(
            "Histórico",
            listOfNotNull(
                item.mensagem,
                item.autor,
                item.statusAnterior?.name,
                item.statusAnterior?.label,
                item.statusNovo.name,
                item.statusNovo.label,
                UserDateTimeFormatter.formatDateTime(item.criadoEm),
            ).joinToString(" "),
            650,
        )
    }

    addField("Categoria", "${categoria.name} ${categoria.label}", 540)
    addField(
        "Status",
        "${status.name} ${status.label} ${status.searchAliases()}",
        540,
    )
    addField("Prioridade", "${prioridade.name} ${prioridade.label}", 520)
    addField("Solicitante", "$usuarioNome $usuarioEmail", 480)
    addField("Dispositivo", deviceInfo.flattenJsonForSearch().ifBlank { deviceInfo.orEmpty() }, 460)
    addField("Anexos", anexos.orEmpty().joinToString(" ") { File(it).name }, 450)
    addField(
        "Versão da solução",
        listOfNotNull(solucaoDisponivelVersionName, solucaoDisponivelVersionCode).joinToString(" "),
        450,
    )
    addField(
        "Avaliação",
        listOfNotNull(avaliacaoNota?.nota, avaliacaoComentario).joinToString(" "),
        420,
    )
    addField(
        "Datas",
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
        "Sincronização",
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
