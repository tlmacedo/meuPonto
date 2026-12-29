package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.TextoRelatorio
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Textos dos relatórios que saem do app (C-88): títulos, erros, linhas do CSV e "Compartilhar o dia". */
object TabelaTextosRelatorio : TabelaTextos<TextoRelatorio>(TextoRelatorio::class) {
    override fun recurso(chave: TextoRelatorio): Int = when (chave) {
        TextoRelatorio.TITULO_ESPELHO -> R.string.dom_relatorio_titulo_espelho
        TextoRelatorio.TITULO_ESPELHO_PERIODO_RH -> R.string.dom_relatorio_titulo_espelho_periodo_rh
        TextoRelatorio.TITULO_ESPELHO_CICLO_BANCO -> R.string.dom_relatorio_titulo_espelho_ciclo_banco
        TextoRelatorio.TITULO_RESUMO_PERIODO -> R.string.dom_relatorio_titulo_resumo_periodo
        TextoRelatorio.ERRO_SEM_JORNADA_VIGENTE -> R.string.dom_relatorio_erro_sem_jornada_vigente
        TextoRelatorio.ERRO_BANCO_NAO_HABILITADO -> R.string.dom_relatorio_erro_banco_nao_habilitado
        TextoRelatorio.ERRO_INICIO_CICLO_NAO_CONFIGURADO -> R.string.dom_relatorio_erro_inicio_ciclo_nao_configurado
        TextoRelatorio.ERRO_PERIODO_CICLO_NAO_CONFIGURADO -> R.string.dom_relatorio_erro_periodo_ciclo_nao_configurado
        TextoRelatorio.ERRO_REFERENCIA_ANTES_DO_CICLO -> R.string.dom_relatorio_erro_referencia_antes_do_ciclo
        TextoRelatorio.ERRO_DATA_FINAL_ANTERIOR -> R.string.dom_relatorio_erro_data_final_anterior
        TextoRelatorio.SEM_REGISTRO -> R.string.dom_relatorio_sem_registro
        TextoRelatorio.SEM_JUSTIFICATIVA -> R.string.dom_relatorio_sem_justificativa
        TextoRelatorio.CSV_LINHA_RELATORIO -> R.string.dom_relatorio_csv_linha_relatorio
        TextoRelatorio.CSV_LINHA_TIPO -> R.string.dom_relatorio_csv_linha_tipo
        TextoRelatorio.CSV_LINHA_PERIODO -> R.string.dom_relatorio_csv_linha_periodo
        TextoRelatorio.CSV_LINHA_GERADO_EM -> R.string.dom_relatorio_csv_linha_gerado_em
        TextoRelatorio.CSV_LINHA_CODIFICACAO -> R.string.dom_relatorio_csv_linha_codificacao
        TextoRelatorio.CSV_LINHA_SEPARADOR -> R.string.dom_relatorio_csv_linha_separador
        TextoRelatorio.CSV_CABECALHO -> R.string.dom_relatorio_csv_cabecalho
        TextoRelatorio.COMPARTILHAR_SEM_REGISTROS -> R.string.dom_relatorio_compartilhar_sem_registros
        TextoRelatorio.COMPARTILHAR_DIA -> R.string.dom_relatorio_compartilhar_dia
        TextoRelatorio.COMPARTILHAR_HORARIOS -> R.string.dom_relatorio_compartilhar_horarios
        TextoRelatorio.COMPARTILHAR_ABONADO -> R.string.dom_relatorio_compartilhar_abonado
        TextoRelatorio.COMPARTILHAR_TRABALHADO -> R.string.dom_relatorio_compartilhar_trabalhado
        TextoRelatorio.COMPARTILHAR_SALDO_DIA -> R.string.dom_relatorio_compartilhar_saldo_dia
        TextoRelatorio.COMPARTILHAR_BANCO_HORAS -> R.string.dom_relatorio_compartilhar_banco_horas
        TextoRelatorio.COMPARTILHAR_CABECALHO -> R.string.dom_relatorio_compartilhar_cabecalho
        TextoRelatorio.COMPARTILHAR_INTERVALO -> R.string.dom_relatorio_compartilhar_intervalo
        TextoRelatorio.COMPARTILHAR_INTERVALO_CONSIDERADO -> R.string.dom_relatorio_compartilhar_intervalo_considerado
        TextoRelatorio.COMPARTILHAR_EM_ANDAMENTO -> R.string.dom_relatorio_compartilhar_em_andamento
    }
}

/** Registra a tabela dos relatórios no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosRelatorioModule {
    @Provides
    @IntoSet
    fun tabelaTextosRelatorio(): TabelaTextos<*> = TabelaTextosRelatorio
}
