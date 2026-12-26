package br.com.tlmacedo.meuponto.presentation.screen.home

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import io.mockk.every
import io.mockk.mockk
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * [Resources] simulado com os textos reais de `res/values/strings*.xml`, para testes de ViewModel
 * que rodam na JVM pura. Sem Robolectric de propósito: corrotinas que sobram desses testes não
 * podem dividir o mesmo ambiente com as capturas de tela.
 */
internal fun recursosDeArquivo(): Resources {
    val textos = mutableMapOf<Int, String>()
    val plurais = mutableMapOf<Int, Map<String, String>>()
    val listas = mutableMapOf<Int, List<String>>()

    File("src/main/res/values").listFiles { f -> f.name.startsWith("strings") }.orEmpty().forEach { arquivo ->
        val raiz = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(arquivo).documentElement
        raiz.filhos().forEach { no ->
            val nome = no.getAttribute("name").replace('.', '_')
            when (no.tagName) {
                "string" -> textos[id(R.string::class.java, nome)] = desescapar(no.textContent)
                "plurals" -> plurais[id(R.plurals::class.java, nome)] =
                    no.filhos().associate { it.getAttribute("quantity") to desescapar(it.textContent) }
                "string-array" -> listas[id(R.array::class.java, nome)] =
                    no.filhos().map { desescapar(it.textContent) }
            }
        }
    }

    val ptBr = Locale("pt", "BR")
    // Em pt, o Android usa "one" para 0 e 1.
    fun plural(id: Int, quantidade: Int): String {
        val formas = plurais.getValue(id)
        return formas[if (quantidade <= 1) "one" else "other"] ?: formas.getValue("other")
    }
    return mockk {
        every { getString(any()) } answers { textos.getValue(firstArg()) }
        every { getString(any(), *anyVararg()) } answers {
            @Suppress("UNCHECKED_CAST")
            String.format(ptBr, textos.getValue(firstArg()), *(args[1] as Array<Any?>))
        }
        every { getQuantityString(any(), any()) } answers { plural(firstArg(), secondArg()) }
        every { getQuantityString(any(), any(), *anyVararg()) } answers {
            @Suppress("UNCHECKED_CAST")
            String.format(ptBr, plural(firstArg(), secondArg()), *(args[2] as Array<Any?>))
        }
        every { getStringArray(any()) } answers { listas.getValue(firstArg()).toTypedArray() }
    }
}

private fun id(classe: Class<*>, nome: String): Int = classe.getField(nome).getInt(null)

private fun Element.filhos(): List<Element> =
    (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }

/** Aplica as regras de aspas e escapes dos recursos do Android. */
private fun desescapar(bruto: String): String {
    val saida = StringBuilder()
    var entreAspas = false
    var i = 0
    while (i < bruto.length) {
        val c = bruto[i]
        when {
            c == '\\' && i + 1 < bruto.length -> {
                when (val proximo = bruto[++i]) {
                    'n' -> saida.append('\n')
                    't' -> saida.append('\t')
                    'u' -> {
                        saida.append(bruto.substring(i + 1, i + 5).toInt(16).toChar())
                        i += 4
                    }
                    else -> saida.append(proximo)
                }
            }
            c == '"' -> entreAspas = !entreAspas
            c.isWhitespace() && !entreAspas -> {
                if (saida.isNotEmpty() && saida.last() != ' ' && saida.last() != '\n') saida.append(' ')
                while (i + 1 < bruto.length && bruto[i + 1].isWhitespace()) i++
                if (i + 1 >= bruto.length && saida.lastOrNull() == ' ') saida.deleteCharAt(saida.length - 1)
            }
            else -> saida.append(c)
        }
        i++
    }
    return saida.toString()
}
