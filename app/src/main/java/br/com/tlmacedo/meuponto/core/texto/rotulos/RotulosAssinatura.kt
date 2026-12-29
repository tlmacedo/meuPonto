package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.assinatura.PeriodoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.RecursoPremium

/** Nome do plano de assinatura (C-88): o domínio não conhece `R`. */
@StringRes
fun PlanoAssinatura.rotuloRes(): Int = when (this) {
    PlanoAssinatura.FREE -> R.string.dom_assinatura_plano_free
    PlanoAssinatura.PREMIUM -> R.string.dom_assinatura_plano_premium
    PlanoAssinatura.PRO -> R.string.dom_assinatura_plano_pro
}

/** Rótulo do período de cobrança, mostrado no cartão do plano e no botão de assinar. */
@StringRes
fun PeriodoAssinatura.rotuloRes(): Int = when (this) {
    PeriodoAssinatura.MENSAL -> R.string.dom_assinatura_periodo_mensal
    PeriodoAssinatura.ANUAL -> R.string.dom_assinatura_periodo_anual
}

/** Título do recurso que depende do plano. */
@StringRes
fun RecursoPremium.tituloRes(): Int = when (this) {
    RecursoPremium.BACKUP_NUVEM -> R.string.dom_assinatura_recurso_backup_nuvem
    RecursoPremium.RELATORIO_PDF -> R.string.dom_assinatura_recurso_relatorio_pdf
    RecursoPremium.EXPORTACAO_CSV_EXCEL -> R.string.dom_assinatura_recurso_exportacao_csv_excel
    RecursoPremium.FOTO_COMPROVANTE -> R.string.dom_assinatura_recurso_foto_comprovante
    RecursoPremium.INSIGHTS_INTELIGENTES -> R.string.dom_assinatura_recurso_insights_inteligentes
    RecursoPremium.MULTIPLOS_EMPREGOS -> R.string.dom_assinatura_recurso_multiplos_empregos
    RecursoPremium.SUPORTE_PRIORITARIO -> R.string.dom_assinatura_recurso_suporte_prioritario
}

/** Descrição do recurso que depende do plano. */
@StringRes
fun RecursoPremium.descricaoRes(): Int = when (this) {
    RecursoPremium.BACKUP_NUVEM -> R.string.dom_assinatura_recurso_backup_nuvem_desc
    RecursoPremium.RELATORIO_PDF -> R.string.dom_assinatura_recurso_relatorio_pdf_desc
    RecursoPremium.EXPORTACAO_CSV_EXCEL -> R.string.dom_assinatura_recurso_exportacao_csv_excel_desc
    RecursoPremium.FOTO_COMPROVANTE -> R.string.dom_assinatura_recurso_foto_comprovante_desc
    RecursoPremium.INSIGHTS_INTELIGENTES -> R.string.dom_assinatura_recurso_insights_inteligentes_desc
    RecursoPremium.MULTIPLOS_EMPREGOS -> R.string.dom_assinatura_recurso_multiplos_empregos_desc
    RecursoPremium.SUPORTE_PRIORITARIO -> R.string.dom_assinatura_recurso_suporte_prioritario_desc
}
