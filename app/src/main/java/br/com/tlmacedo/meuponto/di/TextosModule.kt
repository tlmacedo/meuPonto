package br.com.tlmacedo.meuponto.di

import android.content.Context
import android.content.res.Configuration
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.texto.PtBrFixo
import br.com.tlmacedo.meuponto.domain.texto.Textos
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import java.util.Locale
import javax.inject.Singleton

/** Textos do domínio (C-88): junta as tabelas de cada assunto e entrega quem resolve as frases. */
@Module
@InstallIn(SingletonComponent::class)
abstract class TextosModule {

    /** Cada assunto acrescenta a sua tabela com `@IntoSet`, no próprio arquivo de `core/texto/tabelas/`. */
    @Multibinds
    abstract fun tabelas(): Set<TabelaTextos<*>>

    @Binds
    abstract fun textos(resolvedor: ResolvedorTextos): Textos

    companion object {
        @Provides
        @Singleton
        fun resolvedor(
            @ApplicationContext c: Context,
            t: Set<@JvmSuppressWildcards TabelaTextos<*>>
        ): ResolvedorTextos = ResolvedorTextos(c, t)

        /** Mesmo resolvedor sobre `c.createConfigurationContext(…)` com `Locale("pt", "BR")`. */
        @Provides
        @Singleton
        @PtBrFixo
        fun ptBrFixo(
            @ApplicationContext c: Context,
            t: Set<@JvmSuppressWildcards TabelaTextos<*>>
        ): Textos {
            val configuracao = Configuration(c.resources.configuration)
            configuracao.setLocale(Locale.forLanguageTag("pt-BR"))
            return ResolvedorTextos(c.createConfigurationContext(configuracao), t)
        }
    }
}
