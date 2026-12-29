package br.com.tlmacedo.meuponto.core.texto

import android.content.Context
import java.io.File

/**
 * Resolvedor para teste que monta ViewModel ou worker à mão: as mesmas tabelas da produção (todo
 * `object … : TabelaTextos<…>` de `core/texto/tabelas/`), sobre o [context] que o teste já entrega à classe
 * testada. Assim a frase de uma `FalhaDominio` e a reserva (`getString`) saem iguais às do app.
 */
fun resolvedorDeTeste(context: Context): ResolvedorTextos = ResolvedorTextos(context, tabelasDeProducao)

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
