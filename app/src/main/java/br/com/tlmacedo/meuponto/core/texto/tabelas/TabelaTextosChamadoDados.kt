package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamadoDados
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros da camada de dados do chamado que chegam à tela: anexos, chamado não localizado e pacote de resposta (C-88). */
object TabelaTextosChamadoDados : TabelaTextos<TextoChamadoDados>(TextoChamadoDados::class) {
    override fun recurso(chave: TextoChamadoDados): Int = when (chave) {
        TextoChamadoDados.ANEXO_ACIMA_DO_LIMITE -> R.string.dom_chamado_dados_anexo_acima_do_limite
        TextoChamadoDados.ANEXO_ULTRAPASSA_LIMITE -> R.string.dom_chamado_dados_anexo_ultrapassa_limite
        TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_AO_ATUALIZAR ->
            R.string.dom_chamado_dados_chamado_nao_encontrado_ao_atualizar
        TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_APOS_ATUALIZACAO ->
            R.string.dom_chamado_dados_chamado_nao_encontrado_apos_atualizacao
        TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_LOCALMENTE ->
            R.string.dom_chamado_dados_chamado_nao_encontrado_localmente
        TextoChamadoDados.CHAMADO_NAO_ENCONTRADO -> R.string.dom_chamado_dados_chamado_nao_encontrado
        TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_AO_APLICAR_RESPOSTA ->
            R.string.dom_chamado_dados_chamado_nao_encontrado_ao_aplicar_resposta
        TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_APOS_APLICAR_RESPOSTA ->
            R.string.dom_chamado_dados_chamado_nao_encontrado_apos_aplicar_resposta
        TextoChamadoDados.CHAMADO_NAO_SINCRONIZADO -> R.string.dom_chamado_dados_chamado_nao_sincronizado
        TextoChamadoDados.ERRO_HTTP -> R.string.dom_chamado_dados_erro_http
        TextoChamadoDados.ARQUIVO_NAO_ABRIU -> R.string.dom_chamado_dados_arquivo_nao_abriu
        TextoChamadoDados.ERRO_LER_ARQUIVO -> R.string.dom_chamado_dados_erro_ler_arquivo
        TextoChamadoDados.PACOTE_EXCEDE_TAMANHO -> R.string.dom_chamado_dados_pacote_excede_tamanho
        TextoChamadoDados.PACOTE_SEM_MANIFESTO -> R.string.dom_chamado_dados_pacote_sem_manifesto
        TextoChamadoDados.PACOTE_CAMINHO_INVALIDO -> R.string.dom_chamado_dados_pacote_caminho_invalido
    }
}

/** Registra a tabela da camada de dados do chamado no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosChamadoDadosModule {
    @Provides
    @IntoSet
    fun tabelaTextosChamadoDados(): TabelaTextos<*> = TabelaTextosChamadoDados
}
