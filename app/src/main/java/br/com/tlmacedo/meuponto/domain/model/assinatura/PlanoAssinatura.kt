package br.com.tlmacedo.meuponto.domain.model.assinatura

/**
 * Planos de assinatura e o que cada um libera.
 *
 * O nome do plano não fica aqui (C-88): a tela usa `rotuloRes()` de `core/texto/rotulos/RotulosAssinatura.kt`.
 */
enum class PlanoAssinatura(
    val limiteEmpregos: Int,
    val limiteRegistrosMes: Int?,
    val permiteSyncNuvem: Boolean,
    val permiteRelatoriosAvancados: Boolean,
    val permiteInsights: Boolean,
    val permiteFotosComprovante: Boolean,
    val permiteExportacao: Boolean,
    val permiteSuportePrioritario: Boolean
) {
    FREE(
        limiteEmpregos = 1,
        limiteRegistrosMes = null,
        permiteSyncNuvem = false,
        permiteRelatoriosAvancados = false,
        permiteInsights = false,
        permiteFotosComprovante = false,
        permiteExportacao = false,
        permiteSuportePrioritario = false
    ),

    PREMIUM(
        limiteEmpregos = 5,
        limiteRegistrosMes = null,
        permiteSyncNuvem = true,
        permiteRelatoriosAvancados = true,
        permiteInsights = true,
        permiteFotosComprovante = true,
        permiteExportacao = true,
        permiteSuportePrioritario = true
    ),

    PRO(
        limiteEmpregos = Int.MAX_VALUE,
        limiteRegistrosMes = null,
        permiteSyncNuvem = true,
        permiteRelatoriosAvancados = true,
        permiteInsights = true,
        permiteFotosComprovante = true,
        permiteExportacao = true,
        permiteSuportePrioritario = true
    );

    val isPago: Boolean
        get() = this != FREE
}