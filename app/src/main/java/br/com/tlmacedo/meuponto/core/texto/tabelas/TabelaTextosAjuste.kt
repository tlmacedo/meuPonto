package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.TextoAjuste
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros e avisos do ajuste de saldo (C-88). */
object TabelaTextosAjuste : TabelaTextos<TextoAjuste>(TextoAjuste::class) {
    override fun recurso(chave: TextoAjuste): Int = when (chave) {
        TextoAjuste.EXCLUSAO_FALHOU -> R.string.dom_ajuste_exclusao_falhou
        TextoAjuste.VERIFICACAO_INDISPONIVEL -> R.string.dom_ajuste_verificacao_indisponivel
        TextoAjuste.BLOQUEADO_POR_CONCILIACAO -> R.string.dom_ajuste_bloqueado_por_conciliacao
        TextoAjuste.VALOR_ZERO -> R.string.dom_ajuste_valor_zero
        TextoAjuste.JUSTIFICATIVA_OBRIGATORIA -> R.string.dom_ajuste_justificativa_obrigatoria
        TextoAjuste.JUSTIFICATIVA_CURTA -> R.string.dom_ajuste_justificativa_curta
        TextoAjuste.JUSTIFICATIVA_LONGA -> R.string.dom_ajuste_justificativa_longa
        TextoAjuste.DATA_FUTURA -> R.string.dom_ajuste_data_futura
        TextoAjuste.VALOR_ACIMA_DO_LIMITE -> R.string.dom_ajuste_valor_acima_do_limite
        TextoAjuste.EMPREGO_INVALIDO -> R.string.dom_ajuste_emprego_invalido
        TextoAjuste.SALDO_INICIAL_FALHOU -> R.string.dom_ajuste_saldo_inicial_falhou
    }
}

/**
 * O tipo de ajuste é a própria chave: o rótulo entra no PDF do espelho e no registro de auditoria, fora da
 * tela. Delega para o mesmo `rotuloRes()` que as telas usam.
 */
object TabelaTiposAjusteSaldo : TabelaTextos<TipoAjusteSaldo>(TipoAjusteSaldo::class) {
    override fun recurso(chave: TipoAjusteSaldo): Int = chave.rotuloRes()
}

/** Registra as tabelas do ajuste de saldo no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosAjusteModule {
    @Provides
    @IntoSet
    fun tabelaTextosAjuste(): TabelaTextos<*> = TabelaTextosAjuste

    @Provides
    @IntoSet
    fun tabelaTiposAjusteSaldo(): TabelaTextos<*> = TabelaTiposAjusteSaldo
}
