// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ajuste/DefinirSaldoInicialUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import java.time.LocalDateTime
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
        data class Erro(val texto: TextoDominio) : Resultado()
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
        dataInicioCiclo: LocalDate = LocalDate.now(),
        justificativa: String = ""
    ): Resultado {
        if (empregoId <= 0L) {
            return Resultado.Erro(TextoAjuste.EMPREGO_INVALIDO.texto())
        }

        return try {
            val ajustesSaldoInicial = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                .filter { it.tipo == TipoAjusteSaldo.SALDO_INICIAL }

            // O saldo inicial é único por emprego e deve ficar sempre na data de
            // início da vigência da versão ativa.
            //
            // Se existir um registro antigo salvo na data de início do ciclo do banco,
            // ele será movido para dataInicioCiclo, que neste fluxo representa a
            // data de início da vigência da versão.
            val ajustePrincipal = ajustesSaldoInicial
                .firstOrNull { it.data == dataInicioCiclo }
                ?: ajustesSaldoInicial.minByOrNull { it.data }

            val duplicados = ajustesSaldoInicial.filter { it.id != ajustePrincipal?.id }

            // Mantém no máximo um evento SALDO_INICIAL por emprego.
            // Isso evita duplicar saldo quando o usuário salva a tela várias vezes.
            duplicados.forEach { ajusteSaldoRepository.excluirPorId(it.id) }

            // Se minutos == 0, remove o saldo inicial existente.
            if (minutos == 0) {
                ajustePrincipal?.let { ajusteSaldoRepository.excluirPorId(it.id) }
                return Resultado.Removido
            }

            val textoJustificativa = justificativa.ifBlank {
                "Saldo inicial do banco de horas no início da vigência"
            }

            val ajuste = ajustePrincipal?.copy(
                data = dataInicioCiclo,
                minutos = minutos,
                tipo = TipoAjusteSaldo.SALDO_INICIAL,
                justificativa = textoJustificativa,
                atualizadoEm = LocalDateTime.now()
            ) ?: AjusteSaldo.criarSaldoInicial(
                empregoId = empregoId,
                minutos = minutos,
                data = dataInicioCiclo,
                justificativa = textoJustificativa
            )

            if (ajuste.id > 0L) {
                ajusteSaldoRepository.atualizar(ajuste)
                Resultado.Sucesso(ajuste)
            } else {
                val id = ajusteSaldoRepository.inserir(ajuste)
                Resultado.Sucesso(ajuste.copy(id = id))
            }
        } catch (e: Exception) {
            Resultado.Erro(TextoAjuste.SALDO_INICIAL_FALHOU.texto(e.comoArgumento()))
        }
    }
}
