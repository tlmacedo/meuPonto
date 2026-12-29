package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.TextoPdfEspelho
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Textos fixos do espelho de ponto em PDF (C-88). `EVENTOS_A_MAIS` é `@PluralsRes`; as demais, `@StringRes`. */
object TabelaTextosPdfEspelho : TabelaTextos<TextoPdfEspelho>(TextoPdfEspelho::class) {
    override fun recurso(chave: TextoPdfEspelho): Int = when (chave) {
        TextoPdfEspelho.EMPRESA -> R.string.dom_pdf_espelho_empresa
        TextoPdfEspelho.STATUS_CONSOLIDADO -> R.string.dom_pdf_espelho_status_consolidado
        TextoPdfEspelho.STATUS_NAO_CONSOLIDADO -> R.string.dom_pdf_espelho_status_nao_consolidado
        TextoPdfEspelho.PAGINA -> R.string.dom_pdf_espelho_pagina
        TextoPdfEspelho.HORAS_PERIODO -> R.string.dom_pdf_espelho_horas_periodo
        TextoPdfEspelho.HORAS_TRABALHADAS -> R.string.dom_pdf_espelho_horas_trabalhadas
        TextoPdfEspelho.AUSENCIAS -> R.string.dom_pdf_espelho_ausencias
        TextoPdfEspelho.TOLERANCIAS -> R.string.dom_pdf_espelho_tolerancias
        TextoPdfEspelho.BANCO_INICIAL -> R.string.dom_pdf_espelho_banco_inicial
        TextoPdfEspelho.SALDO_MES -> R.string.dom_pdf_espelho_saldo_mes
        TextoPdfEspelho.BANCO_FINAL -> R.string.dom_pdf_espelho_banco_final
        TextoPdfEspelho.EVENTOS_SALDO_TITULO -> R.string.dom_pdf_espelho_eventos_saldo_titulo
        TextoPdfEspelho.EVENTO_REINICIO -> R.string.dom_pdf_espelho_evento_reinicio
        TextoPdfEspelho.EVENTOS_A_MAIS -> R.plurals.dom_pdf_espelho_eventos_a_mais
        TextoPdfEspelho.COLUNA_DATA -> R.string.dom_pdf_espelho_coluna_data
        TextoPdfEspelho.COLUNA_ENTRADA -> R.string.dom_pdf_espelho_coluna_entrada
        TextoPdfEspelho.COLUNA_SAIDA -> R.string.dom_pdf_espelho_coluna_saida
        TextoPdfEspelho.COLUNA_TRABALHADO -> R.string.dom_pdf_espelho_coluna_trabalhado
        TextoPdfEspelho.COLUNA_SALDO -> R.string.dom_pdf_espelho_coluna_saldo
        TextoPdfEspelho.COLUNA_BANCO -> R.string.dom_pdf_espelho_coluna_banco
        TextoPdfEspelho.SEM_MARCACOES -> R.string.dom_pdf_espelho_sem_marcacoes
        TextoPdfEspelho.ABONO -> R.string.dom_pdf_espelho_abono
        TextoPdfEspelho.RESUMO -> R.string.dom_pdf_espelho_resumo
        TextoPdfEspelho.TOLERANCIA_TURNO -> R.string.dom_pdf_espelho_tolerancia_turno
        TextoPdfEspelho.MOTIVO_DIA_FUTURO -> R.string.dom_pdf_espelho_motivo_dia_futuro
        TextoPdfEspelho.MOTIVO_FERIAS -> R.string.dom_pdf_espelho_motivo_ferias
        TextoPdfEspelho.MOTIVO_ATESTADO -> R.string.dom_pdf_espelho_motivo_atestado
        TextoPdfEspelho.MOTIVO_DAY_OFF -> R.string.dom_pdf_espelho_motivo_day_off
        TextoPdfEspelho.MOTIVO_FALTA_JUSTIFICADA -> R.string.dom_pdf_espelho_motivo_falta_justificada
        TextoPdfEspelho.MOTIVO_FALTA_INJUSTIFICADA -> R.string.dom_pdf_espelho_motivo_falta_injustificada
        TextoPdfEspelho.MOTIVO_FERIADO -> R.string.dom_pdf_espelho_motivo_feriado
        TextoPdfEspelho.MOTIVO_FOLGA_SEMANAL -> R.string.dom_pdf_espelho_motivo_folga_semanal
    }
}

/** Registra a tabela do PDF do espelho no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosPdfEspelhoModule {
    @Provides
    @IntoSet
    fun tabelaTextosPdfEspelho(): TabelaTextos<*> = TabelaTextosPdfEspelho
}
