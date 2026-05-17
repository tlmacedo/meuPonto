package br.com.tlmacedo.meuponto.domain.model.importacao

enum class EstrategiaConflitoPonto {
    /** Mantém os dados atuais e adiciona apenas registros novos.
     *  Batidas com diferença ≤ 5 min de uma já existente viram Pendência. */
    MANTER_ADICIONANDO,

    /** Para cada dia presente no arquivo, apaga todos os pontos daquele dia
     *  no banco atual e substitui pelos registros do arquivo. */
    SOBRESCREVER_DIA,
}
