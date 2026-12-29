package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Regras da CLT, ciclos, venda de dias e documentos de férias (C-88). */
object TabelaTextosFerias : TabelaTextos<TextoFerias>(TextoFerias::class) {
    override fun recurso(chave: TextoFerias): Int = when (chave) {
        TextoFerias.CICLO_INEXISTENTE -> R.string.dom_ferias_ciclo_inexistente
        TextoFerias.CICLO_IGNORADO -> R.string.dom_ferias_ciclo_ignorado
        TextoFerias.FALHA_SALVAR_CICLO -> R.string.dom_ferias_falha_salvar_ciclo
        TextoFerias.FALHA_VINCULAR -> R.string.dom_ferias_falha_vincular
        TextoFerias.FALHA_DEFINIR_VENDA -> R.string.dom_ferias_falha_definir_venda
        TextoFerias.FALHA_REGISTRAR -> R.string.dom_ferias_falha_registrar
        TextoFerias.ERRO_INESPERADO -> R.string.dom_ferias_erro_inesperado
        TextoFerias.AUSENCIA_NAO_ENCONTRADA -> R.string.dom_ferias_ausencia_nao_encontrada
        TextoFerias.VINCULO_SO_FERIAS -> R.string.dom_ferias_vinculo_so_ferias
        TextoFerias.SOBREPOE_OUTRAS_FERIAS -> R.string.dom_ferias_sobrepoe_outras_ferias
        TextoFerias.INTERVALO_INVALIDO -> R.string.dom_ferias_intervalo_invalido
        TextoFerias.PERIODOS_SOBREPOSTOS -> R.string.dom_ferias_periodos_sobrepostos
        TextoFerias.MAXIMO_PERIODOS -> R.string.dom_ferias_maximo_periodos
        TextoFerias.EXCEDE_DIREITO -> R.string.dom_ferias_excede_direito
        TextoFerias.PERIODO_CURTO -> R.string.dom_ferias_periodo_curto
        TextoFerias.FALTA_PERIODO_LONGO -> R.string.dom_ferias_falta_periodo_longo
        TextoFerias.NAO_COMPLETA_RESTANTE -> R.string.dom_ferias_nao_completa_restante
        TextoFerias.INICIO_PROXIMO_DESCANSO -> R.string.dom_ferias_inicio_proximo_descanso
        TextoFerias.VENDA_EXCEDE_LIMITE -> R.string.dom_ferias_venda_excede_limite
        TextoFerias.VENDA_FORA_DO_PRAZO -> R.string.dom_ferias_venda_fora_do_prazo
        TextoFerias.DOCUMENTO_SALVAR_FALHOU -> R.string.dom_ferias_documento_salvar_falhou
        TextoFerias.DOCUMENTO_FERIAS_NAO_ENCONTRADA -> R.string.dom_ferias_documento_ferias_nao_encontrada
        TextoFerias.DOCUMENTO_SO_FERIAS -> R.string.dom_ferias_documento_so_ferias
        TextoFerias.DOCUMENTO_EXCLUIR_FALHOU -> R.string.dom_ferias_documento_excluir_falhou
        TextoFerias.DOCUMENTO_NAO_ENCONTRADO -> R.string.dom_ferias_documento_nao_encontrado
    }
}

/** Registra a tabela de férias no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosFeriasModule {
    @Provides
    @IntoSet
    fun tabelaTextosFerias(): TabelaTextos<*> = TabelaTextosFerias
}
