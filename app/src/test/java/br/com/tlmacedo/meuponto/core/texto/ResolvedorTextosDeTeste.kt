package br.com.tlmacedo.meuponto.core.texto

import android.content.Context
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import io.mockk.every
import io.mockk.mockk
import java.io.File

/**
 * Resolvedor para teste que monta ViewModel ou worker à mão: as mesmas tabelas da produção (todo
 * `object … : TabelaTextos<…>` de `core/texto/tabelas/`) sobre textos reais em pt-BR. Assim a frase de uma
 * `FalhaDominio` e a reserva (`getString`) saem iguais às do app, nunca o que um mock devolveria.
 *
 * Teste na JVM pura: sem argumento (lê `res/values/strings*.xml`). Teste Robolectric: passe a aplicação.
 */
fun resolvedorDeTeste(context: Context = contextoComTextosPtBr()): ResolvedorTextos =
    ResolvedorTextos(context, tabelasDeProducao)

/** `Context` simulado que só sabe ler os textos reais do app (`getString` e `resources`). */
private fun contextoComTextosPtBr(): Context {
    val recursos = recursosDeArquivo()
    return mockk {
        every { resources } returns recursos
        every { getString(any()) } answers { recursos.getString(firstArg()) }
        every { getString(any(), *anyVararg()) } answers {
            @Suppress("UNCHECKED_CAST")
            recursos.getString(firstArg(), *(args[1] as Array<Any?>))
        }
    }
}

private val tabelasDeProducao: Set<TabelaTextos<*>> by lazy {
    val pasta = File("src/main/java/br/com/tlmacedo/meuponto/core/texto/tabelas")
    val declaracao = Regex("""object\s+(\w+)\s*:\s*TabelaTextos<""")
    val tabelas = pasta.listFiles().orEmpty()
        .flatMap { arquivo -> declaracao.findAll(arquivo.readText()).map { it.groupValues[1] }.toList() }
        .map { nome ->
            Class.forName("br.com.tlmacedo.meuponto.core.texto.tabelas.$nome").getField("INSTANCE").get(null) as TabelaTextos<*>
        }
        .toSet()
    // Lista vazia esconderia a frase de toda FalhaDominio atrás do texto genérico: melhor falhar aqui.
    check(tabelas.isNotEmpty()) { "nenhuma tabela achada em $pasta: o caminho mudou?" }
    tabelas
}
