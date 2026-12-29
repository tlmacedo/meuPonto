package br.com.tlmacedo.meuponto.domain.usecase.auth

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/** Erros do login local e da conexão com a nuvem por OAuth (C-88). */
enum class TextoAuth : ChaveTexto {
    USUARIO_NAO_ENCONTRADO,
    SENHA_INCORRETA,
    EMAIL_JA_CADASTRADO,
    CONTA_NAO_ENCONTRADA_PARA_EMAIL,
    EMAIL_RECUPERACAO_FALHOU,
    NENHUM_USUARIO_LOGADO,

    /** Argumento: código HTTP da resposta (Int). */
    DROPBOX_OAUTH_FALHOU,

    /** Argumento: código HTTP da resposta (Int). */
    GOOGLE_DRIVE_OAUTH_FALHOU,

    /** Argumento: código HTTP da resposta (Int). */
    ONEDRIVE_OAUTH_FALHOU,
    CODIGO_OAUTH_AUSENTE,

    /** Argumento: nome do provedor recebido pelo worker (String). */
    PROVEDOR_OAUTH_DESCONHECIDO,
}
