// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/privacidade/ConfiguracaoVisibilidade.kt
package br.com.tlmacedo.meuponto.domain.model.privacidade

/**
 * O que o usuário escolheu esconder do app (C-100). As duas chaves começam desligadas.
 *
 * @property ocultarRecentes esconde a miniatura do app na lista de apps recentes.
 * @property bloquearCaptura impede capturas e gravação de tela.
 */
data class ConfiguracaoVisibilidade(
    val ocultarRecentes: Boolean = false,
    val bloquearCaptura: Boolean = false
)
