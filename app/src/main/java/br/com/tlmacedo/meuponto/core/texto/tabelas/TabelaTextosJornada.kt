package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Frases de jornada e de versão de jornada (C-88, PR 3). */
object TabelaTextosJornada : TabelaTextos<TextoJornada>(TextoJornada::class) {
    override fun recurso(chave: TextoJornada): Int = when (chave) {
        TextoJornada.EMPREGO_NAO_ENCONTRADO -> R.string.dom_jornada_emprego_nao_encontrado
        TextoJornada.VERSAO_NAO_ENCONTRADA -> R.string.dom_jornada_versao_nao_encontrada
        TextoJornada.UNICA_VERSAO -> R.string.dom_jornada_unica_versao
        TextoJornada.SOBREPOSICAO_DATAS -> R.string.dom_jornada_sobreposicao_datas
        TextoJornada.ERRO_COM_MENSAGEM -> R.string.dom_jornada_erro_com_mensagem
        TextoJornada.ERRO_DESCONHECIDO -> R.string.dom_jornada_erro_desconhecido
        TextoJornada.SIMULACAO_DIVISOR_FORA_DA_FAIXA -> R.string.dom_jornada_simulacao_divisor_fora_da_faixa
        TextoJornada.SIMULACAO_ADICIONAL_HORA_EXTRA_FORA_DA_FAIXA ->
            R.string.dom_jornada_simulacao_adicional_hora_extra_fora_da_faixa
        TextoJornada.SIMULACAO_ADICIONAL_NOTURNO_FORA_DA_FAIXA ->
            R.string.dom_jornada_simulacao_adicional_noturno_fora_da_faixa
        TextoJornada.PERIODO_COM_FIM -> R.string.dom_jornada_periodo_com_fim
        TextoJornada.PERIODO_EM_DIANTE -> R.string.dom_jornada_periodo_em_diante
        TextoJornada.TITULO -> R.string.dom_jornada_titulo
        TextoJornada.TITULO_COM_DESCRICAO -> R.string.dom_jornada_titulo_com_descricao
        TextoJornada.JORNADA_INVALIDA -> R.string.dom_jornada_jornada_invalida
        TextoJornada.INTERVALO_INVALIDO -> R.string.dom_jornada_intervalo_invalido
        TextoJornada.DIA_INICIO_INVALIDO -> R.string.dom_jornada_dia_inicio_invalido
        TextoJornada.PERIODO_BANCO_INVALIDO -> R.string.dom_jornada_periodo_banco_invalido
        TextoJornada.CARGA_HORARIA_INVALIDA -> R.string.dom_jornada_carga_horaria_invalida
        TextoJornada.TURNO_MAXIMO_INVALIDO -> R.string.dom_jornada_turno_maximo_invalido
        TextoJornada.DATA_FIM_ANTERIOR_INICIO -> R.string.dom_jornada_data_fim_anterior_inicio
    }
}

/** Registra a tabela de jornada no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosJornadaModule {
    @Provides
    @IntoSet
    fun tabelaTextosJornada(): TabelaTextos<*> = TabelaTextosJornada
}
