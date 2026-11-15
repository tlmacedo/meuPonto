// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RegistrarPontoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.PontoConstants
import br.com.tlmacedo.meuponto.domain.model.auditoria.OrigemRegistro
import br.com.tlmacedo.meuponto.domain.model.proximoPontoDescricao
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Caso de uso para registrar um novo ponto.
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 12.0.0 - Integração com VersaoJornada para validações e tolerância
 */
class RegistrarPontoUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val preferenciasRepository: PreferenciasRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val calcularHoraConsideradaUseCase: CalcularHoraConsideradaUseCase,
    private val recalcularPontosDiaUseCase: RecalcularPontosDiaUseCase
) {

    sealed class Resultado {
        data class Sucesso(
            val ponto: Ponto,
            val mensagem: String
        ) : Resultado() {
            val pontoId: Long get() = ponto.id
        }

        data object SemEmpregoAtivo : Resultado()
        data class HorarioInvalido(val motivo: String) : Resultado()
        data class LimiteAtingido(val limite: Int) : Resultado()
        data class Validacao(val erros: List<String>) : Resultado()
        data class NsrObrigatorio(val tipoNsr: br.com.tlmacedo.meuponto.domain.model.TipoNsr) :
            Resultado()

        data object LocalizacaoObrigatoria : Resultado()
        data object VersaoNaoEncontrada : Resultado()
        data class Erro(val mensagem: String) : Resultado()
    }

    data class Parametros(
        val empregoId: Long? = null,
        val dataHora: LocalDateTime? = null,
        val dataCompetencia: LocalDate? = null,
        val observacao: String? = null,
        val nsr: String? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
        val endereco: String? = null,
        val nsrAutoFilled: Boolean = false,
        val horaAutoFilled: Boolean = false,
        val dataAutoFilled: Boolean = false,
        val origemRegistro: OrigemRegistro = OrigemRegistro.MANUAL
    )

    suspend operator fun invoke(parametros: Parametros = Parametros()): Resultado {
        return try {
            val empregoId = parametros.empregoId
                ?: preferenciasRepository.obterEmpregoAtivoId()
                ?: return Resultado.SemEmpregoAtivo

            val dataHoraOriginal = parametros.dataHora ?: LocalDateTime.now()
            val dataHora = dataHoraOriginal.truncatedTo(ChronoUnit.MINUTES)
            val data = parametros.dataCompetencia ?: dataHora.toLocalDate()

            // 1. Buscar Versão da Jornada para a data do ponto
            val versaoJornada = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)
                ?: return Resultado.VersaoNaoEncontrada

            // 2. Buscar configurações fixas do emprego
            val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)

            // 3. Validar NSR obrigatório.
            // Habilitar NSR apenas libera o campo; a obrigatoriedade é configurável.
            if (
                configuracao?.habilitarNsr == true &&
                configuracao.nsrObrigatorio &&
                parametros.nsr.isNullOrBlank()
            ) {
                return Resultado.NsrObrigatorio(configuracao.tipoNsr)
            }

            // 4. Validar localização obrigatória.
            // Habilitar localização apenas permite capturar/vincular coordenadas.
            if (
                configuracao?.habilitarLocalizacao == true &&
                configuracao.localizacaoObrigatoria
            ) {
                if (parametros.latitude == null || parametros.longitude == null) {
                    return Resultado.LocalizacaoObrigatoria
                }
            }

            val pontosNoDia = pontoRepository.buscarPorEmpregoEData(empregoId, data)

            // 5. Verifica limite de pontos
            if (pontosNoDia.size >= PontoConstants.MAX_PONTOS) {
                return Resultado.LimiteAtingido(PontoConstants.MAX_PONTOS)
            }

            // 6. Determina o índice correto baseado na ordem cronológica (mesmo se inserido fora de ordem)
            val indicePonto = pontosNoDia.count { it.dataHora.isBefore(dataHora) }
            val tipoDescricao = proximoPontoDescricao(indicePonto)

            // 7. Calcula hora considerada com tolerância (usa a versão encontrada no passo 1)
            val horaConsiderada: LocalTime = calcularHoraConsideradaUseCase(
                empregoId = empregoId,
                dataHora = dataHora,
                indicePonto = indicePonto,
                dataCompetencia = data
            )

            // Regra de integridade:
            // se a configuração exige comentário para hora extra acima do limite,
            // o bloqueio precisa acontecer no domínio, não apenas na UI.
            //
            // Isso protege também chamadas vindas de Wear OS, OCR, integrações
            // ou qualquer outro fluxo que use RegistrarPontoUseCase diretamente.
            if (
                deveExigirComentarioHoraExtra(
                    configuracaoObrigatoria = configuracao?.comentarioObrigatorioHoraExtra == true,
                    limiteHoraExtraSemComentario = configuracao?.limiteHoraExtraSemComentario ?: 0,
                    jornadaPrevistaMinutos = versaoJornada.jornadaTrabalhoDiariaMinutos,
                    pontosNoDia = pontosNoDia,
                    data = data,
                    dataHoraNovoPonto = dataHora,
                    horaConsideradaNovoPonto = horaConsiderada,
                    observacao = parametros.observacao
                )
            ) {
                return Resultado.Validacao(
                    listOf(
                        "A observação é obrigatória quando há horas extras acima de " +
                                "${configuracao?.limiteHoraExtraSemComentario ?: 0} min."
                    )
                )
            }

            val agora = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
            val ponto = Ponto(
                empregoId = empregoId,
                dataHora = dataHora,
                data = data,
                horaConsiderada = horaConsiderada,
                observacao = parametros.observacao,
                nsr = parametros.nsr,
                latitude = parametros.latitude,
                longitude = parametros.longitude,
                endereco = parametros.endereco,
                nsrAutoFilled = parametros.nsrAutoFilled,
                horaAutoFilled = parametros.horaAutoFilled,
                dataAutoFilled = parametros.dataAutoFilled,
                origemRegistro = parametros.origemRegistro,
                criadoEm = agora,
                atualizadoEm = agora
            )

            val id = pontoRepository.inserir(ponto)
            val resultadoRecalculo = recalcularPontosDiaUseCase(empregoId = empregoId, data = data)
            // CHM-20261114-6DC1A4B5: o recálculo devolve Erro/ContextoNaoEncontrado sem
            // lançar exceção; antes esse resultado era descartado e a tolerância deixava
            // de ser gravada sem rastro. Agora fica no log, com esperado x recebido.
            if (resultadoRecalculo !is RecalcularPontosResultado.Sucesso) {
                Timber.w(
                    "evento=registro_recalculo_nao_concluido empregoId=%d pontoId=%d data=%s esperado=Sucesso recebido=%s",
                    empregoId,
                    id,
                    data,
                    resultadoRecalculo
                )
            }
            val pontoSalvo = pontoRepository.buscarPorId(id) ?: ponto.copy(id = id)
            Timber.i(
                "Ponto registrado com sucesso empregoId=%d pontoId=%d indice=%d data=%s ajusteTolerancia=%s",
                empregoId,
                pontoSalvo.id,
                indicePonto,
                data,
                pontoSalvo.temAjusteTolerancia
            )

            // Mensagem inclui informação de tolerância se aplicada
            val mensagem = buildString {
                append("$tipoDescricao registrada às ${pontoSalvo.horaFormatada}")
                if (pontoSalvo.temAjusteTolerancia) {
                    append(" (considerado: ${pontoSalvo.horaConsideradaFormatada})")
                }
            }

            Resultado.Sucesso(pontoSalvo, mensagem)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao registrar ponto")
            Resultado.Erro("Erro ao registrar ponto: ${e.message}")
        }
    }

    suspend fun registrarAgora(empregoId: Long? = null): Resultado {
        return invoke(Parametros(empregoId = empregoId))
    }

    suspend fun registrarManual(
        data: LocalDate,
        hora: LocalTime,
        empregoId: Long? = null,
        nsr: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        endereco: String? = null
    ): Resultado {
        return invoke(
            Parametros(
                empregoId = empregoId,
                dataHora = LocalDateTime.of(data, hora),
                dataCompetencia = data,
                nsr = nsr,
                latitude = latitude,
                longitude = longitude,
                endereco = endereco
            )
        )
    }

    /**
     * Verifica se o novo ponto gera hora extra acima do limite configurado
     * e se a observação está ausente.
     *
     * A comparação é estritamente maior que o limite: se o usuário permitir
     * 20 minutos sem justificativa, exatamente 20 minutos ainda são permitidos.
     *
     * A validação só bloqueia quando o novo ponto fecha um par de entrada/saída.
     * Se o usuário está apenas registrando uma entrada, ainda não existe jornada
     * completa suficiente para decidir sobre hora extra.
     */
    private fun deveExigirComentarioHoraExtra(
        configuracaoObrigatoria: Boolean,
        limiteHoraExtraSemComentario: Int,
        jornadaPrevistaMinutos: Int,
        pontosNoDia: List<Ponto>,
        data: LocalDate,
        dataHoraNovoPonto: LocalDateTime,
        horaConsideradaNovoPonto: LocalTime,
        observacao: String?
    ): Boolean {
        if (!configuracaoObrigatoria) return false
        if (!observacao.isNullOrBlank()) return false

        val quantidadeAposRegistro = pontosNoDia.size + 1

        // Quantidade ímpar significa jornada/turno em andamento.
        if (quantidadeAposRegistro % 2 != 0) return false

        val minutosTrabalhados = calcularMinutosTrabalhadosComNovoPonto(
            pontosNoDia = pontosNoDia,
            data = data,
            dataHoraNovoPonto = dataHoraNovoPonto,
            horaConsideradaNovoPonto = horaConsideradaNovoPonto
        )

        val minutosHoraExtra = minutosTrabalhados - jornadaPrevistaMinutos

        /*
         * Regra de negócio:
         * - Jornada prevista já deve ser a jornada efetiva da versão do emprego
         *   para o dia, ou seja, carga base + acréscimos aplicáveis.
         * - O comentário só passa a ser obrigatório quando a hora extra for
         *   maior que o limite configurado pelo usuário.
         */
        return minutosHoraExtra > limiteHoraExtraSemComentario
    }

    /**
     * Calcula os minutos trabalhados considerando os pontos existentes e o novo ponto.
     *
     * Usa hora considerada para respeitar tolerâncias já aplicadas.
     */
    private fun calcularMinutosTrabalhadosComNovoPonto(
        pontosNoDia: List<Ponto>,
        data: LocalDate,
        dataHoraNovoPonto: LocalDateTime,
        horaConsideradaNovoPonto: LocalTime
    ): Int {
        val dataHoraEfetivaNovoPonto =
            LocalDateTime.of(dataHoraNovoPonto.toLocalDate(), horaConsideradaNovoPonto)

        val pontosEfetivos = (
                pontosNoDia.map { it.dataHoraEfetiva } +
                        dataHoraEfetivaNovoPonto
                )
            .sorted()

        var totalMinutos = 0L

        for (indice in pontosEfetivos.indices step 2) {
            val entrada = pontosEfetivos.getOrNull(indice)
            val saida = pontosEfetivos.getOrNull(indice + 1)

            if (entrada != null && saida != null && saida.isAfter(entrada)) {
                totalMinutos += Duration.between(entrada, saida).toMinutes()
            }
        }

        return totalMinutos.toInt()
    }

}
