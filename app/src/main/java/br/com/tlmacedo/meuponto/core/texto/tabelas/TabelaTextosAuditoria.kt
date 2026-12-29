package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.usecase.auditoria.TextoAuditoria
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Frases do assunto auditoria: descrição padrão do registro e erro de ciclo de férias sem linha (C-88). */
object TabelaTextosAuditoria : TabelaTextos<TextoAuditoria>(TextoAuditoria::class) {
    override fun recurso(chave: TextoAuditoria): Int = when (chave) {
        TextoAuditoria.DESCRICAO_PADRAO -> R.string.dom_auditoria_descricao_padrao
        TextoAuditoria.CICLO_FERIAS_INEXISTENTE_AO_ATUALIZAR ->
            R.string.dom_auditoria_ciclo_ferias_inexistente_ao_atualizar
    }
}

/**
 * A ação de auditoria é a própria chave: o rótulo entra na descrição padrão do registro, que vai para a
 * busca e para o CSV exportado, fora da tela. Delega para o mesmo `rotuloRes()` que as telas usam.
 */
object TabelaAcoesAuditoria : TabelaTextos<AcaoAuditoria>(AcaoAuditoria::class) {
    override fun recurso(chave: AcaoAuditoria): Int = chave.rotuloRes()
}

/** Registra as tabelas da auditoria no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosAuditoriaModule {
    @Provides
    @IntoSet
    fun tabelaTextosAuditoria(): TabelaTextos<*> = TabelaTextosAuditoria

    @Provides
    @IntoSet
    fun tabelaAcoesAuditoria(): TabelaTextos<*> = TabelaAcoesAuditoria
}
