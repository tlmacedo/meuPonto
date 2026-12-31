package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloCurtoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * O tipo de ausência é a própria chave (C-88): o rótulo sai da tela como argumento de outra frase (a situação
 * do dia). Delega para o mesmo `rotuloRes()` que as telas usam. Texto GRAVADO não passa por aqui: quem grava
 * usa `TipoAusencia.descricao`, em português fixo.
 */
object TabelaTiposAusencia : TabelaTextos<TipoAusencia>(TipoAusencia::class) {
    override fun recurso(chave: TipoAusencia): Int = chave.rotuloRes()
}

/** Nome curto do subtipo de folga, argumento de "Folga (…)" (C-88). Delega para o mesmo rótulo que as telas usam. */
object TabelaTiposFolga : TabelaTextos<TipoFolga>(TipoFolga::class) {
    override fun recurso(chave: TipoFolga): Int = chave.rotuloCurtoRes()
}

/** Frases dos casos de uso de ausência: erros, sobreposição e contador de férias (C-88). */
object TabelaTextosAusencia : TabelaTextos<TextoAusencia>(TextoAusencia::class) {
    override fun recurso(chave: TextoAusencia): Int = when (chave) {
        TextoAusencia.FOLGA_COM_SUBTIPO -> R.string.dom_ausencia_folga_com_subtipo
        TextoAusencia.DATA_FIM_ANTERIOR -> R.string.dom_ausencia_erro_data_fim_anterior
        TextoAusencia.ID_NAO_INFORMADO -> R.string.dom_ausencia_erro_id_nao_informado
        TextoAusencia.NAO_ENCONTRADA -> R.string.dom_ausencia_erro_nao_encontrada
        TextoAusencia.PERIODO_FERIAS_INVALIDO -> R.string.dom_ausencia_erro_periodo_ferias_invalido
        TextoAusencia.SALVAR_FALHOU -> R.string.dom_ausencia_erro_salvar_falhou
        TextoAusencia.ATUALIZAR_FALHOU -> R.string.dom_ausencia_erro_atualizar_falhou
        TextoAusencia.ID_INVALIDO -> R.string.dom_ausencia_erro_id_invalido
        TextoAusencia.EXCLUIR_FALHOU -> R.string.dom_ausencia_erro_excluir_falhou
        TextoAusencia.SOBREPOSICAO_COM_DETALHE -> R.string.dom_ausencia_erro_sobreposicao_com_detalhe
        TextoAusencia.SOBREPOSICAO -> R.string.dom_ausencia_erro_sobreposicao
        TextoAusencia.FERIAS_COMECAM_AMANHA -> R.string.dom_ausencia_ferias_comecam_amanha
        TextoAusencia.FERIAS_EM_DIAS -> R.string.dom_ausencia_ferias_em_dias
        TextoAusencia.FERIAS_PERIODO -> R.string.dom_ausencia_ferias_periodo
        TextoAusencia.FERIAS_PERIODO_AQUISITIVO -> R.string.dom_ausencia_ferias_periodo_aquisitivo
    }
}

/** Registra as tabelas de ausência no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosAusenciaModule {
    @Provides
    @IntoSet
    fun tabelaTiposAusencia(): TabelaTextos<*> = TabelaTiposAusencia

    @Provides
    @IntoSet
    fun tabelaTiposFolga(): TabelaTextos<*> = TabelaTiposFolga

    @Provides
    @IntoSet
    fun tabelaTextosAusencia(): TabelaTextos<*> = TabelaTextosAusencia
}
