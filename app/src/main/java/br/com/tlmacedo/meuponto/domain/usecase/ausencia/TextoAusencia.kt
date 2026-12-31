package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases dos casos de uso de ausência mostradas à pessoa (C-88): erros de criar, atualizar e excluir, a
 * sobreposição e o contador de férias. A frase de cada chave fica em `res/values/strings_dom_ausencia.xml`,
 * ligada por `TabelaTextosAusencia`.
 *
 * Texto GRAVADO não passa por aqui: a descrição padrão da coluna `ausencias.descricao` continua saindo de
 * `TipoAusencia.descricao`, em português fixo.
 */
enum class TextoAusencia : ChaveTexto {
    /** Tipo completo da folga: "Folga (…)". Argumento: o subtipo (`TipoFolga.texto()`). */
    FOLGA_COM_SUBTIPO,

    // Criar e atualizar
    DATA_FIM_ANTERIOR,
    ID_NAO_INFORMADO,
    NAO_ENCONTRADA,
    PERIODO_FERIAS_INVALIDO,

    /** Argumento: a causa (`Throwable.comoArgumento()`). */
    SALVAR_FALHOU,

    /** Argumento: a causa (`Throwable.comoArgumento()`). */
    ATUALIZAR_FALHOU,

    // Excluir
    ID_INVALIDO,

    /** Argumento: a causa (`Throwable.comoArgumento()`). */
    EXCLUIR_FALHOU,

    // Sobreposição
    /** Argumentos: o tipo da ausência que já existe (`tipo.texto()`) e o período dela, já formatado. */
    SOBREPOSICAO_COM_DETALHE,
    SOBREPOSICAO,

    // Contador de férias (Home e widget)
    FERIAS_COMECAM_AMANHA,

    /** Argumento: quantos dias faltam (sempre 2 ou mais; 1 dia usa [FERIAS_COMECAM_AMANHA]). */
    FERIAS_EM_DIAS,

    /** Argumentos: início e fim das férias, já formatados. */
    FERIAS_PERIODO,

    /** Argumentos: início e fim do período aquisitivo, já formatados. */
    FERIAS_PERIODO_AQUISITIVO,
}
