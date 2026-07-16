package br.com.tlmacedo.meuponto.data.service.chamado

import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoManifestoAnexoRemotoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoSyncRequest
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import java.io.File
import java.net.URLConnection
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class EstadoIntegridadeLocal { PENDENTE, VERIFICADO, DIVERGENTE, LEGADO, INDISPONIVEL }

data class ResultadoIntegridadeV2(
    val estado: EstadoIntegridadeLocal,
    val detalhe: String,
    val hashPacoteLocal: String?,
    val hashDiagnosticoLocal: String?,
    val manifestoConfere: Boolean,
)

@Singleton
class ChamadoIntegridadeV2 @Inject constructor(
    private val gson: Gson,
) {
    fun validar(
        requestOriginal: CriarChamadoSyncRequest?,
        anexosLocais: List<File>,
        versaoIntegridade: Int?,
        estadoIntegridade: String?,
        hashPacoteRemoto: String?,
        hashDiagnosticoRemoto: String?,
        manifestoRemoto: List<ChamadoManifestoAnexoRemotoDto>,
        totalAnexosUsuario: Int?,
    ): ResultadoIntegridadeV2 {
        if (estadoIntegridade == "LEGADO_NAO_VERIFICAVEL" || versaoIntegridade == null) {
            return ResultadoIntegridadeV2(
                EstadoIntegridadeLocal.LEGADO,
                "Chamado legado não verificável pelo contrato v2.",
                null,
                null,
                false,
            )
        }
        if (versaoIntegridade != 2 || estadoIntegridade != "VERIFICAVEL_V2") {
            return ResultadoIntegridadeV2(
                EstadoIntegridadeLocal.INDISPONIVEL,
                "Contrato remoto não suportado.",
                null,
                null,
                false,
            )
        }
        if (requestOriginal == null) {
            return ResultadoIntegridadeV2(
                EstadoIntegridadeLocal.INDISPONIVEL,
                "Payload original de criação não está disponível localmente.",
                null,
                null,
                false,
            )
        }

        val manifestoLocal = anexosLocais.filter(File::isFile).map(::manifestoLocal)
            .sortedWith(comparadorManifesto)
        val remoto = manifestoRemoto
            .filter { it.origem == null || it.origem.equals("MOBILE", true) }
            .map {
                Manifesto(
                    normalizarTexto(it.nomeNormalizado),
                    normalizarMime(it.mimeTypeNormalizado),
                    it.tamanhoBytes,
                    it.checksumSha256.trim().lowercase(Locale.ROOT),
                )
            }
            .sortedWith(comparadorManifesto)

        val manifestoConfere =
            (totalAnexosUsuario ?: remoto.size) == manifestoLocal.size && remoto == manifestoLocal
        val hashDiagnosticoLocal = requestOriginal.diagnostico?.let {
            sha256(canonicalizarElemento(it).toString())
        }
        val diagnosticoConfere = when {
            requestOriginal.diagnostico == null -> hashDiagnosticoRemoto == null
            hashDiagnosticoRemoto == null -> false
            else -> hashDiagnosticoLocal.equals(hashDiagnosticoRemoto, true)
        }
        val hashPacoteLocal = sha256(serializarPacote(requestOriginal, manifestoLocal))
        val pacoteConfere = hashPacoteRemoto != null &&
                hashPacoteLocal.equals(hashPacoteRemoto, true)

        val estado = if (manifestoConfere && diagnosticoConfere && pacoteConfere) {
            EstadoIntegridadeLocal.VERIFICADO
        } else {
            EstadoIntegridadeLocal.DIVERGENTE
        }
        val detalhe = buildList {
            if (!pacoteConfere) add("hashPacoteMobile divergente")
            if (!diagnosticoConfere) add("hashDiagnostico divergente")
            if (!manifestoConfere) add("manifesto de anexos divergente")
        }.ifEmpty { listOf("Integridade v2 confirmada.") }.joinToString("; ")

        return ResultadoIntegridadeV2(
            estado,
            detalhe,
            hashPacoteLocal,
            hashDiagnosticoLocal,
            manifestoConfere,
        )
    }

    fun serializarPacote(
        request: CriarChamadoSyncRequest,
        manifesto: List<Manifesto>,
    ): String = JsonObject().apply {
        addProperty("versaoIntegridade", 2)
        addNullableString("codigoLocal", request.codigoLocal)
        addProperty("protocoloVersao", request.protocoloVersao)
        addProperty("titulo", normalizarTexto(request.titulo))
        addProperty("descricao", normalizarTexto(request.descricao))
        addProperty("categoria", normalizarTexto(request.categoria).uppercase(Locale.ROOT))
        addProperty("prioridade", normalizarTexto(request.prioridade).uppercase(Locale.ROOT))
        addProperty("usuarioDispositivo", normalizarTexto(request.dispositivo.idLocal))
        addNullableString("appVersao", request.app?.versao)
        if (request.app?.build == null) add("appBuild", JsonNull.INSTANCE)
        else addProperty("appBuild", request.app.build)
        addNullableString("androidVersao", request.dispositivo.android)
        addNullableString("modeloDispositivo", request.dispositivo.modelo)
        add("diagnostico", request.diagnostico?.let(::canonicalizarElemento) ?: JsonNull.INSTANCE)
        add("manifestoAnexosUsuario", JsonArray().apply {
            manifesto.sortedWith(comparadorManifesto).forEach { anexo ->
                add(JsonObject().apply {
                    addProperty("nomeNormalizado", normalizarTexto(anexo.nomeNormalizado))
                    addProperty("mimeTypeNormalizado", normalizarMime(anexo.mimeTypeNormalizado))
                    addProperty("tamanhoBytes", anexo.tamanhoBytes)
                    addProperty("checksumSha256", anexo.checksumSha256.lowercase(Locale.ROOT))
                    addProperty("origem", "MOBILE")
                })
            }
        })
    }.toString()

    fun canonicalizarElemento(elemento: JsonElement): JsonElement = when {
        elemento.isJsonObject -> JsonObject().apply {
            elemento.asJsonObject.entrySet().sortedBy { it.key }.forEach { (k, v) ->
                add(k, canonicalizarElemento(v))
            }
        }

        elemento.isJsonArray -> JsonArray().apply {
            elemento.asJsonArray.forEach { add(canonicalizarElemento(it)) }
        }

        elemento.isJsonNull -> JsonNull.INSTANCE
        elemento.isJsonPrimitive -> elemento.asJsonPrimitive.let { primitivo ->
            when {
                primitivo.isString -> JsonPrimitive(
                    Normalizer.normalize(primitivo.asString.trim(), Normalizer.Form.NFC)
                )

                primitivo.isBoolean -> JsonPrimitive(primitivo.asBoolean)
                primitivo.isNumber -> JsonParser.parseString(primitivo.toString())
                else -> JsonPrimitive(primitivo.asString)
            }
        }

        else -> elemento
    }

    private fun manifestoLocal(file: File) = Manifesto(
        normalizarTexto(file.name),
        normalizarMime(
            URLConnection.guessContentTypeFromName(file.name) ?: "application/octet-stream"
        ),
        file.length(),
        sha256(file.readBytes()),
    )

    private fun JsonObject.addNullableString(nome: String, valor: String?) {
        if (valor == null) add(nome, JsonNull.INSTANCE)
        else addProperty(nome, normalizarTexto(valor))
    }

    private fun normalizarTexto(valor: String): String =
        Normalizer.normalize(valor.trim(), Normalizer.Form.NFC)

    private fun normalizarMime(valor: String): String =
        normalizarTexto(valor).lowercase(Locale.ROOT)

    private fun sha256(valor: String): String = sha256(valor.toByteArray(Charsets.UTF_8))

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    data class Manifesto(
        val nomeNormalizado: String,
        val mimeTypeNormalizado: String,
        val tamanhoBytes: Long,
        val checksumSha256: String,
    )

    companion object {
        private val comparadorManifesto = compareBy<Manifesto>(
            { it.checksumSha256 },
            { it.nomeNormalizado },
            { it.tamanhoBytes },
            { it.mimeTypeNormalizado },
        )
    }
}
