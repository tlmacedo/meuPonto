package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases de férias que o domínio devolve (C-88): regras da CLT, ciclos, venda de dias e documentos.
 * A frase de cada chave fica em `res/values/strings_dom_ferias.xml`, ligada por `TabelaTextosFerias`.
 */
enum class TextoFerias : ChaveTexto {
    // Ciclo relido antes de gravar
    CICLO_INEXISTENTE,
    CICLO_IGNORADO,

    // Falha inesperada, uma chave por ação. Argumento: a causa (ver `textoDeFalha`)
    FALHA_SALVAR_CICLO,
    FALHA_VINCULAR,
    FALHA_DEFINIR_VENDA,
    FALHA_REGISTRAR,

    /** Causa mostrada quando a exceção não traz mensagem. */
    ERRO_INESPERADO,

    // Vínculo e registro de férias no ciclo
    AUSENCIA_NAO_ENCONTRADA,
    VINCULO_SO_FERIAS,
    SOBREPOE_OUTRAS_FERIAS,

    // Regras da CLT (RegrasFerias)
    INTERVALO_INVALIDO,
    PERIODOS_SOBREPOSTOS,
    MAXIMO_PERIODOS,
    EXCEDE_DIREITO,
    PERIODO_CURTO,
    FALTA_PERIODO_LONGO,
    NAO_COMPLETA_RESTANTE,
    INICIO_PROXIMO_DESCANSO,
    VENDA_EXCEDE_LIMITE,
    VENDA_FORA_DO_PRAZO,

    // Documentos das férias
    DOCUMENTO_SALVAR_FALHOU,
    DOCUMENTO_FERIAS_NAO_ENCONTRADA,
    DOCUMENTO_SO_FERIAS,
    DOCUMENTO_EXCLUIR_FALHOU,
    DOCUMENTO_NAO_ENCONTRADO,
}
