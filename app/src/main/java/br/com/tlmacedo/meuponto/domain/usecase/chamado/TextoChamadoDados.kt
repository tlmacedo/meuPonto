package br.com.tlmacedo.meuponto.domain.usecase.chamado

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases de erro da camada de dados do chamado que chegam à tela (C-88): limite de anexo, chamado não
 * localizado e leitura do pacote de resposta. A frase de cada chave fica em
 * `res/values/strings_dom_chamado_dados.xml`, ligada por `TabelaTextosChamadoDados`.
 *
 * Nada daqui é gravado, enviado ao backend ou posto no pacote: histórico, pacote e contrato v2 seguem com o
 * texto fixo no código.
 */
enum class TextoChamadoDados : ChaveTexto {
    // Anexos do chamado (limite de 25 MB por arquivo)
    /** Argumentos: nome do arquivo e tamanho já formatado ("31,5 MB"). */
    ANEXO_ACIMA_DO_LIMITE,

    /** Argumento: nome do arquivo. */
    ANEXO_ULTRAPASSA_LIMITE,

    // Chamado não localizado no banco local
    CHAMADO_NAO_ENCONTRADO_AO_ATUALIZAR,
    CHAMADO_NAO_ENCONTRADO_APOS_ATUALIZACAO,
    CHAMADO_NAO_ENCONTRADO_LOCALMENTE,
    CHAMADO_NAO_ENCONTRADO,
    CHAMADO_NAO_ENCONTRADO_AO_APLICAR_RESPOSTA,
    CHAMADO_NAO_ENCONTRADO_APOS_APLICAR_RESPOSTA,

    // Consulta do status no backend
    CHAMADO_NAO_SINCRONIZADO,

    /** Argumento: código HTTP (Int). */
    ERRO_HTTP,

    // Leitura do pacote de resposta
    ARQUIVO_NAO_ABRIU,

    /** Argumento: a causa (outra chave deste assunto ou a mensagem crua da exceção). */
    ERRO_LER_ARQUIVO,
    PACOTE_EXCEDE_TAMANHO,
    PACOTE_SEM_MANIFESTO,
    PACOTE_CAMINHO_INVALIDO,
}
