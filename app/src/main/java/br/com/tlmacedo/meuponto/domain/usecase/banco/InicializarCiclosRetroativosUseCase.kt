// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/InicializarCiclosRetroativosUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.plural
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * UseCase responsável por inicializar ciclos retroativos do banco de horas.
 *
 * Baseado na dataInicioCicloBancoAtual informada pelo usuário, calcula ciclos
 * anteriores retroativamente até encontrar o primeiro registro de ponto.
 *
 * @author Thiago
 * @since 6.2.0
 * @updated 8.0.0 - Migrado para usar VersaoJornadaRepository
 */
class InicializarCiclosRetroativosUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val fechamentoRepository: FechamentoPeriodoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) {

    /**
     * Inicializa os ciclos retroativos para um emprego.
     *
     * @param empregoId ID do emprego
     * @param forcarRecriacao Se true, recria mesmo se já existirem fechamentos
     * @return Resultado da operação
     */
    suspend operator fun invoke(
        empregoId: Long,
        forcarRecriacao: Boolean = false
    ): Resultado {
        val versaoJornada = versaoJornadaRepository.buscarVigente(empregoId)
            ?: return Resultado.Erro(TextoBancoHoras.VERSAO_JORNADA_NAO_ENCONTRADA.texto())

        if (!versaoJornada.temBancoHoras) {
            return Resultado.BancoNaoHabilitado
        }

        val dataInicioCicloAtual = versaoJornada.dataInicioCicloBancoAtual
            ?: return Resultado.Erro(TextoBancoHoras.INICIO_CICLO_NAO_CONFIGURADO.texto())

        // Verificar se já existem fechamentos (evita reprocessar)
        val fechamentosExistentes = fechamentoRepository.buscarPorEmpregoId(empregoId)
            .filter { it.tipo == TipoFechamento.CICLO_BANCO_AUTOMATICO }

        if (fechamentosExistentes.isNotEmpty() && !forcarRecriacao) {
            return Resultado.JaInicializado(fechamentosExistentes.size)
        }

        // Buscar primeiro ponto registrado
        val primeiroPonto = pontoRepository.buscarPrimeiraData(empregoId)
            ?: return Resultado.SemRegistros

        // Calcular ciclos retroativos
        val ciclosRetroativos = calcularCiclosRetroativos(
            versaoJornada = versaoJornada,
            dataInicioCicloAtual = dataInicioCicloAtual,
            dataPrimeiroPonto = primeiroPonto
        )

        garantirMarcadorZeramentoAutomatico(
            empregoId = empregoId,
            dataInicioCiclo = dataInicioCicloAtual,
            dataAtual = LocalDate.now(),
            origem = "Inicialização retroativa do ciclo atual"
        )

        if (ciclosRetroativos.isEmpty()) {
            return Resultado.Sucesso(
                ciclosCriados = 0,
                texto = TextoBancoHoras.NENHUM_CICLO_RETROATIVO.texto()
            )
        }

        // Criar fechamentos para cada ciclo retroativo
        val fechamentosCriados = mutableListOf<FechamentoPeriodo>()

        for (ciclo in ciclosRetroativos) {
            // Verificar se já existe fechamento para este período
            val jaExiste = fechamentosExistentes.any {
                it.dataInicioPeriodo == ciclo.dataInicio && it.dataFimPeriodo == ciclo.dataFim
            }

            if (jaExiste && !forcarRecriacao) continue

            // Calcular saldo do ciclo (mesmo motor de FecharCicloUseCase/VerificarCicloPendenteUseCase)
            val saldoCiclo = calcularBancoHorasUseCase.calcularParaPeriodo(
                empregoId = empregoId,
                dataInicio = ciclo.dataInicio,
                dataFim = ciclo.dataFim
            )

            // Criar fechamento
            val fechamento = FechamentoPeriodo(
                empregoId = empregoId,
                dataFechamento = ciclo.dataFim.plusDays(1),
                dataInicioPeriodo = ciclo.dataInicio,
                dataFimPeriodo = ciclo.dataFim,
                saldoAnteriorMinutos = saldoCiclo.bancoHoras.saldoTotalMinutos,
                tipo = TipoFechamento.CICLO_BANCO_AUTOMATICO,
                observacao = "Fechamento retroativo gerado automaticamente",
                criadoEm = LocalDateTime.now()
            )

            fechamentoRepository.inserir(fechamento)
            fechamentosCriados.add(fechamento)

            garantirMarcadorZeramentoAutomatico(
                empregoId = empregoId,
                dataInicioCiclo = ciclo.dataInicio,
                dataAtual = LocalDate.now(),
                origem = "Ciclo retroativo ${ciclo.dataInicio} ~ ${ciclo.dataFim}"
            )
        }

        return Resultado.Sucesso(
            ciclosCriados = fechamentosCriados.size,
            texto = TextoBancoHoras.CICLOS_RETROATIVOS_CRIADOS.plural(fechamentosCriados.size, fechamentosCriados.size)
        )
    }

