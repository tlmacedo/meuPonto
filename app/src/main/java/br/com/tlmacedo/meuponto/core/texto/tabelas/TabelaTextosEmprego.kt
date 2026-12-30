package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TextoEmprego
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros dos casos de uso de emprego (C-88, PR 22). */
object TabelaTextosEmprego : TabelaTextos<TextoEmprego>(TextoEmprego::class) {
    override fun recurso(chave: TextoEmprego): Int = when (chave) {
        TextoEmprego.ARQUIVAR_FALHOU -> R.string.dom_emprego_arquivar_falhou
        TextoEmprego.DESARQUIVAR_FALHOU -> R.string.dom_emprego_desarquivar_falhou
        TextoEmprego.ATUALIZAR_FALHOU -> R.string.dom_emprego_atualizar_falhou
        TextoEmprego.CRIAR_FALHOU -> R.string.dom_emprego_criar_falhou
        TextoEmprego.EXCLUIR_FALHOU -> R.string.dom_emprego_excluir_falhou
        TextoEmprego.OBTER_ATIVO_FALHOU -> R.string.dom_emprego_obter_ativo_falhou
        TextoEmprego.OBTER_FALHOU -> R.string.dom_emprego_obter_falhou
        TextoEmprego.TROCAR_ATIVO_FALHOU -> R.string.dom_emprego_trocar_ativo_falhou
    }
}

/** Registra a tabela de emprego no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosEmpregoModule {
    @Provides
    @IntoSet
    fun tabelaTextosEmprego(): TabelaTextos<*> = TabelaTextosEmprego
}
