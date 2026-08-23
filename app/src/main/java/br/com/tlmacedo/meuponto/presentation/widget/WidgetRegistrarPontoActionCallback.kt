// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetRegistrarPontoActionCallback.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.domain.extensions.prioridade
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Localizacao
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularResumoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.presentation.MainActivity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * CHM-20260822-D8EEE0D0:
 * ActionCallback do Glance é instanciado por reflection (exige construtor
 * sem argumentos), então não recebe injeção via construtor do Hilt. O
 * EntryPoint é a forma suportada de acessar dependências do grafo do Hilt
 * nesse tipo de classe.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface RegistrarPontoWidgetEntryPoint {
    fun preferenciasRepository(): PreferenciasRepository
    fun configuracaoEmpregoRepository(): ConfiguracaoEmpregoRepository
    fun versaoJornadaRepository(): VersaoJornadaRepository
    fun registrarPontoUseCase(): RegistrarPontoUseCase
    fun locationService(): LocationService
    fun horarioDiaSemanaRepository(): HorarioDiaSemanaRepository
    fun pontoRepository(): PontoRepository
    fun ausenciaRepository(): AusenciaRepository
    fun calcularResumoDiaUseCase(): CalcularResumoDiaUseCase
}

/**
 * Ação de clique do widget 1x1 "Registro de ponto".
 *
 * Registra o ponto com a hora atual diretamente em segundo plano, sem abrir
 * o app — o widget existe justamente para evitar esse passo extra.
 *
 * As exigências configuráveis do emprego são tratadas de forma diferente
 * dependendo do que realmente impedem um registro silencioso:
 *
 * - Localização obrigatória: NÃO é motivo para abrir o app — a localização é
 *   capturada aqui mesmo, em segundo plano, via [LocationService] (o mesmo
 *   serviço que o modal da Home usa). Só cai para o app se a captura falhar
 *   (sem permissão/GPS) e a localização for de fato obrigatória.
 * - Exigir justificativa de inconsistência: também NÃO é motivo isolado para
 *   abrir o app — a opção só bloqueia de verdade quando o dia, com o novo
 *   ponto simulado, teria uma inconsistência real (mesmo cálculo do modal da
 *   Home). Se o dia estiver ok, registra direto.
 * - NSR obrigatório / foto obrigatória: essas sim são incompatíveis com um
 *   toque de widget (exigem digitar/OCR de comprovante ou tirar uma foto).
 *   Nesse caso o widget só registra direto se o usuário já tiver optado por
 *   "registro rápido" para ESTE widget especificamente (ver
 *   [MeuPontoWidget.Keys.KEY_REGISTRO_RAPIDO_HABILITADO]); na primeira vez
 *   que isso importaria, abre o app para perguntar, em vez de decidir
 *   sozinho por trás — essas duas opções normalmente existem por motivo de
 *   conformidade/antifraude, então pular sem avisar mudaria uma escolha do
 *   próprio usuário sem o seu conhecimento.
 */
