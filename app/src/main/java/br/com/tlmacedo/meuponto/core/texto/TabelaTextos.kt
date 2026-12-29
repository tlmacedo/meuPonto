package br.com.tlmacedo.meuponto.core.texto

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import kotlin.reflect.KClass

/**
 * Tabela de um assunto: leva cada chave do domínio ao recurso de texto (C-88). Cada assunto tem a sua, em
 * `core/texto/tabelas/`, registrada no Hilt com `@IntoSet`.
 */
abstract class TabelaTextos<C : ChaveTexto>(val tipo: KClass<C>) {
    /** `@StringRes` ou `@PluralsRes`. `when` exaustivo, sem `else`. */
    abstract fun recurso(chave: C): Int
}
