// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/GerenciarCicloBancoHorasUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Caso de uso responsável pelo gerenciamento automático dos ciclos do banco de horas.
 *
 * Esta classe automatiza a transição entre ciclos de banco de horas (ex: semestral, anual).
 * Quando a data atual ultrapassa o fim do ciclo vigente, o UseCase:
 * 1. Calcula o saldo final do ciclo expirado;
 * 2. Cria um registro de [FechamentoPeriodo] para auditoria;
 * 3. Atualiza a [VersaoJornada] com a nova data de início do ciclo;
 * 4. Repete o processo se múltiplos ciclos tiverem expirado (ex: app aberto após meses).
 *
 * @author Thiago
 * @since 3.0.0
 * @updated 8.0.0 - Migrado para usar VersaoJornadaRepository para suporte a histórico temporal
 */
class GerenciarCicloBancoHorasUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val fechamentoRepository: FechamentoPeriodoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val empregoRepository: EmpregoRepository,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) {
    /**
     * Verifica e processa a transição de ciclo se necessário.
     */
    suspend operator fun invoke(
        empregoId: Long,
        dataAtual: LocalDate = LocalDate.now()
    ): Resultado {
        val versaoJornada = versaoJornadaRepository.buscarVigente(empregoId)
            ?: return Resultado.Erro(TextoBancoHoras.VERSAO_JORNADA_NAO_ENCONTRADA.texto())

        if (!versaoJornada.temBancoHoras) {
            return Resultado.BancoNaoHabilitado
        }

        val dataInicioCiclo = versaoJornada.dataInicioCicloBancoAtual
            ?: return Resultado.Erro(TextoBancoHoras.INICIO_CICLO_NAO_CONFIGURADO.texto())

        val dataInicioProximoCiclo = versaoJornada.calcularDataInicioProximoCiclo()
            ?: return Resultado.Erro(TextoBancoHoras.PROXIMO_CICLO_NAO_CALCULADO.texto())

        garantirMarcadoresZeramentoAutomaticoDesdeInicioTrabalho(
            empregoId = empregoId,
            dataInicioCicloAtual = dataInicioCiclo,
            dataAtual = dataAtual,
            versaoJornada = versaoJornada
        )

        return if (!dataAtual.isBefore(dataInicioProximoCiclo)) {
            processarTransicaoCiclo(
                empregoId = empregoId,
                versaoJornada = versaoJornada,
                dataInicioCicloAnterior = dataInicioCiclo,
                dataInicioNovoCiclo = dataInicioProximoCiclo,
                dataAtual = dataAtual
            )
        } else {
            val cicloAtual = obterCicloAtual(empregoId, versaoJornada, dataAtual)
            Resultado.CicloAtualValido(cicloAtual)
        }
    }

    private suspend fun processarTransicaoCiclo(
        empregoId: Long,
        versaoJornada: VersaoJornada,
        dataInicioCicloAnterior: LocalDate,
        dataInicioNovoCiclo: LocalDate,
        dataAtual: LocalDate
    ): Resultado {
        var cicloInicio = dataInicioCicloAnterior
        var proximoCicloInicio = dataInicioNovoCiclo
        val ciclosFechados = mutableListOf<FechamentoPeriodo>()
        var versaoAtual = versaoJornada

        while (!dataAtual.isBefore(proximoCicloInicio)) {
            val dataFimCiclo = proximoCicloInicio.minusDays(1)

            // Motor de cálculo único (mesmo usado por FecharCicloUseCase/VerificarCicloPendenteUseCase):
            // calcula o saldo isolado do período do ciclo (dataInicio ~ dataFim), sem somar o saldo
            // anterior de novo — o saldo anterior já é zerado pelo marcador ZERAR_BANCO_AUTOMATICO
            // criado no início de cada ciclo, então somá-lo aqui causava contagem duplicada.
            val saldoCiclo = calcularBancoHorasUseCase.calcularParaPeriodo(
                empregoId = empregoId,
                dataInicio = cicloInicio,
                dataFim = dataFimCiclo
            ).bancoHoras.saldoTotalMinutos

            val fechamento = FechamentoPeriodo(
                empregoId = empregoId,
                dataFechamento = proximoCicloInicio,
                dataInicioPeriodo = cicloInicio,
                dataFimPeriodo = dataFimCiclo,
                saldoAnteriorMinutos = saldoCiclo,
                tipo = TipoFechamento.CICLO_BANCO_AUTOMATICO,
                observacao = "Fechamento automático de ciclo do banco de horas"
            )

            fechamentoRepository.inserir(fechamento)
            ciclosFechados.add(fechamento)

            garantirMarcadorZeramentoAutomatico(
                empregoId = empregoId,
                dataInicioCiclo = proximoCicloInicio,
                dataAtual = dataAtual,
                versaoJornada = versaoAtual,
                origem = "Fechamento automático do ciclo ${cicloInicio} ~ ${dataFimCiclo}"
            )

            cicloInicio = proximoCicloInicio
            proximoCicloInicio = calcularProximoCiclo(cicloInicio, versaoAtual)
        }

        // Atualizar VersaoJornada com a nova data de início do ciclo
        val novaVersaoJornada = versaoAtual.copy(
            dataInicioCicloBancoAtual = cicloInicio,
            atualizadoEm = LocalDateTime.now()
        )
        versaoJornadaRepository.atualizar(novaVersaoJornada)

        val cicloAtual = CicloBancoHoras(
            dataInicio = cicloInicio,
            dataFim = proximoCicloInicio.minusDays(1),
            saldoInicialMinutos = 0,
            saldoAtualMinutos = calcularBancoHorasUseCase.calcularParaPeriodo(
                empregoId = empregoId,
                dataInicio = cicloInicio,
                dataFim = dataAtual
            ).bancoHoras.saldoTotalMinutos,
            isCicloAtual = true
        )

        return Resultado.TransicaoRealizada(
            cicloAtual = cicloAtual,
            ciclosFechados = ciclosFechados
        )
    }

