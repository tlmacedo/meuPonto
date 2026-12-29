package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.TextoAssinatura
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Frases da compra de assinatura (C-88). */
object TabelaTextosAssinatura : TabelaTextos<TextoAssinatura>(TextoAssinatura::class) {
    override fun recurso(chave: TextoAssinatura): Int = when (chave) {
        TextoAssinatura.COMPRA_CANCELADA -> R.string.dom_assinatura_compra_cancelada
        TextoAssinatura.SERVICO_INDISPONIVEL -> R.string.dom_assinatura_servico_indisponivel
        TextoAssinatura.BILLING_INDISPONIVEL -> R.string.dom_assinatura_billing_indisponivel
        TextoAssinatura.PRODUTO_INDISPONIVEL -> R.string.dom_assinatura_produto_indisponivel
        TextoAssinatura.PRODUTO_JA_COMPRADO -> R.string.dom_assinatura_produto_ja_comprado
        TextoAssinatura.COMPRA_NAO_ABRIU -> R.string.dom_assinatura_compra_nao_abriu
        TextoAssinatura.COMPRA_FALHOU -> R.string.dom_assinatura_compra_falhou
    }
}

/** Registra a tabela da assinatura no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosAssinaturaModule {
    @Provides
    @IntoSet
    fun tabelaTextosAssinatura(): TabelaTextos<*> = TabelaTextosAssinatura
}
