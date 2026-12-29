package br.com.tlmacedo.meuponto.domain.model.assinatura

/**
 * Recursos que dependem do plano.
 *
 * Título e descrição não ficam aqui (C-88): a tela usa `tituloRes()` e `descricaoRes()` de
 * `core/texto/rotulos/RotulosAssinatura.kt`.
 */
enum class RecursoPremium {
    BACKUP_NUVEM,

    RELATORIO_PDF,

    EXPORTACAO_CSV_EXCEL,

    FOTO_COMPROVANTE,

    INSIGHTS_INTELIGENTES,

    MULTIPLOS_EMPREGOS,

    SUPORTE_PRIORITARIO
}