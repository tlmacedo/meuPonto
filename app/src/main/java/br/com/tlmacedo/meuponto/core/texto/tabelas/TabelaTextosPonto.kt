package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.ponto.TextoPonto
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros e avisos dos casos de uso de ponto: registrar, excluir, apagar de vez e restaurar (C-88). */
object TabelaTextosPonto : TabelaTextos<TextoPonto>(TextoPonto::class) {
    override fun recurso(chave: TextoPonto): Int = when (chave) {
        TextoPonto.OBSERVACAO_OBRIGATORIA_HORA_EXTRA -> R.string.dom_ponto_observacao_obrigatoria_hora_extra
        TextoPonto.REGISTRADA_AS -> R.string.dom_ponto_registrada_as
        TextoPonto.REGISTRADA_AS_COM_CONSIDERADA -> R.string.dom_ponto_registrada_as_com_considerada
        TextoPonto.REGISTRAR_FALHOU -> R.string.dom_ponto_registrar_falhou
        TextoPonto.INTERVALO_MINIMO -> R.string.dom_ponto_intervalo_minimo
        TextoPonto.MOTIVO_EXCLUSAO_OBRIGATORIO -> R.string.dom_ponto_motivo_exclusao_obrigatorio
        TextoPonto.MOTIVO_EXCLUSAO_CURTO -> R.string.dom_ponto_motivo_exclusao_curto
        TextoPonto.EXCLUIR_FALHOU -> R.string.dom_ponto_excluir_falhou
        TextoPonto.NAO_ENCONTRADO -> R.string.dom_ponto_nao_encontrado
        TextoPonto.NAO_ESTA_NA_LIXEIRA -> R.string.dom_ponto_nao_esta_na_lixeira
        TextoPonto.RESTAURACAO_EM_CONFLITO -> R.string.dom_ponto_restauracao_em_conflito
        TextoPonto.FOTO_NAO_RECUPERADA -> R.string.dom_ponto_foto_nao_recuperada
    }
}

/** Registra a tabela dos casos de uso de ponto no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosPontoModule {
    @Provides
    @IntoSet
    fun tabelaTextosPonto(): TabelaTextos<*> = TabelaTextosPonto
}
