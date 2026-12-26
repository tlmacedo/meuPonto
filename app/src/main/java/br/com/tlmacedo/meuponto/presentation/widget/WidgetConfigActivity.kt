// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetConfigActivity.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Tela de configuração por instância dos widgets "Resumo do dia", "Últimos
 * registros" e "Resumo detalhado" — acionada pelo sistema ao adicionar o
 * widget (ou por "Configurações" no toque longo), no mesmo padrão do widget
 * de Clima do Android. Cada widget colado na tela pode ter seu próprio ajuste
 * de fundo/fonte, já que o estado é lido/gravado por `GlanceId`.
 */
@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    @Inject
    lateinit var preferenciasRepository: PreferenciasRepository

    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent.extras
            ?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val resolvido = resolverWidget(appWidgetId)
        if (resolvido == null) {
            finish()
            return
        }
        val (widget, titulo) = resolvido
        val tipo = widget::class.simpleName ?: titulo

        setContent {
            MeuPontoTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    WidgetConfigScreen(
                        titulo = titulo,
                        tipo = tipo,
                        appWidgetId = appWidgetId,
                        widget = widget,
                        preferenciasRepository = preferenciasRepository,
                        authRepository = authRepository,
                        onConcluido = {
                            val resultValue = Intent()
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            setResult(Activity.RESULT_OK, resultValue)
                            finish()
                        },
                        onCancelar = { finish() }
                    )
                }
            }
        }
    }

    private fun resolverWidget(appWidgetId: Int): Pair<GlanceAppWidget, String>? {
        val provider = AppWidgetManager.getInstance(this)
            .getAppWidgetInfo(appWidgetId)
            ?.provider
            ?: return null

        return when (provider.className) {
            "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetReceiver" ->
                MeuPontoWidget() to getString(R.string.widget_resumo_do_dia)

            "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetRegistrosReceiver" ->
                MeuPontoWidgetRegistros() to getString(R.string.widget_ultimos_registros)

            "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetDetalhadoReceiver" ->
                MeuPontoWidgetDetalhado() to getString(R.string.widget_resumo_detalhado)

            "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoTotalReceiver" ->
                MeuPontoWidgetSaldoTotal() to getString(R.string.widget_banco_de_horas)

            "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoDiaReceiver" ->
                MeuPontoWidgetSaldoDia() to getString(R.string.widget_saldo_do_dia)

            "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetTrabDiaReceiver" ->
                MeuPontoWidgetTrabDia() to getString(R.string.widget_trabalhado_no_dia)

            "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetFeriasCountdownReceiver" ->
                MeuPontoWidgetFeriasCountdown() to getString(R.string.widget_contador_de_ferias)

            else -> null
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    titulo: String,
    tipo: String,
    appWidgetId: Int,
    widget: GlanceAppWidget,
    preferenciasRepository: PreferenciasRepository,
    authRepository: AuthRepository,
    onConcluido: () -> Unit,
    onCancelar: () -> Unit
) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()

    var carregado by remember { mutableStateOf(false) }
    var fundoAtivado by remember { mutableStateOf(true) }
    var modo by remember { mutableStateOf("solido") }
    var corInicio by remember { mutableStateOf<Int?>(null) }
    var corFim by remember { mutableStateOf<Int?>(null) }
    var corPadraoTema by remember { mutableStateOf(WidgetBackgroundDefaults.corPadrao(null)) }
    var ajusteFonte by remember { mutableStateOf(0) }
    var mostrarPrompt by remember { mutableStateOf(false) }
    var nomeUsuario by remember { mutableStateOf<String?>(null) }
    var padraoOutroWidget by remember { mutableStateOf<WidgetConfigPadrao?>(null) }

    suspend fun salvarConfiguracao() {
        val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
        updateAppWidgetState(context, glanceId) { estado ->
            estado[MeuPontoWidget.Keys.KEY_FUNDO_ATIVADO] = fundoAtivado
            estado[MeuPontoWidget.Keys.KEY_FUNDO_MODO] = modo
            val ci = corInicio
            val cf = corFim
            if (ci != null) {
                estado[MeuPontoWidget.Keys.KEY_FUNDO_COR_INICIO] = ci
            } else {
                estado.remove(MeuPontoWidget.Keys.KEY_FUNDO_COR_INICIO)
            }
            if (cf != null && modo == "gradiente") {
                estado[MeuPontoWidget.Keys.KEY_FUNDO_COR_FIM] = cf
            } else {
                estado.remove(MeuPontoWidget.Keys.KEY_FUNDO_COR_FIM)
            }
            estado[MeuPontoWidget.Keys.KEY_FONTE_AJUSTE] = ajusteFonte
            estado[MeuPontoWidget.Keys.KEY_CONFIGURADO_UMA_VEZ] = true
        }
        WidgetConfigDefaults.salvar(
            context, tipo,
            WidgetConfigPadrao(fundoAtivado, modo, corInicio, corFim, ajusteFonte)
        )
        widget.update(context, glanceId)
        WidgetUpdateWorker.scheduleNow(context)
    }

    LaunchedEffect(appWidgetId) {
        val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
        val prefs: Preferences =
            getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
        val configuradoUmaVez = prefs[MeuPontoWidget.Keys.KEY_CONFIGURADO_UMA_VEZ] == true
        corPadraoTema =
            WidgetBackgroundDefaults.corPadrao(prefs[MeuPontoWidget.Keys.KEY_WIDGET_THEME])

        if (configuradoUmaVez) {
            fundoAtivado = prefs[MeuPontoWidget.Keys.KEY_FUNDO_ATIVADO] != false
            modo = prefs[MeuPontoWidget.Keys.KEY_FUNDO_MODO] ?: "solido"
            corInicio = prefs[MeuPontoWidget.Keys.KEY_FUNDO_COR_INICIO]
            corFim = prefs[MeuPontoWidget.Keys.KEY_FUNDO_COR_FIM]
            ajusteFonte = prefs[MeuPontoWidget.Keys.KEY_FONTE_AJUSTE] ?: 0
            mostrarPrompt = false
        } else {
            WidgetConfigDefaults.carregarPorTipo(context, tipo)?.let { padrao ->
                fundoAtivado = padrao.fundoAtivado
                modo = padrao.modo
                corInicio = padrao.corInicio
                corFim = padrao.corFim
                ajusteFonte = padrao.ajusteFonte
            }
            padraoOutroWidget = WidgetConfigDefaults.carregarUltimoUsado(context)
            nomeUsuario = preferenciasRepository.obterApelidoUsuario()?.takeIf { it.isNotBlank() }
                ?: authRepository.obterApelidoUltimoUsuario()?.takeIf { it.isNotBlank() }
            mostrarPrompt = true
        }
        carregado = true
    }

    if (mostrarPrompt) {
        PromptPersonalizarWidget(
            nomeUsuario = nomeUsuario,
            carregado = carregado,
            temOutraPersonalizacao = padraoOutroWidget != null,
            onPersonalizar = { mostrarPrompt = false },
            onUsarOutraPersonalizacao = {
                padraoOutroWidget?.let { padrao ->
                    fundoAtivado = padrao.fundoAtivado
                    modo = padrao.modo
                    corInicio = padrao.corInicio
                    corFim = padrao.corFim
                    ajusteFonte = padrao.ajusteFonte
                }
                escopo.launch {
                    salvarConfiguracao()
                    onConcluido()
                }
            },
            onManterPadrao = {
                escopo.launch {
                    salvarConfiguracao()
                    onConcluido()
                }
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(text = stringResource(R.string.widget_configurar), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = titulo,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
        )

        val corInicioEfetiva = corInicio ?: corPadraoTema
        val corFimEfetiva = corFim ?: corInicioEfetiva

        Text(text = stringResource(R.string.widget_tamanho_da_fonte), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(R.string.widget_ajuste_fino),
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(12.dp))

        PreviaWidget(
            fundoAtivado = fundoAtivado,
            modo = modo,
            corInicio = corInicioEfetiva,
            corFim = corFimEfetiva,
            ajusteFonte = ajusteFonte
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { ajusteFonte = (ajusteFonte - 1).coerceAtLeast(-4) },
                enabled = carregado && ajusteFonte > -4
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }

            Spacer(modifier = Modifier.width(20.dp))

            Text(
                text = if (ajusteFonte > 0) "+$ajusteFonte" else "$ajusteFonte",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.width(20.dp))

            Button(
                onClick = { ajusteFonte = (ajusteFonte + 1).coerceAtMost(8) },
                enabled = carregado && ajusteFonte < 8
            ) { Text("+", style = MaterialTheme.typography.titleLarge) }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.widget_fundo_ativado), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.widget_fundo_desligado),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(
                checked = fundoAtivado,
                onCheckedChange = { fundoAtivado = it },
                enabled = carregado
            )
        }

        if (fundoAtivado) {
            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                SeletorModo(
                    texto = stringResource(R.string.widget_cor_solida),
                    selecionado = modo == "solido",
                    onClick = { modo = "solido" },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                SeletorModo(
                    texto = stringResource(R.string.widget_gradiente),
                    selecionado = modo == "gradiente",
                    onClick = { modo = "gradiente" },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(if (modo == "gradiente") R.string.widget_cor_inicial else R.string.widget_cor_de_fundo),
                style = MaterialTheme.typography.labelLarge
            )
            ColorPickerHsv(
                corInicial = corInicioEfetiva,
                onCorChange = { corInicio = it }
            )

            if (modo == "gradiente") {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = stringResource(R.string.widget_cor_final), style = MaterialTheme.typography.labelLarge)
                ColorPickerHsv(
                    corInicial = corFimEfetiva,
                    onCorChange = { corFim = it }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(onClick = {
                corInicio = null
                corFim = null
            }) {
                Text(stringResource(R.string.widget_usar_cor_do_tema))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(onClick = onCancelar) { Text(stringResource(R.string.widget_cancelar)) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                enabled = carregado,
                onClick = {
                    escopo.launch {
                        salvarConfiguracao()
                        onConcluido()
                    }
                }
            ) { Text(stringResource(R.string.widget_salvar)) }
        }
    }
}

@Composable
private fun PromptPersonalizarWidget(
    nomeUsuario: String?,
    carregado: Boolean,
    temOutraPersonalizacao: Boolean,
    onPersonalizar: () -> Unit,
    onUsarOutraPersonalizacao: () -> Unit,
    onManterPadrao: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (!nomeUsuario.isNullOrBlank()) {
                stringResource(R.string.widget_personalizar_nome, nomeUsuario)
            } else {
                stringResource(R.string.widget_personalizar)
            },
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onPersonalizar,
            enabled = carregado,
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.widget_sim_personalizar)) }

        if (temOutraPersonalizacao) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onUsarOutraPersonalizacao,
                enabled = carregado,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.widget_usar_outra)) }
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onManterPadrao,
            enabled = carregado,
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.widget_manter_padrao)) }
    }
}

