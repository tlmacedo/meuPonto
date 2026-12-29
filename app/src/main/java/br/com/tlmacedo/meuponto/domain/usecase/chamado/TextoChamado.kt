package br.com.tlmacedo.meuponto.domain.usecase.chamado

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases de erro dos casos de uso do chamado que chegam à tela (C-88): gerar pacote, gerar resposta e importar
 * o retorno da equipe. A frase de cada chave fica em `res/values/strings_dom_chamado.xml`, ligada por
 * `TabelaTextosChamado`.
 *
 * Nada daqui é gravado, enviado ao backend ou posto no pacote: histórico, descrição padrão da resposta e o
 * conteúdo do retorno importado seguem com o texto fixo no código. "Chamado não encontrado." reaproveita
 * [TextoChamadoDados.CHAMADO_NAO_ENCONTRADO].
 */
enum class TextoChamado : ChaveTexto {
    // Gerar pacote e gerar resposta
    USUARIO_NAO_ENCONTRADO,

    /** Argumento: o status atual (`StatusChamado.texto()`). */
    RESPOSTA_NAO_PERMITIDA,
    SEM_TOKEN_SINCRONIZACAO,

    // Leitura do retorno (formato do pacote)
    PACOTE_PARA_DESKTOP,
    PACOTE_PARA_EQUIPE,
    TIPO_PACOTE_NAO_SUPORTADO,
    RESPOSTA_CORROMPIDA,
    TIPO_DOCUMENTO_INVALIDO,
    VERSAO_PROTOCOLO_NAO_SUPORTADA,
    RESPOSTA_SEM_IDENTIFICADOR,
    STATUS_INVALIDO,

    // Aplicação do retorno no chamado deste aparelho
    /** Argumento: identificador do chamado a que o retorno pertence. */
    RETORNO_DE_OUTRO_CHAMADO,
    PACOTE_NAO_CORRESPONDE,
    PACOTE_JA_IMPORTADO,
    CHAMADO_FECHADO,
}