class WidgetRegistrarPontoActionCallback : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            RegistrarPontoWidgetEntryPoint::class.java
        )

        val empregoId = entryPoint.preferenciasRepository().obterEmpregoAtivoId()
        if (empregoId == null) {
            Timber.w("evento=widget_registro_ponto_sem_emprego_ativo")
            abrirAppParaRegistro(context)
            return
        }

        val configuracao = entryPoint.configuracaoEmpregoRepository().buscarPorEmpregoId(empregoId)
        val hoje = LocalDate.now()
        val versaoJornada = entryPoint.versaoJornadaRepository()
            .buscarPorEmpregoEData(empregoId, hoje)

        val localizacao = capturarLocalizacaoSeHabilitada(entryPoint, configuracao)
        if (configuracao?.localizacaoObrigatoria == true && localizacao == null) {
            Timber.i(
                "evento=widget_registro_ponto_fallback_app motivo=localizacao_obrigatoria_indisponivel empregoId=%d",
                empregoId
            )
            abrirAppParaRegistro(context)
            return
        }

        if (versaoJornada?.exigeJustificativaInconsistencia == true) {
            val temProblemaReal = simularInconsistencia(entryPoint, empregoId, hoje)
            if (temProblemaReal) {
                Timber.i(
                    "evento=widget_registro_ponto_fallback_app motivo=inconsistencia_real_exige_justificativa empregoId=%d",
                    empregoId
                )
                abrirAppParaRegistro(context)
                return
            }
        }

        val precisaNsr = configuracao?.habilitarNsr == true && configuracao.nsrObrigatorio
        val precisaFoto = configuracao?.fotoObrigatoria == true

        if (precisaNsr || precisaFoto) {
            val registroRapidoHabilitado = getAppWidgetState(
                context,
                PreferencesGlanceStateDefinition,
                glanceId
            )[MeuPontoWidget.Keys.KEY_REGISTRO_RAPIDO_HABILITADO]

            when (registroRapidoHabilitado) {
                true -> {
                    Timber.i(
                        "evento=widget_registro_rapido_sem_nsr_foto empregoId=%d precisaNsr=%s precisaFoto=%s",
                        empregoId, precisaNsr, precisaFoto
                    )
                    registrarERefletirResultado(context, entryPoint, empregoId, localizacao)
                    return
                }

                false -> {
                    Timber.i(
                        "evento=widget_registro_ponto_fallback_app motivo=registro_rapido_recusado empregoId=%d",
                        empregoId
                    )
                    abrirAppParaRegistro(context)
                    return
                }

                null -> {
                    Timber.i(
                        "evento=widget_registro_ponto_pergunta_registro_rapido empregoId=%d precisaNsr=%s precisaFoto=%s",
                        empregoId, precisaNsr, precisaFoto
                    )
                    abrirAppParaPerguntarRegistroRapido(context, glanceId, empregoId, localizacao)
                    return
                }
            }
        }

        registrarERefletirResultado(context, entryPoint, empregoId, localizacao)
    }

    private suspend fun capturarLocalizacaoSeHabilitada(
        entryPoint: RegistrarPontoWidgetEntryPoint,
        configuracao: ConfiguracaoEmprego?
    ): Localizacao? {
        if (configuracao?.habilitarLocalizacao != true) return null

        val locationService = entryPoint.locationService()
        if (!locationService.hasLocationPermission()) return null

        return try {
            val localizacao = locationService.getCurrentLocation() ?: return null
            val endereco = locationService.getAddressFromLocation(
                localizacao.latitude,
                localizacao.longitude
            )
            localizacao.copy(endereco = endereco)
        } catch (e: Exception) {
            Timber.w(e, "evento=widget_registro_ponto_erro_captura_localizacao")
            null
        }
    }

    /**
     * Simula o novo ponto (agora) junto aos pontos já existentes no dia e
     * reaproveita o mesmo CalcularResumoDiaUseCase usado pelo modal da Home
     * (HomeViewModel.confirmarRegistroPontoModal) para saber se essa
     * inclusão geraria uma inconsistência real — em vez de bloquear sempre
     * que a opção "exigir justificativa" estiver ligada.
     */
    private suspend fun simularInconsistencia(
        entryPoint: RegistrarPontoWidgetEntryPoint,
        empregoId: Long,
        hoje: LocalDate
    ): Boolean {
        return try {
            val agora = LocalDateTime.now()
            val pontosHoje = entryPoint.pontoRepository().buscarPorEmpregoEData(empregoId, hoje)
            val diaSemana = DiaSemana.fromJavaDayOfWeek(hoje.dayOfWeek)
            val horarioDiaSemana = entryPoint.horarioDiaSemanaRepository()
                .buscarPorEmpregoEDia(empregoId, diaSemana)
            val tipoAusencia = entryPoint.ausenciaRepository()
                .buscarPorData(empregoId, hoje)
                .maxByOrNull { it.tipo.prioridade }
                ?.tipo

            val resumoComNovoPonto = entryPoint.calcularResumoDiaUseCase()(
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
             * dá pra confirmar que o dia está ok, é mais seguro abrir o app
             * (fail-closed), já que essa opção existe para exigir uma
             * justificativa manual quando há inconsistência.
             */
            Timber.w(e, "evento=widget_registro_ponto_erro_simulacao_inconsistencia")
            true
        }
    }

    private suspend fun registrarERefletirResultado(
        context: Context,
        entryPoint: RegistrarPontoWidgetEntryPoint,
        empregoId: Long,
        localizacao: Localizacao?
    ) {
        val parametros = RegistrarPontoUseCase.Parametros(
            empregoId = empregoId,
            latitude = localizacao?.latitude,
            longitude = localizacao?.longitude,
            endereco = localizacao?.endereco
        )

        when (val resultado = entryPoint.registrarPontoUseCase()(parametros)) {
            is RegistrarPontoUseCase.Resultado.Sucesso -> {
                Timber.i(
                    "evento=widget_registro_ponto_sucesso empregoId=%d pontoId=%d",
                    empregoId, resultado.pontoId
                )
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, resultado.mensagem, Toast.LENGTH_SHORT).show()
                }
                WidgetUpdateWorker.scheduleNow(context)
            }

            else -> {
                Timber.w(
                    "evento=widget_registro_ponto_fallback_app empregoId=%d motivo=%s",
                    empregoId, resultado::class.simpleName
                )
                abrirAppParaRegistro(context)
            }
        }
    }

    private fun abrirAppParaRegistro(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_REGISTRAR_PONTO
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        context.startActivity(intent)
    }

    private fun abrirAppParaPerguntarRegistroRapido(
        context: Context,
        glanceId: GlanceId,
        empregoId: Long,
        localizacao: Localizacao?
    ) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_CONFIRMAR_REGISTRO_RAPIDO_WIDGET
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(MainActivity.EXTRA_EMPREGO_ID, empregoId)
            localizacao?.let {
                putExtra(MainActivity.EXTRA_LATITUDE, it.latitude)
                putExtra(MainActivity.EXTRA_LONGITUDE, it.longitude)
                it.endereco?.let { endereco -> putExtra(MainActivity.EXTRA_ENDERECO, endereco) }
            }
        }
        context.startActivity(intent)
    }
}