@Composable
private fun SeletorModo(
    texto: String,
    selecionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selecionado) {
        Button(onClick = onClick, modifier = modifier) { Text(texto) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(texto) }
    }
}

/**
 * Prévia única que reage tanto ao fundo (sólido/gradiente/transparente)
 * quanto ao tamanho de fonte — antes eram duas prévias separadas
 * (`PreviaFundo` + `PreviaFonte`); o usuário só precisa de uma, já que as
 * duas customizações aparecem juntas no mesmo cartão do widget de verdade.
 */
@Composable
private fun PreviaWidget(
    fundoAtivado: Boolean,
    modo: String,
    corInicio: Int,
    corFim: Int,
    ajusteFonte: Int
) {
    val fontScale = LocalConfiguration.current.fontScale
    val fator = calcularFatorPreviewFonte(fontScale)
    val tituloSp = (11 * fator + ajusteFonte).coerceAtLeast(6f)
    val valorSp = faixaAutosizeValor(ajusteFonte).maxSp.toFloat()

    val (corTituloFundo, corValorFundo) = coresTextoPreviaWidget(corInicio)
    val corTitulo = if (fundoAtivado) corTituloFundo else MaterialTheme.colorScheme.onSurfaceVariant
    val corValor = if (fundoAtivado) corValorFundo else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        if (fundoAtivado) {
            val brush = if (modo == "gradiente") {
                Brush.verticalGradient(listOf(Color(corInicio), Color(corFim)))
            } else {
                Brush.verticalGradient(listOf(Color(corInicio), Color(corInicio)))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = brush)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.widget_previa_trab_hoje),
                fontSize = tituloSp.sp,
                fontWeight = FontWeight.Bold,
                color = corTitulo
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "00h 00m",
                fontSize = valorSp.sp,
                fontWeight = FontWeight.Bold,
                color = corValor
            )
        }
    }
}

