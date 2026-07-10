package br.com.tlmacedo.meuponto.data.remote.dto.chamado

import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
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

data class ChamadoDiagnosticoPayload(
    val descricaoOriginal: String,
    val passosParaReproduzir: String? = null,
    val deviceInfo: String? = null,
    val historico: List<ChamadoDiagnosticoHistoricoDto> = emptyList(),
    val anexos: List<ChamadoDiagnosticoAnexoDto> = emptyList(),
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
