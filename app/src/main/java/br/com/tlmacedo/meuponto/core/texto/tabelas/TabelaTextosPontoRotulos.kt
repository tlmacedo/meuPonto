package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * O tipo de ponto é a própria chave (C-88): o rótulo sai da tela, enviado ao relógio como "último tipo".
 * Delega para o mesmo `rotuloRes()` que as telas usam.
 */
object TabelaTiposPonto : TabelaTextos<TipoPonto>(TipoPonto::class) {
    override fun recurso(chave: TipoPonto): Int = chave.rotuloRes()
}

/**
 * O motivo de edição é a própria chave (C-88): o rótulo entra na observação gravada do ponto editado
 * (`[Editado: …]`), resolvido em português fixo. Delega para o mesmo `rotuloRes()` que as telas usam.
 */
object TabelaMotivosEdicao : TabelaTextos<MotivoEdicao>(MotivoEdicao::class) {
    override fun recurso(chave: MotivoEdicao): Int = chave.rotuloRes()
}

/** Registra as tabelas dos rótulos de ponto no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosPontoRotulosModule {
    @Provides
    @IntoSet
    fun tabelaTiposPonto(): TabelaTextos<*> = TabelaTiposPonto

    @Provides
    @IntoSet
    fun tabelaMotivosEdicao(): TabelaTextos<*> = TabelaMotivosEdicao
}
