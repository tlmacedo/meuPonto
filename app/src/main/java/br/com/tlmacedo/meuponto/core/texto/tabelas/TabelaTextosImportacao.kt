package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.importacao.TextoImportacao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros da leitura do extrato do Ponto Fácil (C-88). */
object TabelaTextosImportacao : TabelaTextos<TextoImportacao>(TextoImportacao::class) {
    override fun recurso(chave: TextoImportacao): Int = when (chave) {
        TextoImportacao.ARQUIVO_MUITO_GRANDE -> R.string.dom_importacao_arquivo_muito_grande
        TextoImportacao.ENTRADA_AUSENTE_NO_ZIP -> R.string.dom_importacao_entrada_ausente_no_zip
        TextoImportacao.LEITURA_FALHOU -> R.string.dom_importacao_leitura_falhou
        TextoImportacao.ARQUIVO_NAO_RECONHECIDO -> R.string.dom_importacao_arquivo_nao_reconhecido
    }
}

/** Registra a tabela da importação no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosImportacaoModule {
    @Provides
    @IntoSet
    fun tabelaTextosImportacao(): TabelaTextos<*> = TabelaTextosImportacao
}
