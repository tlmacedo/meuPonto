package br.com.tlmacedo.meuponto.core.texto

import android.content.Context
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.texto.paraLog
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import timber.log.Timber

/**
 * Resolve a frase de um [TextoDominio] nos recursos do [context] (C-88). ViewModel, worker e receiver
 * injetam esta classe; o domínio injeta [Textos].
 */
class ResolvedorTextos(private val context: Context, tabelas: Set<TabelaTextos<*>>) : Textos {

    private val tabelas: List<TabelaTextos<*>> = tabelas.toList()

    override fun de(texto: TextoDominio): String {
        val recurso = recursoDe(texto.chave)
        if (recurso == null) {
            // Não derruba o app nem mostra a chave técnica na tela: a chave vai só para o log e a pessoa vê uma
            // frase genérica no idioma do app. O teste de guardas impede que uma chave fique sem tabela.
            Timber.e("evento=texto_sem_tabela chave=%s", texto.paraLog())
            return context.getString(R.string.texto_dominio_sem_tabela)
        }
        // Texto aninhado é resolvido antes de entrar no formato.
        val args = texto.args.map { if (it is TextoDominio) de(it) else it }.toTypedArray()
        val quantidade = texto.quantidade
        return when {
            // Sem argumento não há formatação, igual ao getString(id) que as telas já usam.
            quantidade != null && args.isEmpty() ->
                context.resources.getQuantityString(recurso, formaPlural(quantidade))
            quantidade != null -> context.resources.getQuantityString(recurso, formaPlural(quantidade), *args)
            args.isEmpty() -> context.getString(recurso)
            else -> context.getString(recurso, *args)
        }
    }

    override fun deFalha(erro: Throwable): String? =
        if (erro is FalhaDominio) de(erro.texto) else erro.message

    /** FalhaDominio: frase da chave. Outra exceção: `erro.message ?: getString(reserva)`, igual a hoje. */
    fun mensagem(erro: Throwable, @StringRes reserva: Int): String =
        deFalha(erro) ?: context.getString(reserva)

    private fun recursoDe(chave: ChaveTexto): Int? {
        val tabela = tabelas.firstOrNull { it.tipo.isInstance(chave) } ?: return null
        // A tabela foi escolhida pelo tipo da chave: a conversão é segura.
        @Suppress("UNCHECKED_CAST")
        return (tabela as TabelaTextos<ChaveTexto>).recurso(chave)
    }
}
