package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos de erro do backup na nuvem (C-88): Google Drive, Dropbox e OneDrive. A frase de cada chave fica em
 * `strings_dom_backup_nuvem.xml`, ligada por `TabelaTextosBackupNuvem`.
 *
 * Frase igual nos três provedores usa uma chave só; frase que cita o provedor tem uma chave por provedor,
 * porque a ordem das palavras muda de um para o outro. O código HTTP entra sempre como argumento: os workers
 * de backup procuram "401" na mensagem técnica da falha para decidir se tentam de novo.
 *
 * Nada daqui é gravado na nuvem nem comparado: nome de pasta, nome de arquivo e consultas continuam como
 * texto fixo no código (`textoTecnico`).
 */
enum class TextoBackupNuvem : ChaveTexto {
    NAO_AUTENTICADO,
    NAO_AUTENTICADO_NO_GOOGLE_DRIVE,
    NAO_AUTENTICADO_NO_DROPBOX,
    NAO_AUTENTICADO_NO_ONEDRIVE,
    NENHUM_EMPREGO_ATIVO,
    EMPREGO_NAO_ENCONTRADO,
    BANCO_NAO_ENCONTRADO,
    NENHUM_BACKUP_ENCONTRADO,

    /** Argumento: caminho relativo da imagem. */
    IMAGEM_NAO_ENCONTRADA,

    /** Argumento: código HTTP (Int). */
    GOOGLE_DRIVE_TESTE_CONEXAO_FALHOU,

    /** Argumento: código HTTP (Int). */
    GOOGLE_DRIVE_DOWNLOAD_FALHOU,

    /** Argumento: código HTTP (Int). */
    GOOGLE_DRIVE_EXCLUSAO_FALHOU,

    /** Argumento: código HTTP (Int). */
    GOOGLE_DRIVE_CRIAR_PASTA_FALHOU,

    /** Argumentos: código HTTP (Int) e corpo da resposta (pode ser vazio). */
    GOOGLE_DRIVE_UPLOAD_FALHOU,

    /** Argumento: código HTTP (Int). */
    GOOGLE_DRIVE_LISTAGEM_FALHOU,

    /** Argumento: código HTTP (Int). */
    DROPBOX_TESTE_CONEXAO_FALHOU,

    /** Argumento: código HTTP (Int). */
    DROPBOX_UPLOAD_FALHOU,

    /** Argumento: código HTTP (Int). */
    DROPBOX_UPLOAD_IMAGEM_FALHOU,

    /** Argumento: código HTTP (Int). */
    DROPBOX_DOWNLOAD_FALHOU,

    /** Argumento: código HTTP (Int). */
    DROPBOX_EXCLUSAO_FALHOU,

    /** Argumento: código HTTP (Int). */
    DROPBOX_LISTAGEM_FALHOU,

    /** Argumento: código HTTP (Int). */
    ONEDRIVE_TESTE_CONEXAO_FALHOU,

    /** Argumento: código HTTP (Int). */
    ONEDRIVE_UPLOAD_FALHOU,

    /** Argumento: código HTTP (Int). */
    ONEDRIVE_UPLOAD_IMAGEM_FALHOU,

    /** Argumento: código HTTP (Int). */
    ONEDRIVE_DOWNLOAD_FALHOU,

    /** Argumento: código HTTP (Int). */
    ONEDRIVE_EXCLUSAO_FALHOU,

    /** Argumento: código HTTP (Int). */
    ONEDRIVE_LISTAGEM_FALHOU,
}
