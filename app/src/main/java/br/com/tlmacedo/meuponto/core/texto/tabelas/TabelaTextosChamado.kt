package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamado
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros dos casos de uso do chamado que chegam à tela: gerar pacote, gerar resposta e importar retorno (C-88). */
object TabelaTextosChamado : TabelaTextos<TextoChamado>(TextoChamado::class) {
    override fun recurso(chave: TextoChamado): Int = when (chave) {
        TextoChamado.USUARIO_NAO_ENCONTRADO -> R.string.dom_chamado_usuario_nao_encontrado
        TextoChamado.RESPOSTA_NAO_PERMITIDA -> R.string.dom_chamado_resposta_nao_permitida
        TextoChamado.SEM_TOKEN_SINCRONIZACAO -> R.string.dom_chamado_sem_token_sincronizacao
        TextoChamado.PACOTE_PARA_DESKTOP -> R.string.dom_chamado_pacote_para_desktop
        TextoChamado.PACOTE_PARA_EQUIPE -> R.string.dom_chamado_pacote_para_equipe
        TextoChamado.TIPO_PACOTE_NAO_SUPORTADO -> R.string.dom_chamado_tipo_pacote_nao_suportado
        TextoChamado.RESPOSTA_CORROMPIDA -> R.string.dom_chamado_resposta_corrompida
        TextoChamado.TIPO_DOCUMENTO_INVALIDO -> R.string.dom_chamado_tipo_documento_invalido
        TextoChamado.VERSAO_PROTOCOLO_NAO_SUPORTADA -> R.string.dom_chamado_versao_protocolo_nao_suportada
        TextoChamado.RESPOSTA_SEM_IDENTIFICADOR -> R.string.dom_chamado_resposta_sem_identificador
        TextoChamado.STATUS_INVALIDO -> R.string.dom_chamado_status_invalido
        TextoChamado.RETORNO_DE_OUTRO_CHAMADO -> R.string.dom_chamado_retorno_de_outro_chamado
        TextoChamado.PACOTE_NAO_CORRESPONDE -> R.string.dom_chamado_pacote_nao_corresponde
        TextoChamado.PACOTE_JA_IMPORTADO -> R.string.dom_chamado_pacote_ja_importado
        TextoChamado.CHAMADO_FECHADO -> R.string.dom_chamado_fechado
    }
}

/**
 * A categoria é a própria chave: o rótulo entra no pacote do chamado (relato e chamado.md), fora da tela.
 * Delega para o mesmo `rotuloRes()` que as telas usam.
 */
object TabelaCategoriasChamado : TabelaTextos<CategoriaChamado>(CategoriaChamado::class) {
    override fun recurso(chave: CategoriaChamado): Int = chave.rotuloRes()
}

/** A prioridade é a própria chave: o rótulo entra no pacote do chamado, como a categoria. */
object TabelaPrioridadesChamado : TabelaTextos<PrioridadeChamado>(PrioridadeChamado::class) {
    override fun recurso(chave: PrioridadeChamado): Int = chave.rotuloRes()
}

/** O status é a própria chave: o rótulo é argumento da frase "não permite resposta (status atual: …)". */
object TabelaStatusChamado : TabelaTextos<StatusChamado>(StatusChamado::class) {
    override fun recurso(chave: StatusChamado): Int = chave.rotuloRes()
}

/** Registra as tabelas do chamado no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosChamadoModule {
    @Provides
    @IntoSet
    fun tabelaTextosChamado(): TabelaTextos<*> = TabelaTextosChamado

    @Provides
    @IntoSet
    fun tabelaCategoriasChamado(): TabelaTextos<*> = TabelaCategoriasChamado

    @Provides
    @IntoSet
    fun tabelaPrioridadesChamado(): TabelaTextos<*> = TabelaPrioridadesChamado

    @Provides
    @IntoSet
    fun tabelaStatusChamado(): TabelaTextos<*> = TabelaStatusChamado
}
