package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.validacao.TextoValidacao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Frases do assunto validação: erros do nome do emprego (C-88). */
object TabelaTextosValidacao : TabelaTextos<TextoValidacao>(TextoValidacao::class) {
    override fun recurso(chave: TextoValidacao): Int = when (chave) {
        TextoValidacao.EMPREGO_NOME_OBRIGATORIO -> R.string.dom_validacao_emprego_nome_obrigatorio
        TextoValidacao.EMPREGO_NOME_CURTO -> R.string.dom_validacao_emprego_nome_curto
        TextoValidacao.EMPREGO_NOME_LONGO -> R.string.dom_validacao_emprego_nome_longo
        TextoValidacao.EMPREGO_NOME_DUPLICADO -> R.string.dom_validacao_emprego_nome_duplicado
    }
}

/** Registra a tabela da validação no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosValidacaoModule {
    @Provides
    @IntoSet
    fun tabelaTextosValidacao(): TabelaTextos<*> = TabelaTextosValidacao
}
