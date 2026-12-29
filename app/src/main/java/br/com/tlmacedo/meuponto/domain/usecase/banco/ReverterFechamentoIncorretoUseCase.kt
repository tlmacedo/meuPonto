// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/ReverterFechamentoIncorretoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * UseCase para reverter fechamentos de ciclo incorretos.
 *
 * Remove fechamentos e ajustes criados erroneamente,
 * restaurando a configuração do ciclo.
 *
 * @author Thiago
 * @since 6.3.0
 * @updated 8.0.0 - Migrado para usar VersaoJornadaRepository
 */
class ReverterFechamentoIncorretoUseCase @Inject constructor(
    private val fechamentoRepository: FechamentoPeriodoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository
) {

    /**
     * Reverte todos os fechamentos de ciclo de banco de horas de um emprego.
     *
     * @param empregoId ID do emprego
     * @param dataInicioCicloCorreta Data correta de início do ciclo atual
     * @return Resultado da operação
     */
    suspend operator fun invoke(
        empregoId: Long,
        dataInicioCicloCorreta: LocalDate
    ): Resultado {
        return try {
            Timber.d("Iniciando reversão para emprego $empregoId")

            // 1. Buscar todos os fechamentos de banco de horas
            val fechamentos = fechamentoRepository.buscarFechamentosBancoHoras(empregoId)
            Timber.d("Fechamentos encontrados: ${fechamentos.size}")

            // 2. Buscar todos os ajustes de zeramento (justificativa contém "Zeramento de ciclo")
            val todosAjustes = ajusteSaldoRepository.buscarPorEmprego(empregoId)
            // Ajuste de conciliação de excedente NUNCA é zeramento: a justificativa digitada pelo usuário
            // poderia conter "Zeramento de ciclo" e a exclusão direta deixaria o movimento de conciliação
            // apontando para um ajuste inexistente. Eles saem do filtro (só se desfazem revertendo a conciliação).
            val ajustesZeramento = todosAjustes.filter {
                it.tipo != TipoAjusteSaldo.CONCILIACAO_EXCEDENTE && (
                        it.tipo == TipoAjusteSaldo.ZERAR_BANCO ||
                        it.tipo == TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO ||
                        it.tipo == TipoAjusteSaldo.ZERAR_BANCO_MANUAL ||
                        it.justificativa.contains("Zeramento de ciclo", ignoreCase = true) ||
                        it.justificativa.contains("Saldo transferido", ignoreCase = true))
            }
            Timber.d("Ajustes de zeramento encontrados: ${ajustesZeramento.size}")

            // 3. Excluir ajustes de zeramento
            ajustesZeramento.forEach { ajuste ->
                Timber.d("Excluindo ajuste: ${ajuste.id} - ${ajuste.justificativa}")
                ajusteSaldoRepository.excluir(ajuste)
            }

            // 4. Excluir fechamentos de banco de horas
            fechamentos.forEach { fechamento ->
                Timber.d("Excluindo fechamento: ${fechamento.id} - ${fechamento.dataInicioPeriodo} ~ ${fechamento.dataFimPeriodo}")
                fechamentoRepository.excluir(fechamento)
            }

            // 5. Restaurar configuração do ciclo na VersaoJornada
            val versaoJornada = versaoJornadaRepository.buscarVigente(empregoId)
            if (versaoJornada != null) {
                val novaVersaoJornada = versaoJornada.copy(
                    dataInicioCicloBancoAtual = dataInicioCicloCorreta,
                    atualizadoEm = LocalDateTime.now()
                )
                versaoJornadaRepository.atualizar(novaVersaoJornada)
                Timber.d("VersaoJornada atualizada: dataInicioCiclo = $dataInicioCicloCorreta")
            }

            Resultado.Sucesso(
                fechamentosRemovidos = fechamentos.size,
                ajustesRemovidos = ajustesZeramento.size
            )
        } catch (e: Exception) {
            Timber.e(e, "Erro ao reverter fechamento")
            // Mesma frase de antes: a mensagem crua da exceção ou, sem ela, "Erro desconhecido". A FalhaDominio
            // leva a própria frase (a mensagem dela é só a chave técnica, para log).
            Resultado.Erro(
                when {
                    e is FalhaDominio -> e.texto
                    else -> e.message?.let { TextoBancoHoras.ERRO_COM_MENSAGEM.texto(it) }
                        ?: TextoBancoHoras.ERRO_DESCONHECIDO.texto()
                }
            )
        }
    }

    sealed class Resultado {
        data class Sucesso(
            val fechamentosRemovidos: Int,
            val ajustesRemovidos: Int
        ) : Resultado()

        data class Erro(val texto: TextoDominio) : Resultado()
    }
}
