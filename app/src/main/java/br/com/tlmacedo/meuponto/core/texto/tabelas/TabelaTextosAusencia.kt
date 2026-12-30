package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * O tipo de ausência é a própria chave (C-88): o rótulo sai da tela como argumento de outra frase (a situação
 * do dia). Delega para o mesmo `rotuloRes()` que as telas usam. Texto GRAVADO não passa por aqui: quem grava
 * usa `TipoAusencia.descricao`, em português fixo.
 */
object TabelaTiposAusencia : TabelaTextos<TipoAusencia>(TipoAusencia::class) {
    override fun recurso(chave: TipoAusencia): Int = chave.rotuloRes()
}

/** Registra a tabela dos tipos de ausência no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosAusenciaModule {
    @Provides
    @IntoSet
    fun tabelaTiposAusencia(): TabelaTextos<*> = TabelaTiposAusencia
}
