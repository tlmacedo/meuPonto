// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/data/notificacao/ExportadorCatalogoEmbutido.kt
package br.com.tlmacedo.meuponto.data.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.time.Instant

/** Gera o `mensagens.json` (schema 1) a partir do catálogo embutido, para publicar no meuponto-splash. */
object ExportadorCatalogoEmbutido {

    fun gerarJson(modelos: List<ModeloMensagemNotificacao>, atualizadoEm: Instant): String {
        val itens = JsonArray()
        modelos.forEach { m ->
            itens.add(JsonObject().apply {
                addProperty("id", m.id)
                addProperty("version", 1)
                addProperty("tipo", m.tipo.name)
                addProperty("tom", m.tom.name)
                addProperty("severidade", m.severidade.name)
                addProperty("titulo", m.titulo.trim())
                addProperty("corpo", m.corpo.trim())
                addProperty("acaoPrincipal", m.acaoPrincipal.name)
                if (m.acaoSecundaria != null) addProperty("acaoSecundaria", m.acaoSecundaria.name)
                addProperty("active", true)
                addProperty("peso", m.peso)
            })
        }
        val raiz = JsonObject().apply {
            addProperty("schemaVersion", 1)
            addProperty("updatedAt", atualizadoEm.toString())
            add("items", itens)
        }
        return GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(raiz)
    }
}
