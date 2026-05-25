// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ajuste/DefinirSaldoInicialUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import javax.inject.Inject

/**
 * Caso de uso para definir (criar, atualizar ou remover) o saldo inicial
 * do banco de horas de um emprego.
 *
 * Diferente do [RegistrarAjusteSaldoUseCase], este use case:
 * - Não tem limite máximo de minutos (saldo inicial pode ser grande)
 * - Não exige justificativa (usa texto padrão)
 * - Remove registros anteriores de SALDO_INICIAL antes de criar um novo
 * - Aceita minutos = 0 para remover o saldo inicial existente
 *
 * Cenário de uso: usuário que já possui saldo acumulado em outro sistema
 * antes de começar a usar o MeuPonto.
 *
 * @property ajusteSaldoRepository Repositório de ajustes de saldo
 *
 * @author Thiago
 * @since 1.3.0
 */
class DefinirSaldoInicialUseCase @Inject constructor(
    private val ajusteSaldoRepository: AjusteSaldoRepository
) {

    /**
     * Resultado da operação.
     */
    sealed class Resultado {
        /** Saldo inicial definido ou atualizado com sucesso. */
        data class Sucesso(val ajuste: AjusteSaldo?) : Resultado()

        /** Saldo inicial removido (minutos == 0). */
        data object Removido : Resultado()

        /** Erro ao executar a operação. */
        data class Erro(val mensagem: String) : Resultado()
    }

    /**
     * Define o saldo inicial de banco de horas para um emprego.
     *
     * @param empregoId Identificador do emprego
     * @param minutos Total de minutos do saldo inicial (positivo = crédito,
     *                negativo = débito, 0 = remover saldo existente)
     * @param justificativa Texto explicativo (opcional, usa padrão se vazio)
     * @return [Resultado] da operação
     */
    suspend operator fun invoke(
        empregoId: Long,
        minutos: Int,
        justificativa: String = ""
    ): Resultado {
        if (empregoId <= 0L) {
            return Resultado.Erro("Emprego inválido")
        }

        return try {
            // Remove todos os registros SALDO_INICIAL existentes para este emprego
            val ajustesExistentes = ajusteSaldoRepository.buscarPorEmprego(empregoId)
            ajustesExistentes
                .filter { it.tipo == TipoAjusteSaldo.SALDO_INICIAL }
                .forEach { ajusteSaldoRepository.excluirPorId(it.id) }

            // Se minutos == 0, apenas remove sem criar novo
            if (minutos == 0) {
                return Resultado.Removido
            }

            // Cria o novo ajuste de saldo inicial
            val textoJustificativa = justificativa.ifBlank { "Saldo inicial do emprego" }
            val novoAjuste = AjusteSaldo.criarSaldoInicial(
                empregoId = empregoId,
                minutos = minutos,
                justificativa = textoJustificativa
            )
            val id = ajusteSaldoRepository.inserir(novoAjuste)

            Resultado.Sucesso(novoAjuste.copy(id = id))
        } catch (e: Exception) {
            Resultado.Erro("Erro ao definir saldo inicial: ${e.message}")
        }
    }
}