/**
 * Color picker HSV custom (sem dependência externa): quadrado de
 * saturação/brilho + faixa de matiz, ambos com arraste direto. Roda na tela
 * de configuração (Compose UI comum), não dentro do widget — não tem
 * nenhuma das limitações do Glance.
 */
@Composable
private fun ColorPickerHsv(
    corInicial: Int,
    onCorChange: (Int) -> Unit
) {
    var hue by remember { mutableStateOf(0f) }
    var sat by remember { mutableStateOf(1f) }
    var value by remember { mutableStateOf(1f) }
    var inicializado by remember { mutableStateOf(false) }

    LaunchedEffect(corInicial) {
        if (!inicializado) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(corInicial, hsv)
            hue = hsv[0]
            sat = hsv[1]
            value = hsv[2]
            inicializado = true
        }
    }

    fun emitirCor() {
        val argb = android.graphics.Color.HSVToColor(255, floatArrayOf(hue, sat, value))
        onCorChange(argb)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        val quadradoTamanho = 180.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(quadradoTamanho)
                .clip(RoundedCornerShape(12.dp))
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        sat = (change.position.x / size.width).coerceIn(0f, 1f)
                        value = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                        emitirCor()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val corMatiz = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                drawRect(brush = Brush.horizontalGradient(listOf(Color.White, corMatiz)))
                drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))

                val thumbCenter = Offset(sat * size.width, (1f - value) * size.height)
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = thumbCenter,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        hue = (change.position.x / size.width * 360f).coerceIn(0f, 360f)
                        emitirCor()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cores = (0..360 step 30).map {
                    Color(android.graphics.Color.HSVToColor(floatArrayOf(it.toFloat(), 1f, 1f)))
                }
                drawRect(brush = Brush.horizontalGradient(cores))
                val x = (hue / 360f) * size.width
                drawCircle(
                    color = Color.White,
                    radius = size.height / 2f,
                    center = Offset(x, size.height / 2f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                )
            }
        }
    }
}
