// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/notificacao/CatalogoMensagensParser.kt
package br.com.tlmacedo.meuponto.data.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagem
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.Instant
import java.time.format.DateTimeParseException

/** Mensagem do catálogo remoto, com os campos de disponibilidade. */
data class MensagemRemota(
    val modelo: ModeloMensagemNotificacao,
    val version: Int,
    val active: Boolean,
    val minAppVersionCode: Int?,
    val maxAppVersionCode: Int?,
    val startsAt: Instant?,
    val endsAt: Instant?
) {
    /** Ativa, dentro da janela (início inclusive, fim exclusivo) e da faixa de versões do app. */
    fun disponivel(agora: Instant, versionCode: Int): Boolean =
        active &&
                (minAppVersionCode == null || versionCode >= minAppVersionCode) &&
                (maxAppVersionCode == null || versionCode <= maxAppVersionCode) &&
                (startsAt == null || !agora.isBefore(startsAt)) &&
                (endsAt == null || agora.isBefore(endsAt))
}

data class CatalogoRemoto(
    val schemaVersion: Int,
    val updatedAt: String?,
    val mensagens: List<MensagemRemota>,
    val descartadas: List<String>
)

sealed interface ResultadoParse {
    data class Ok(val catalogo: CatalogoRemoto) : ResultadoParse
    data class Rejeitado(val motivo: String) : ResultadoParse
}

/**
 * Valida e converte o `mensagens.json` publicado no `meuponto-splash`.
 *
 * É defensivo: um item inválido é descartado (e listado em [CatalogoRemoto.descartadas]) sem afetar
 * os demais; o arquivo inteiro só é rejeitado se não for JSON de objeto, passar do tamanho máximo,
 * não tiver `items` ou tiver `schemaVersion` maior que o suportado.
 */
object CatalogoMensagensParser {
    const val SCHEMA_SUPORTADO = 1
    const val TAMANHO_MAXIMO_BYTES = 512 * 1024
    const val TITULO_MAX = 80
    const val CORPO_MAX = 300
    const val PESO_MAX = 100

    val VARIAVEIS_CONHECIDAS: Set<String> = setOf(
        "nome", "horarioEntrada", "horarioSaidaIntervalo", "horarioVoltaIntervalo", "horarioSaida",
        "minutos", "saldoDia", "saldoBanco", "tempoTrabalhado", "tempoRestante", "tempoIntervalo",
        "limiteTurnoSemIntervalo", "limiteJornadaDia", "tempoDescansoEntreJornadas",
        "proximaEntradaPermitida", "empresaApelido"
    )

    private val regexVariavel = Regex("\\{([^{}]*)\\}")
    private val regexId = Regex("[A-Za-z0-9_.-]{1,80}")

    /** Nunca lança: qualquer falha inesperada vira [ResultadoParse.Rejeitado]. */
    fun parse(json: String): ResultadoParse =
        try {
            parseInterno(json)
        } catch (e: Exception) {
            ResultadoParse.Rejeitado(textoTecnico("erro inesperado"))
        } catch (e: StackOverflowError) {
            ResultadoParse.Rejeitado(textoTecnico("erro inesperado"))
        }

    private fun parseInterno(json: String): ResultadoParse {
        if (json.toByteArray(Charsets.UTF_8).size > TAMANHO_MAXIMO_BYTES) {
            return ResultadoParse.Rejeitado(textoTecnico("arquivo maior que o limite"))
        }
        val raiz = try {
            JsonParser.parseString(json).asJsonObject
        } catch (e: Exception) {
            return ResultadoParse.Rejeitado(textoTecnico("JSON inválido"))
        }
        // Ausente (ou null) equivale a 1; se presente, precisa ser inteiro >= 1.
        val schema = if (raiz.ausente("schemaVersion")) {
            1
        } else {
            raiz.inteiro("schemaVersion")?.takeIf { it >= 1 }
                ?: return ResultadoParse.Rejeitado(textoTecnico("schemaVersion inválido"))
        }
        if (schema > SCHEMA_SUPORTADO) {
            return ResultadoParse.Rejeitado(textoTecnico("schemaVersion $schema maior que o suportado"))
        }
        val items = raiz.get("items")
        if (items == null || !items.isJsonArray) {
            return ResultadoParse.Rejeitado(textoTecnico("sem lista de items"))
        }

        val convertidas = mutableListOf<MensagemRemota>()
        val descartadas = mutableListOf<String>()
        items.asJsonArray.forEachIndexed { indice, elemento ->
            try {
                if (!elemento.isJsonObject) invalido(textoTecnico("item não é objeto"))
                convertidas += converter(elemento.asJsonObject)
            } catch (e: IllegalArgumentException) {
                descartadas += textoTecnico("item $indice: ${e.message}")
            }
        }

        val unicas = convertidas
            .groupBy { it.modelo.id }
            .map { (id, grupo) ->
                if (grupo.size > 1) descartadas += textoTecnico("id duplicado $id: mantida a maior version")
                grupo.maxBy { it.version }
            }

        return ResultadoParse.Ok(
            CatalogoRemoto(
                schemaVersion = schema,
                updatedAt = raiz.texto("updatedAt"),
                mensagens = unicas,
                descartadas = descartadas
            )
        )
    }