    /**
     * Calcula os ciclos retroativos necessários.
     */
    private fun calcularCiclosRetroativos(
        versaoJornada: VersaoJornada,
        dataInicioCicloAtual: LocalDate,
        dataPrimeiroPonto: LocalDate
    ): List<CicloInfo> {
        val ciclos = mutableListOf<CicloInfo>()
        var dataInicioCiclo = dataInicioCicloAtual

        // Retroceder ciclo por ciclo até antes do primeiro ponto
        while (true) {
            val dataInicioCicloAnterior =
                calcularInicioCicloAnterior(dataInicioCiclo, versaoJornada)
            val dataFimCicloAnterior = dataInicioCiclo.minusDays(1)

            // Se o início do ciclo anterior é posterior ao primeiro ponto,
            // significa que há registros nesse ciclo
            if (dataInicioCicloAnterior.isAfter(dataPrimeiroPonto)) {
                ciclos.add(
                    CicloInfo(
                        dataInicio = dataInicioCicloAnterior,
                        dataFim = dataFimCicloAnterior
                    )
                )
                dataInicioCiclo = dataInicioCicloAnterior
            } else {
                // Último ciclo que contém o primeiro ponto
                if (dataPrimeiroPonto <= dataFimCicloAnterior) {
                    ciclos.add(
                        CicloInfo(
                            dataInicio = dataInicioCicloAnterior,
                            dataFim = dataFimCicloAnterior
                        )
                    )
                }
                break
            }

            // Limite de segurança (máximo 10 anos de ciclos)
            if (ciclos.size > 20) break
        }

        // Retornar em ordem cronológica (mais antigo primeiro)
        return ciclos.reversed()
    }

    private suspend fun garantirMarcadorZeramentoAutomatico(
        empregoId: Long,
        dataInicioCiclo: LocalDate,
        dataAtual: LocalDate,
        origem: String
    ) {
        if (dataInicioCiclo.isAfter(dataAtual)) return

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

    private fun calcularInicioCicloAnterior(
        dataInicioCicloAtual: LocalDate,
        versaoJornada: VersaoJornada
    ): LocalDate = when {
        versaoJornada.periodoBancoSemanas > 0 ->
            dataInicioCicloAtual.minusWeeks(versaoJornada.periodoBancoSemanas.toLong())

        versaoJornada.periodoBancoMeses > 0 ->
            dataInicioCicloAtual.minusMonths(versaoJornada.periodoBancoMeses.toLong())

        else -> dataInicioCicloAtual
    }

    private data class CicloInfo(
        val dataInicio: LocalDate,
        val dataFim: LocalDate
    )

    sealed class Resultado {
        data class Sucesso(
            val ciclosCriados: Int,
            val texto: TextoDominio
        ) : Resultado()

        data class JaInicializado(val quantidadeCiclos: Int) : Resultado()
        data object SemRegistros : Resultado()
        data object BancoNaoHabilitado : Resultado()
        data class Erro(val texto: TextoDominio) : Resultado()
    }
}
