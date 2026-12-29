package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.model.dia.TextoSituacaoDia
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Tipo do dia, subtítulo do resumo e inconsistências de batida do `ResumoDia` (C-88). */
object TabelaTextosSituacaoDia : TabelaTextos<TextoSituacaoDia>(TextoSituacaoDia::class) {
    override fun recurso(chave: TextoSituacaoDia): Int = when (chave) {
        TextoSituacaoDia.DIA_NORMAL -> R.string.dom_situacao_dia_dia_normal
        TextoSituacaoDia.ROTULO_DA_AUSENCIA -> R.string.dom_situacao_dia_rotulo_da_ausencia
        TextoSituacaoDia.FOLGA_SEMANAL -> R.string.dom_situacao_dia_folga_semanal
        TextoSituacaoDia.NENHUM_PONTO_REGISTRADO -> R.string.dom_situacao_dia_nenhum_ponto_registrado
        TextoSituacaoDia.JORNADA_REGISTRADA -> R.string.dom_situacao_dia_jornada_registrada
        TextoSituacaoDia.PERIODO_DE_FERIAS -> R.string.dom_situacao_dia_periodo_de_ferias
        TextoSituacaoDia.FERIADO -> R.string.dom_situacao_dia_feriado
        TextoSituacaoDia.AUSENCIA_POR_ATESTADO -> R.string.dom_situacao_dia_ausencia_por_atestado
        TextoSituacaoDia.AUSENCIA_PARCIAL_POR_DECLARACAO -> R.string.dom_situacao_dia_ausencia_parcial_por_declaracao
        TextoSituacaoDia.DAY_OFF_ABONADO -> R.string.dom_situacao_dia_day_off_abonado
        TextoSituacaoDia.COMPENSACAO_COM_BANCO -> R.string.dom_situacao_dia_compensacao_com_banco
        TextoSituacaoDia.FALTA_JUSTIFICADA -> R.string.dom_situacao_dia_falta_justificada
        TextoSituacaoDia.FALTA_INJUSTIFICADA -> R.string.dom_situacao_dia_falta_injustificada
        TextoSituacaoDia.ENTRADA_AUSENTE -> R.string.dom_situacao_dia_entrada_ausente
        TextoSituacaoDia.RETORNO_INTERVALO_AUSENTE -> R.string.dom_situacao_dia_retorno_intervalo_ausente
        TextoSituacaoDia.SAIDA_INTERVALO_AUSENTE -> R.string.dom_situacao_dia_saida_intervalo_ausente
        TextoSituacaoDia.SAIDA_AUSENTE -> R.string.dom_situacao_dia_saida_ausente
        TextoSituacaoDia.INTERVALO_INVERTIDO -> R.string.dom_situacao_dia_intervalo_invertido
    }
}

/** Registra a tabela da situação do dia no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosSituacaoDiaModule {
    @Provides
    @IntoSet
    fun tabelaTextosSituacaoDia(): TabelaTextos<*> = TabelaTextosSituacaoDia
}
