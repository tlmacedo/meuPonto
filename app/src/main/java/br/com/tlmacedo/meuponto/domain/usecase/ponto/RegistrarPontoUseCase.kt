// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RegistrarPontoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.PontoConstants
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.model.auditoria.OrigemRegistro
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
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
            /** "Entrada registrada às 08:00", com a hora considerada quando a tolerância ajustou. */
            val texto: TextoDominio,
            /** Entrada ou saída do ponto gravado, na ordem do dia dele. */
            val tipo: TipoPonto
        ) : Resultado() {
            val pontoId: Long get() = ponto.id
        }

        data object SemEmpregoAtivo : Resultado()
        data class HorarioInvalido(val motivo: String) : Resultado()
        data class LimiteAtingido(val limite: Int) : Resultado()
        data class IntervaloMinimo(val conflito: ConflitoIntervalo) : Resultado()
        data class Validacao(val erros: List<TextoDominio>) : Resultado()
        data class NsrObrigatorio(val tipoNsr: br.com.tlmacedo.meuponto.domain.model.TipoNsr) :
            Resultado()

        data object LocalizacaoObrigatoria : Resultado()
        data object VersaoNaoEncontrada : Resultado()
        data class Erro(val texto: TextoDominio) : Resultado()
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

    suspend operator fun invoke(parametros: Parametros = Parametros()): Resultado =
        IntervaloMinimoPontosRegra.gravacao.withLock { registrar(parametros) }

    private suspend fun registrar(parametros: Parametros): Resultado {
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

            // 5.1 C-61: nada a menos de 5 minutos de um ponto já gravado (inclui duplicado).
            IntervaloMinimoPontosRegra.buscarConflito(pontoRepository, empregoId, dataHora)?.let {
                Timber.i(
                    "evento=registro_recusado_intervalo_minimo empregoId=%d pretendido=%s conflito=%s",
                    empregoId, dataHora, it.ponto.dataHora
                )
                return Resultado.IntervaloMinimo(it)
            }

            // 6. Determina o índice correto baseado na ordem cronológica (mesmo se inserido fora de ordem)
            val indicePonto = pontosNoDia.count { it.dataHora.isBefore(dataHora) }
            val tipo = TipoPonto.getTipoPorIndice(indicePonto)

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
                ComentarioHoraExtraRegra.exigido(
                    configuracaoObrigatoria = configuracao?.comentarioObrigatorioHoraExtra == true,
                    limiteHoraExtraSemComentario = configuracao?.limiteHoraExtraSemComentario ?: 0,
                    jornadaPrevistaMinutos = versaoJornada.jornadaTrabalhoDiariaMinutos,
                    pontosNoDia = pontosNoDia,
                    dataHoraNovoPonto = dataHora,
                    horaConsideradaNovoPonto = horaConsiderada,
                    observacao = parametros.observacao
                )
            ) {
                return Resultado.Validacao(
                    listOf(
                        TextoPonto.OBSERVACAO_OBRIGATORIA_HORA_EXTRA.texto(
                            configuracao?.limiteHoraExtraSemComentario ?: 0
                        )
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
            val texto = if (pontoSalvo.temAjusteTolerancia) {
                TextoPonto.REGISTRADA_AS_COM_CONSIDERADA.texto(
                    tipo.texto(), pontoSalvo.horaFormatada, pontoSalvo.horaConsideradaFormatada
                )
            } else {
                TextoPonto.REGISTRADA_AS.texto(tipo.texto(), pontoSalvo.horaFormatada)
            }

            Resultado.Sucesso(pontoSalvo, texto, tipo)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao registrar ponto")
            Resultado.Erro(TextoPonto.REGISTRAR_FALHOU.texto(e.comoArgumento()))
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
}
