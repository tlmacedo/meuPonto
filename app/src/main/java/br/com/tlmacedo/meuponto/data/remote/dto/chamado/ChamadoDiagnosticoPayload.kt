package br.com.tlmacedo.meuponto.data.remote.dto.chamado

import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.domain.model.chamado.AndroidRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.AppRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.DispositivoRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.SistemaRelato
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.net.URLConnection

data class ChamadoDiagnosticoHistoricoDto(
    val statusAnterior: String? = null,
    val statusNovo: String,
    val mensagem: String,
    val autor: String,
    val criadoEm: String,
)

data class ChamadoDiagnosticoAnexoDto(
    val nomeArquivo: String,
    val caminhoLocal: String,
    val tamanhoBytes: Long,
    val mimeType: String? = null,
    val sha256: String? = null,
)

/**
 * Espelha o bloco de segurança do antigo manifest.json do protocolo ZIP
 * (tokenSync HMAC + hash do e-mail + sequência anti-replay). Viaja para
 * auditoria/rastreabilidade e compatibilidade com o fallback ZIP — o canal
 * online já é protegido por JWT de device + TLS, então isso não é um novo
 * gate de segurança no backend, só paridade de informação com o formato antigo.
 */
data class ChamadoDiagnosticoSegurancaDto(
    val tokenSync: String,
    val sequenciaSync: Int,
    val usuarioEmailHash: String,
)

/**
 * Identificação do solicitante, exibida no desktop de suporte ("Usuário"/"E-mail").
 * No protocolo ZIP o e-mail viajava só como hash porque o arquivo passava por
 * canais não confiáveis (ex.: WhatsApp); no canal online o payload vai por HTTPS
 * autenticado com JWT do device direto ao backend do suporte, que precisa do
 * contato do solicitante para atendê-lo.
 */
data class ChamadoDiagnosticoUsuarioDto(
    val nome: String,
    val email: String,
)

data class ChamadoDiagnosticoPayload(
    val descricaoOriginal: String,
    val passosParaReproduzir: String? = null,
    val deviceInfo: String? = null,
    val historico: List<ChamadoDiagnosticoHistoricoDto> = emptyList(),
    val anexos: List<ChamadoDiagnosticoAnexoDto> = emptyList(),
    /** Mesmo conteúdo estruturado do bloco "dispositivo" do relato.json do ZIP. */
    val dispositivo: DispositivoRelato? = null,
    val android: AndroidRelato? = null,
    val app: AppRelato? = null,
    val sistema: SistemaRelato? = null,
    /** Log do app, até ~50k chars — mesmo conteúdo do logs.txt do ZIP. */
    val logs: String? = null,
    val seguranca: ChamadoDiagnosticoSegurancaDto? = null,
    /** Solicitante (nome/e-mail), para exibição no desktop de suporte. */
    val usuario: ChamadoDiagnosticoUsuarioDto? = null,
    /** Data/hora de criação do chamado no aparelho (pode diferir do recebimento no backend). */
    val criadoEmDispositivo: String? = null,
)

data class ChamadoAnexoOutboxPayload(
    val caminhoLocal: String,
    val nomeArquivo: String,
    val mimeType: String,
    val tamanhoBytes: Long,
    val sha256: String,
)

fun ChamadoDiagnosticoPayload.toJsonObject(gson: Gson): JsonObject =
    gson.toJsonTree(this).asJsonObject

fun construirDiagnosticoChamado(
    chamado: ChamadoEntity,
    historico: List<HistoricoChamadoEntity>,
    anexosLocais: List<String>,
    hashProvider: (File) -> String?,
    dispositivo: DispositivoRelato? = null,
    android: AndroidRelato? = null,
    app: AppRelato? = null,
    sistema: SistemaRelato? = null,
    logs: String? = null,
    seguranca: ChamadoDiagnosticoSegurancaDto? = null,
    usuario: ChamadoDiagnosticoUsuarioDto? = null,
): ChamadoDiagnosticoPayload {
    val anexos = anexosLocais.mapNotNull { path ->
        val file = File(path)
        if (!file.isFile) return@mapNotNull null

        ChamadoDiagnosticoAnexoDto(
            nomeArquivo = file.name,
            caminhoLocal = file.absolutePath,
            tamanhoBytes = file.length(),
            mimeType = URLConnection.guessContentTypeFromName(file.name),
            sha256 = hashProvider(file),
        )
    }

    return ChamadoDiagnosticoPayload(
        descricaoOriginal = chamado.descricao,
        passosParaReproduzir = chamado.passosParaReproduzir,
        deviceInfo = chamado.deviceInfo,
        dispositivo = dispositivo,
        android = android,
        app = app,
        sistema = sistema,
        logs = logs,
        seguranca = seguranca,
        usuario = usuario,
        criadoEmDispositivo = chamado.criadoEm,
        historico = historico.map {
            ChamadoDiagnosticoHistoricoDto(
                statusAnterior = it.statusAnterior,
                statusNovo = it.statusNovo,
                mensagem = it.mensagem,
                autor = it.autor,
                criadoEm = it.criadoEm,
            )
        },
        anexos = anexos,
    )
}

fun mergeDiagnosticoJson(
    existente: JsonObject?,
    novo: JsonObject?,
): JsonObject? {
    if (existente == null) return novo
    if (novo == null) return existente

    val merged = JsonObject()
    (existente.keySet() + novo.keySet()).forEach { key ->
        val valorNovo = novo.get(key)
        val valorExistente = existente.get(key)
        merged.add(
            key,
            when {
                valorNovo == null || valorNovo.isJsonNull -> valorExistente
                valorNovo.isJsonObject && valorExistente?.isJsonObject == true ->
                    mergeDiagnosticoJson(valorExistente.asJsonObject, valorNovo.asJsonObject)

                valorNovo.isMeaningfulJsonValue() -> valorNovo
                else -> valorExistente
            }
        )
    }
    return merged
}

private fun JsonElement.isMeaningfulJsonValue(): Boolean = when {
    isJsonNull -> false
    isJsonPrimitive -> if (asJsonPrimitive.isString) asString.isNotBlank() else true
    isJsonArray -> asJsonArray.size() > 0
    isJsonObject -> asJsonObject.size() > 0
    else -> true
}

fun parseJsonObjectOrNull(value: String?): JsonObject? =
    value?.takeIf { it.isNotBlank() }?.let {
        runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
    }
