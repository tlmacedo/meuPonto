// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/ResultadoExclusaoConta.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Exclusão de conta concluída no aparelho, com o que ficou pendente. Falha antes de o banco ser
 * apagado não usa este tipo: é `Result.failure`, e a pessoa pode tentar de novo.
 *
 * @property contaOnlinePendente a conta remota pode continuar existindo.
 * @property limpezaIncompleta algum arquivo ou registro fora do banco pode não ter sido removido.
 */
data class ResultadoExclusaoConta(
    val contaOnlinePendente: Boolean = false,
    val limpezaIncompleta: Boolean = false
) {
    val temAviso: Boolean get() = contaOnlinePendente || limpezaIncompleta
}