    private fun converter(o: JsonObject): MensagemRemota {
        val id = o.texto("id")?.trim().orEmpty()
        if (!regexId.matches(id)) invalido(textoTecnico("id inválido"))

        val tipo = TipoNotificacaoPonto.entries.firstOrNull { it.name == o.texto("tipo") }
            ?: invalido(textoTecnico("tipo desconhecido"))
        val tom = TomMensagem.from(o.texto("tom")) ?: invalido(textoTecnico("tom desconhecido"))
        val severidade = SeveridadeNotificacao.entries.firstOrNull {
            it.name.equals(o.texto("severidade")?.trim(), ignoreCase = true)
        } ?: invalido(textoTecnico("severidade desconhecida"))
        // Aviso (ALERTA/CRITICA) pode ter qualquer tom. Apps antigos descartam o item que não entendem;
        // o modo "Sérias" filtra só SERIO, então quem escolheu Sérias nunca vê piada em aviso.

        val titulo = o.texto("titulo")?.trim().orEmpty()
        val corpo = o.texto("corpo")?.trim().orEmpty()
        if (titulo.isBlank() || titulo.length > TITULO_MAX) invalido(textoTecnico("titulo vazio ou maior que $TITULO_MAX"))
        if (corpo.isBlank() || corpo.length > CORPO_MAX) invalido(textoTecnico("corpo vazio ou maior que $CORPO_MAX"))
        validarTexto(titulo, "titulo")
        validarTexto(corpo, "corpo")

        val acaoPrincipal = AcaoNotificacao.entries.firstOrNull { it.name == o.texto("acaoPrincipal") }
            ?: invalido(textoTecnico("acaoPrincipal desconhecida"))
        val acaoSecundaria = if (o.ausente("acaoSecundaria")) {
            null
        } else {
            AcaoNotificacao.entries.firstOrNull { it.name == o.texto("acaoSecundaria") }
                ?: invalido(textoTecnico("acaoSecundaria desconhecida"))
        }

        val peso = if (o.ausente("peso")) 1 else (o.inteiro("peso") ?: invalido(textoTecnico("peso inválido")))
        if (peso !in 1..PESO_MAX) invalido(textoTecnico("peso fora de 1..$PESO_MAX"))
        val version = if (o.ausente("version")) 1 else (o.inteiro("version") ?: invalido(textoTecnico("version inválida")))
        if (version < 1) invalido(textoTecnico("version menor que 1"))
        val active = if (o.ausente("active")) true else (o.booleano("active") ?: invalido(textoTecnico("active inválido")))

        return MensagemRemota(
            modelo = ModeloMensagemNotificacao(
                tipo = tipo,
                titulo = titulo,
                corpo = corpo,
                severidade = severidade,
                acaoPrincipal = acaoPrincipal,
                acaoSecundaria = acaoSecundaria,
                id = id,
                tom = tom,
                peso = peso
            ),
            version = version,
            active = active,
            minAppVersionCode = o.inteiroOpcional("minAppVersionCode"),
            maxAppVersionCode = o.inteiroOpcional("maxAppVersionCode"),
            startsAt = o.instanteOpcional("startsAt"),
            endsAt = o.instanteOpcional("endsAt")
        )
    }

    private fun validarTexto(texto: String, campo: String) {
        regexVariavel.findAll(texto).forEach {
            if (it.groupValues[1] !in VARIAVEIS_CONHECIDAS) {
                invalido(textoTecnico("variável desconhecida em $campo: {${it.groupValues[1]}}"))
            }
        }
        if (regexVariavel.replace(texto, "").any { it == '{' || it == '}' }) {
            invalido(textoTecnico("chave solta em $campo"))
        }
    }

    private fun invalido(motivo: String): Nothing = throw IllegalArgumentException(motivo)

    private fun JsonObject.ausente(nome: String): Boolean = get(nome) == null || get(nome).isJsonNull

    private fun JsonObject.texto(nome: String): String? {
        val e = get(nome) ?: return null
        return if (e.isJsonPrimitive && e.asJsonPrimitive.isString) e.asString else null
    }

    private fun JsonObject.inteiro(nome: String): Int? {
        val e = get(nome) ?: return null
        if (!e.isJsonPrimitive || !e.asJsonPrimitive.isNumber) return null
        return try { e.asBigDecimal.intValueExact() } catch (ex: ArithmeticException) { null } catch (ex: NumberFormatException) { null }
    }

    private fun JsonObject.booleano(nome: String): Boolean? {
        val e = get(nome) ?: return null
        return if (e.isJsonPrimitive && e.asJsonPrimitive.isBoolean) e.asBoolean else null
    }

    private fun JsonObject.inteiroOpcional(nome: String): Int? =
        if (ausente(nome)) null else (inteiro(nome) ?: invalido(textoTecnico("$nome inválido")))

    private fun JsonObject.instanteOpcional(nome: String): Instant? {
        if (ausente(nome)) return null
        val texto = texto(nome) ?: invalido(textoTecnico("$nome inválido"))
        return try { Instant.parse(texto) } catch (e: DateTimeParseException) { invalido(textoTecnico("$nome inválido")) }
    }
}
