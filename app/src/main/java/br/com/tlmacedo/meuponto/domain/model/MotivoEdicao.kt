// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/MotivoEdicao.kt
package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Motivos pré-definidos para edição/exclusão de ponto.
 *
 * O rótulo não fica no domínio (C-88): a constante é a própria chave de texto, porque o rótulo também entra
 * na observação gravada do ponto editado. A tela usa `rotuloRes()`.
 *
 * @author Thiago
 * @since 3.6.0
 */
enum class MotivoEdicao(
    val requerDetalhes: Boolean = false
) : ChaveTexto {
    NENHUM(requerDetalhes = true),
    ESQUECI_REGISTRAR,
    ERRO_HORARIO,
    SISTEMA_INDISPONIVEL,
    AJUSTE_AUTORIZADO,
    TRABALHO_EXTERNO,
    HORARIO_FLEXIVEL,
    FALTA_JUSTIFICADA,
    ATESTADO_MEDICO,
    AJUSTE_NSR,
    OUTRO(requerDetalhes = true);

    companion object {
        /**
         * Retorna motivos selecionáveis (exceto NENHUM).
         */
        fun selecionaveis(): List<MotivoEdicao> = entries.filter { it != NENHUM }
    }
}
