package br.com.tlmacedo.meuponto.domain.usecase.auditoria

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases do assunto auditoria que o domínio e a camada de dados devolvem (C-88). A frase de cada chave fica
 * em `res/values/strings_dom_auditoria.xml`, ligada por `TabelaTextosAuditoria`.
 */
enum class TextoAuditoria : ChaveTexto {
    /**
     * Descrição de um registro de auditoria sem motivo. Argumentos: a ação (`AcaoAuditoria`, como texto), o
     * nome da entidade e o id do registro.
     */
    DESCRICAO_PADRAO,

    /**
     * Atualização de um ciclo de férias cuja linha não existe mais (`PeriodoAquisitivoRepositoryImpl`).
     * Argumento: o id do ciclo. Fica neste assunto porque o plano trata o erro junto com a auditoria (PR 13).
     */
    CICLO_FERIAS_INEXISTENTE_AO_ATUALIZAR,
}
