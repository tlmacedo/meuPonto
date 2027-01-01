package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio

/**
 * Textos de erro do backup local (C-88): gravação, exclusão, restauração e teste de integridade. A frase de
 * cada chave fica em `strings_dom_backup_local.xml`, ligada por `TabelaTextosBackupLocal`.
 *
 * Nada daqui é gravado no pacote de backup nem comparado na restauração: manifesto, nomes das entradas do
 * ZIP e impressão digital continuam como texto fixo no código.
 */
enum class TextoBackupLocal : ChaveTexto {
    ARQUIVO_PUBLICO_NAO_CRIADO,
    ARQUIVO_PUBLICO_NAO_ABRIU,
    EXCLUSAO_FALHOU,
    ARQUIVO_NAO_ABRIU,
    ARQUIVO_NAO_ENCONTRADO,
    ARQUIVO_DE_BANCO_NAO_ENCONTRADO,
    ARQUIVO_VAZIO,
    MANIFESTO_NAO_ENCONTRADO,
    BANCO_NAO_ENCONTRADO_NO_BACKUP,
    ENTRADA_VAZIA,

    /** Argumento: nome da entrada do ZIP. */
    ENTRADA_ABSOLUTA,

    /** Argumento: nome da entrada do ZIP. */
    ENTRADA_INSEGURA,

    /** Argumento: caminho relativo da entrada. */
    ENTRADA_FORA_DO_DIRETORIO,

    TIPO_INCOMPATIVEL,
    VERSAO_AUSENTE_OU_INVALIDA,

    /** Argumento: versão lida do manifesto (Int). */
    VERSAO_NAO_SUPORTADA,

    BANCO_DO_MANIFESTO_INCOMPATIVEL,

    /** Argumento: nome do arquivo ou da pasta. */
    REMOCAO_FALHOU,

    /** Argumento: caminho absoluto da pasta de origem. */
    COPIA_DE_DIRETORIO_FALHOU,

    BANCO_AUSENTE_OU_VAZIO,
    INTEGRIDADE_NAO_VERIFICADA,

    /** Argumento: resposta do `PRAGMA integrity_check`. */
    BANCO_CORROMPIDO,

    LEITURA_DA_PASTA_PUBLICA_FALHOU,
    ARQUIVO_NAO_ENCONTRADO_NO_ARMAZENAMENTO,
    CAMINHO_NAO_E_ARQUIVO,
    ARQUIVO_ESTA_VAZIO,
    ZIP_SEM_ENTRADAS,
    BANCO_NO_ZIP_VAZIO,
    ZIP_INVALIDO,
    ERRO_DESCONHECIDO,
    NENHUM_BACKUP_ESPECIFICADO,
    RESTAURACAO_FALHA_CRITICA,

    // Preparo da restauração local (C-122): em todas, nada foi alterado.
    PACOTE_CORTADO,
    BANCO_DE_VERSAO_MAIS_NOVA,
    BANCO_NAO_MIGROU,
    RESTAURACAO_EM_ANDAMENTO,
    GRAVACAO_NAO_CONFIRMADA,
    PREPARO_RECUSADO,

    /** Argumento: quanto falta liberar, já formatado. */
    SEM_ESPACO,

    /** Mensagem crua de uma exceção inesperada, mostrada sem frase em volta (como antes). Argumento: a mensagem. */
    ERRO_COM_MENSAGEM,
}

/**
 * Como o `require`, mas a falha leva a chave do texto: quem mostra o erro resolve a frase no idioma do app.
 */
internal inline fun exigirNoBackup(condicao: Boolean, texto: () -> TextoDominio) {
    if (!condicao) throw FalhaDominio(texto())
}