    private suspend fun obterCicloAtual(
        empregoId: Long,
        versaoJornada: VersaoJornada,
        dataAtual: LocalDate
    ): CicloBancoHoras {
        val dataInicio = versaoJornada.dataInicioCicloBancoAtual!!
        val dataFim = versaoJornada.calcularDataFimCicloAtual()!!

        val saldoPeriodo = calcularBancoHorasUseCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = dataInicio,
            dataFim = minOf(dataAtual, dataFim)
        )

        return CicloBancoHoras(
            dataInicio = dataInicio,
            dataFim = dataFim,
            saldoInicialMinutos = 0,
            saldoAtualMinutos = saldoPeriodo.bancoHoras.saldoTotalMinutos,
            isCicloAtual = true
        )
    }

    /**
     * Garante os marcadores automáticos de reinício desde o ciclo que cobre o
     * início do trabalho até a data atual.
     *
     * Exemplo:
     * - início do trabalho: 10/11/2021
     * - ciclo atual: 11/02/2026
     * - período: 6 meses
     *
     * Primeiro ciclo encontrado: 11/08/2021, pois ele cobre 10/11/2021.
     */
    private suspend fun garantirMarcadoresZeramentoAutomaticoDesdeInicioTrabalho(
        empregoId: Long,
        dataInicioCicloAtual: LocalDate,
        dataAtual: LocalDate,
        versaoJornada: VersaoJornada
    ) {
        if (!versaoJornada.temBancoHoras) return
        if (dataInicioCicloAtual.isAfter(dataAtual)) return

        val emprego = empregoRepository.buscarPorId(empregoId)
        val dataInicioTrabalho = emprego?.dataInicioTrabalho

        val primeiroInicioCiclo = if (dataInicioTrabalho != null) {
            calcularPrimeiroInicioCicloQueCobreData(
                dataReferenciaCiclo = dataInicioCicloAtual,
                dataAlvo = dataInicioTrabalho,
                versaoJornada = versaoJornada
            )
        } else {
            // Sem data de início do trabalho definida, não há base confiável para
            // reconstruir ciclos retroativos. Nesse caso, garante apenas o ciclo atual.
            dataInicioCicloAtual
        }

        var cursor = primeiroInicioCiclo

        while (!cursor.isAfter(dataAtual)) {
            garantirMarcadorZeramentoAutomatico(
                empregoId = empregoId,
                dataInicioCiclo = cursor,
                dataAtual = dataAtual,
                versaoJornada = versaoJornada,
                origem = if (cursor == dataInicioCicloAtual) {
                    "Validação automática do ciclo atual"
                } else {
                    "Validação automática de ciclo retroativo desde o início do trabalho"
                }
            )

            val proximo = calcularProximoCiclo(cursor, versaoJornada)

            // Proteção contra configuração inválida que não avança o ciclo.
            if (!proximo.isAfter(cursor)) break

            cursor = proximo
        }
    }

    /**
     * Volta a partir do ciclo atual até encontrar o início do ciclo que contém
     * a data alvo. Essa data alvo normalmente é a data de início do trabalho.
     */
    private fun calcularPrimeiroInicioCicloQueCobreData(
        dataReferenciaCiclo: LocalDate,
        dataAlvo: LocalDate,
        versaoJornada: VersaoJornada
    ): LocalDate {
        var inicio = dataReferenciaCiclo

        while (dataAlvo.isBefore(inicio)) {
            val anterior = calcularCicloAnterior(inicio, versaoJornada)

            // Proteção contra configuração inválida que não retrocede o ciclo.
            if (!anterior.isBefore(inicio)) break

            inicio = anterior
        }

        return inicio
    }

    private fun calcularCicloAnterior(
        dataInicio: LocalDate,
        versaoJornada: VersaoJornada
    ): LocalDate = when {
        versaoJornada.periodoBancoDias > 0 ->
            dataInicio.minusDays(versaoJornada.periodoBancoDias.toLong())

        versaoJornada.periodoBancoSemanas > 0 ->
            dataInicio.minusWeeks(versaoJornada.periodoBancoSemanas.toLong())

        versaoJornada.periodoBancoMeses > 0 ->
            dataInicio.minusMonths(versaoJornada.periodoBancoMeses.toLong())

        versaoJornada.periodoBancoAnos > 0 ->
            dataInicio.minusYears(versaoJornada.periodoBancoAnos.toLong())

        else -> dataInicio
    }

    private suspend fun garantirMarcadorZeramentoAutomatico(
        empregoId: Long,
        dataInicioCiclo: LocalDate,
        dataAtual: LocalDate,
        versaoJornada: VersaoJornada,
        origem: String
    ) {
        if (dataInicioCiclo.isAfter(dataAtual)) return
        if (!versaoJornada.temBancoHoras) return

        val jaExiste = ajusteSaldoRepository.buscarPorEmprego(empregoId)
            .any { ajuste ->
                ajuste.data == dataInicioCiclo &&
                        (
                                ajuste.tipo == TipoAjusteSaldo.ZERAR_BANCO ||
                                        ajuste.tipo == TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO
                                )
            }

        if (jaExiste) return

        ajusteSaldoRepository.inserir(
            AjusteSaldo(
                empregoId = empregoId,
                data = dataInicioCiclo,
                minutos = 0,
                tipo = TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO,
                justificativa = "Reinício automático do banco de horas no início do ciclo. $origem.",
                criadoEm = LocalDateTime.now()
            )
        )
    }

    private fun calcularProximoCiclo(
        dataInicio: LocalDate,
        versaoJornada: VersaoJornada
    ): LocalDate = when {
        versaoJornada.periodoBancoDias > 0 ->
            dataInicio.plusDays(versaoJornada.periodoBancoDias.toLong())

        versaoJornada.periodoBancoSemanas > 0 ->
            dataInicio.plusWeeks(versaoJornada.periodoBancoSemanas.toLong())

        versaoJornada.periodoBancoMeses > 0 ->
            dataInicio.plusMonths(versaoJornada.periodoBancoMeses.toLong())

        versaoJornada.periodoBancoAnos > 0 ->
            dataInicio.plusYears(versaoJornada.periodoBancoAnos.toLong())

        else -> dataInicio
    }

    suspend fun obterCicloParaData(
        empregoId: Long,
        data: LocalDate
    ): CicloBancoHoras? {
        val versaoJornada = versaoJornadaRepository.buscarVigente(empregoId)
            ?: return null

        if (!versaoJornada.temBancoHoras) return null

        val dataInicioCicloAtual = versaoJornada.dataInicioCicloBancoAtual
            ?: return null

        if (data.isBefore(dataInicioCicloAtual)) {
            val fechamento = fechamentoRepository.buscarPorData(empregoId, data)
            return fechamento?.let {
                CicloBancoHoras(
                    dataInicio = it.dataInicioPeriodo,
                    dataFim = it.dataFimPeriodo,
                    saldoInicialMinutos = 0,
                    saldoAtualMinutos = it.saldoAnteriorMinutos,
                    fechamento = it,
                    isCicloAtual = false
                )
            }
        }

        return obterCicloAtual(empregoId, versaoJornada, data)
    }

    sealed class Resultado {
        data class CicloAtualValido(val ciclo: CicloBancoHoras) : Resultado()
        data class TransicaoRealizada(
            val cicloAtual: CicloBancoHoras,
            val ciclosFechados: List<FechamentoPeriodo>
        ) : Resultado()

        data object BancoNaoHabilitado : Resultado()
        data class Erro(val texto: TextoDominio) : Resultado()
    }
}
