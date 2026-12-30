// path: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RegistrarPontoSemUiUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.domain.extensions.prioridade
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Localizacao
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.auditoria.OrigemRegistro
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * CHM-20260822-D8EEE0D0:
 * Registra um ponto sem nenhuma UI guiada (widget de 1 toque, comando vindo
 * do relógio Wear OS) aplicando as mesmas regras que a tela Home aplicaria
 * no modal de confirmação, mas sem travar em exigências que só fazem
 * sentido bloquear de verdade:
 *
 * - Localização obrigatória: capturada aqui mesmo, em segundo plano
 *   ([LocationService]) — só bloqueia se a captura falhar de fato.
 * - Justificativa de inconsistência: só bloqueia quando o novo ponto,
 *   simulado junto aos pontos já existentes no dia, geraria uma
 *   inconsistência real — não só porque a opção está ligada.
 * - NSR obrigatório / foto obrigatória: incompatíveis com um registro sem
 *   UI (exigem digitar/OCR de comprovante ou tirar uma foto). Só são
 *   puladas quando o chamador passa `registroRapidoHabilitado = true`
 *   (consentimento explícito já dado para aquele canal específico).
 */
class RegistrarPontoSemUiUseCase @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val registrarPontoUseCase: RegistrarPontoUseCase,
    private val locationService: LocationService,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val calcularResumoDiaUseCase: CalcularResumoDiaUseCase
) {
    enum class Motivo {
        SEM_EMPREGO_ATIVO,
        LOCALIZACAO_OBRIGATORIA_INDISPONIVEL,
        INCONSISTENCIA_REAL_EXIGE_JUSTIFICATIVA,
        REGISTRO_RAPIDO_NAO_HABILITADO,
        INTERVALO_MINIMO,
        RESULTADO_INESPERADO
    }

    sealed class Resultado {
        data class Sucesso(val ponto: Ponto, val texto: TextoDominio) : Resultado()
        data class PrecisaAbrirApp(val motivo: Motivo) : Resultado()
        data class PrecisaConfirmarRegistroRapido(
            val empregoId: Long,
            val localizacao: Localizacao?
        ) : Resultado()
    }

    /**
     * @param registroRapidoHabilitado tri-estado de quem chama: `null` =
     * nunca perguntado (só faz sentido para canais com uma UI de pergunta,
     * como o widget — resulta em [Resultado.PrecisaConfirmarRegistroRapido]),
     * `true` = já consentiu pular NSR/foto, `false` = recusou ou o canal não
     * tem como perguntar (ex.: relógio).
     * @param origem canal que originou o registro rápido — usado para não gerar
     * pendência de geofencing quando a coordenada não foi capturada a tempo
     * (comum nesse fluxo, que roda em segundo plano sem UI).
     */
    suspend operator fun invoke(
        registroRapidoHabilitado: Boolean?,
        origem: OrigemRegistro = OrigemRegistro.WIDGET
    ): Resultado {
        val empregoId = preferenciasRepository.obterEmpregoAtivoId()
            ?: return Resultado.PrecisaAbrirApp(Motivo.SEM_EMPREGO_ATIVO)

        val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
        val hoje = LocalDate.now()
        val versaoJornada = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, hoje)

        val localizacao = capturarLocalizacaoSeHabilitada(configuracao)
        if (configuracao?.localizacaoObrigatoria == true && localizacao == null) {
            return Resultado.PrecisaAbrirApp(Motivo.LOCALIZACAO_OBRIGATORIA_INDISPONIVEL)
        }

        if (versaoJornada?.exigeJustificativaInconsistencia == true &&
            simularInconsistencia(empregoId, hoje)
        ) {
            return Resultado.PrecisaAbrirApp(Motivo.INCONSISTENCIA_REAL_EXIGE_JUSTIFICATIVA)
        }

        val precisaNsr = configuracao?.habilitarNsr == true && configuracao.nsrObrigatorio
        val precisaFoto = configuracao?.fotoObrigatoria == true

        if (precisaNsr || precisaFoto) {
            when (registroRapidoHabilitado) {
                true -> Unit
                false -> return Resultado.PrecisaAbrirApp(Motivo.REGISTRO_RAPIDO_NAO_HABILITADO)
                null -> return Resultado.PrecisaConfirmarRegistroRapido(empregoId, localizacao)
            }
        }

        return registrar(empregoId, localizacao, origem)
    }

    private suspend fun registrar(
        empregoId: Long,
        localizacao: Localizacao?,
        origem: OrigemRegistro
    ): Resultado {
        val parametros = RegistrarPontoUseCase.Parametros(
            empregoId = empregoId,
            latitude = localizacao?.latitude,
            longitude = localizacao?.longitude,
            endereco = localizacao?.endereco,
            origemRegistro = origem
        )

        return when (val resultado = registrarPontoUseCase(parametros)) {
            is RegistrarPontoUseCase.Resultado.Sucesso ->
                Resultado.Sucesso(resultado.ponto, resultado.texto)

            is RegistrarPontoUseCase.Resultado.IntervaloMinimo ->
                Resultado.PrecisaAbrirApp(Motivo.INTERVALO_MINIMO)

            else -> {
                Timber.w(
                    "evento=registrar_ponto_sem_ui_resultado_inesperado empregoId=%d motivo=%s",
                    empregoId, resultado::class.simpleName
                )
                Resultado.PrecisaAbrirApp(Motivo.RESULTADO_INESPERADO)
            }
        }
    }

    private suspend fun capturarLocalizacaoSeHabilitada(
        configuracao: ConfiguracaoEmprego?
    ): Localizacao? {
        if (configuracao?.habilitarLocalizacao != true) return null
        if (!locationService.hasLocationPermission()) return null

        return try {
            val localizacao = locationService.getCurrentLocation() ?: return null
            val endereco = locationService.getAddressFromLocation(
                localizacao.latitude,
                localizacao.longitude
            )
            localizacao.copy(endereco = endereco)
        } catch (e: Exception) {
            Timber.w(e, "evento=registrar_ponto_sem_ui_erro_captura_localizacao")
            null
        }
    }

    /**
     * Simula o novo ponto (agora) junto aos pontos já existentes no dia e
     * reaproveita o mesmo CalcularResumoDiaUseCase usado pelo modal da Home
     * (HomeRegistroPontoModal.confirmarRegistroPontoModal) para saber se essa
     * inclusão geraria uma inconsistência real.
     */
    private suspend fun simularInconsistencia(empregoId: Long, hoje: LocalDate): Boolean {
        return try {
            val agora = LocalDateTime.now()
            val pontosHoje = pontoRepository.buscarPorEmpregoEData(empregoId, hoje)
            val diaSemana = DiaSemana.fromJavaDayOfWeek(hoje.dayOfWeek)
            val horarioDiaSemana =
                horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)
            val tipoAusencia = ausenciaRepository.buscarPorData(empregoId, hoje)
                .maxByOrNull { it.tipo.prioridade }
                ?.tipo

            val resumoComNovoPonto = calcularResumoDiaUseCase(
                pontos = pontosHoje + Ponto(
                    id = 0,
                    empregoId = empregoId,
                    dataHora = agora,
                    horaConsiderada = agora.toLocalTime()
                ),
                data = hoje,
                horarioDiaSemana = horarioDiaSemana,
                tipoAusencia = tipoAusencia
            )

            resumoComNovoPonto.temProblemas
        } catch (e: Exception) {
            /*
             * Falha ao simular não pode liberar o registro silencioso: se não
             * dá pra confirmar que o dia está ok, é mais seguro exigir a
             * justificativa manual (fail-closed).
             */
            Timber.w(e, "evento=registrar_ponto_sem_ui_erro_simulacao_inconsistencia")
            true
        }
    }
}
