// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/MeuPontoWidget.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.MainActivity
import java.util.Locale
import androidx.glance.action.actionStartActivity as actionStartActivityClass

private val COLOR_POSITIVE = ColorProvider(Color(0xFF4CD964))
private const val COLOR_POSITIVE_ARGB = 0xFF4CD964.toInt()

/**
 * Cores padrão (ARGB) do fundo do widget por tema do app — expostas como
 * `Int` puro (não `ColorProvider`, que é privado a este arquivo) para a tela
 * de configuração (`WidgetConfigActivity`, Compose UI comum, não Glance)
 * conseguir mostrar/usar como valor inicial do seletor de cor.
 */
object WidgetBackgroundDefaults {
    fun corPadrao(temaId: String?): Int = when (temaId?.lowercase()) {
        "light", "claro", "light_premium" -> 0xE6F3F0FF.toInt()
        "amoled", "amoled_dark", "black", "preto" -> 0xE6000000.toInt()
        else -> 0xE6080814.toInt()
    }
}

private data class WidgetThemePalette(
    val id: String,
    val background: ColorProvider,
    val surface: ColorProvider,
    val surfaceAlt: ColorProvider,
    val border: ColorProvider,
    val primary: ColorProvider,
    val primarySoft: ColorProvider,
    val accentPink: ColorProvider,
    val accentPinkSoft: ColorProvider,
    val accentGreen: ColorProvider,
    val accentGreenSoft: ColorProvider,
    val accentBlue: ColorProvider,
    val accentBlueSoft: ColorProvider,
    val accentOrange: ColorProvider,
    val textPrimary: ColorProvider,
    val textSecondary: ColorProvider,
    val tagBg: ColorProvider,
    val textPrimaryArgb: Int,
    val textSecondaryArgb: Int,
    val accentPinkArgb: Int
)

// Acento (primary/primarySoft/tagBg) no azul da marca (#3059E3 claro / #7C94FF escuro), decisão do dono em
// 2026-11-21 (C-33). Superfícies, bordas e textos continuam com o matiz próprio de cada paleta.
private object WidgetThemePalettes {
    val PremiumDark = WidgetThemePalette(
        id = "premium_dark",
        background = ColorProvider(Color(0xE6080814)),
        surface = ColorProvider(Color(0xFF171226)),
        surfaceAlt = ColorProvider(Color(0xCC211631)),
        border = ColorProvider(Color(0xFF382A63)),
        primary = ColorProvider(Color(0xFF7C94FF)),
        primarySoft = ColorProvider(Color(0x551F2C50)),
        accentPink = ColorProvider(Color(0xFFFF4FA3)),
        accentPinkSoft = ColorProvider(Color(0x55271428)),
        accentGreen = ColorProvider(Color(0xFF45E07A)),
        accentGreenSoft = ColorProvider(Color(0x55113525)),
        accentBlue = ColorProvider(Color(0xFF3F8CFF)),
        accentBlueSoft = ColorProvider(Color(0x55122645)),
        accentOrange = ColorProvider(Color(0xFFFF9F45)),
        textPrimary = ColorProvider(Color(0xFFFFFFFF)),
        textSecondary = ColorProvider(Color(0xFFB2A7D8)),
        tagBg = ColorProvider(Color(0x441F2C50)),
        textPrimaryArgb = 0xFFFFFFFF.toInt(),
        textSecondaryArgb = 0xFFB2A7D8.toInt(),
        accentPinkArgb = 0xFFFF4FA3.toInt()
    )

    val Light = WidgetThemePalette(
        id = "light",
        background = ColorProvider(Color(0xE6F3F0FF)),
        surface = ColorProvider(Color(0xFFFFFFFF)),
        surfaceAlt = ColorProvider(Color(0xCCEDE7FF)),
        border = ColorProvider(Color(0xFFD5C7FF)),
        primary = ColorProvider(Color(0xFF3059E3)),
        primarySoft = ColorProvider(Color(0x223059E3)),
        accentPink = ColorProvider(Color(0xFFD81B60)),
        accentPinkSoft = ColorProvider(Color(0x22D81B60)),
        accentGreen = ColorProvider(Color(0xFF1E9B55)),
        accentGreenSoft = ColorProvider(Color(0x221E9B55)),
        accentBlue = ColorProvider(Color(0xFF1565C0)),
        accentBlueSoft = ColorProvider(Color(0x221565C0)),
        accentOrange = ColorProvider(Color(0xFFE8710A)),
        textPrimary = ColorProvider(Color(0xFF151223)),
        textSecondary = ColorProvider(Color(0xFF655D7C)),
        tagBg = ColorProvider(Color(0x223059E3)),
        textPrimaryArgb = 0xFF151223.toInt(),
        textSecondaryArgb = 0xFF655D7C.toInt(),
        accentPinkArgb = 0xFFD81B60.toInt()
    )

    val Amoled = WidgetThemePalette(
        id = "amoled",
        background = ColorProvider(Color(0xE6000000)),
        surface = ColorProvider(Color(0xFF111111)),
        surfaceAlt = ColorProvider(Color(0xCC181818)),
        border = ColorProvider(Color(0xFF2C2C2C)),
        primary = ColorProvider(Color(0xFF7C94FF)),
        primarySoft = ColorProvider(Color(0x331F2C50)),
        accentPink = ColorProvider(Color(0xFFFF4FA3)),
        accentPinkSoft = ColorProvider(Color(0x332A1020)),
        accentGreen = ColorProvider(Color(0xFF45E07A)),
        accentGreenSoft = ColorProvider(Color(0x33103018)),
        accentBlue = ColorProvider(Color(0xFF3F8CFF)),
        accentBlueSoft = ColorProvider(Color(0x33102035)),
        accentOrange = ColorProvider(Color(0xFFFF9F45)),
        textPrimary = ColorProvider(Color(0xFFFFFFFF)),
        textSecondary = ColorProvider(Color(0xFFA8A8A8)),
        tagBg = ColorProvider(Color(0x337C94FF)),
        textPrimaryArgb = 0xFFFFFFFF.toInt(),
        textSecondaryArgb = 0xFFA8A8A8.toInt(),
        accentPinkArgb = 0xFFFF4FA3.toInt()
    )

    fun from(id: String?): WidgetThemePalette {
        return when (id?.lowercase()) {
            "light", "claro", "light_premium" -> Light
            "amoled", "amoled_dark", "black", "preto" -> Amoled
            "dark", "dark_premium", "darkula", "system", "sistema", null -> PremiumDark
            else -> PremiumDark
        }
    }
}

private val COLOR_TRANSPARENTE = ColorProvider(Color(0x00000000))

/**
 * Fundo do widget conforme a configuração por instância (tela de
 * configurações, acionada ao adicionar/reconfigurar o widget, igual ao
 * widget de Clima): "Fundo ativado" desligado deixa o widget transparente
 * sobre o papel de parede; ligado, pinta cor sólida ou gradiente (gerado como
 * bitmap, já que o Glance não tem brush/gradiente nativo — só ColorProvider).
 * Sem customização (`corInicio == null`), cai no fundo padrão do tema do app.
 */
@Composable
private fun WidgetBackgroundLayer(
    ativado: Boolean,
    modo: String?,
    corInicio: Int?,
    corFim: Int?,
    palette: WidgetThemePalette
) {
    when {
        !ativado -> {}

        corInicio == null -> Box(
            modifier = GlanceModifier.fillMaxSize().background(palette.background)
        ) {}

        modo == "gradiente" && corFim != null -> {
            val size = LocalSize.current
            val bitmap = remember(size.width, size.height, corInicio, corFim) {
                gerarBitmapGradiente(size.width, size.height, corInicio, corFim)
            }
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        else -> Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(corInicio)))
        ) {}
    }
}


/**
 * Se essa instância nunca passou pela tela de configuração (widget recém
 * colado após restaurar um backup, cujo `appWidget-<id>.preferences_pb`
 * original ficou órfão porque o Android não garante o mesmo `appWidgetId`
 * entre instalações), reaplica a última personalização salva para esse tipo
 * de widget em `WidgetConfigDefaults`, em vez de renderizar com o padrão
 * "de fábrica". Não faz nada se a instância já foi configurada, ou se nunca
 * houve nenhuma personalização salva para esse tipo ainda.
 */
private suspend fun aplicarPadraoSeNuncaConfigurado(context: Context, id: GlanceId, tipo: String) {
    val prefsAtuais = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
    if (prefsAtuais[MeuPontoWidget.Keys.KEY_CONFIGURADO_UMA_VEZ] == true) return

    val padrao = WidgetConfigDefaults.carregarPorTipo(context, tipo) ?: return
    updateAppWidgetState(context, id) { estado ->
        estado[MeuPontoWidget.Keys.KEY_FUNDO_ATIVADO] = padrao.fundoAtivado
        estado[MeuPontoWidget.Keys.KEY_FUNDO_MODO] = padrao.modo
        val ci = padrao.corInicio
        val cf = padrao.corFim
        if (ci != null) {
            estado[MeuPontoWidget.Keys.KEY_FUNDO_COR_INICIO] = ci
        } else {
            estado.remove(MeuPontoWidget.Keys.KEY_FUNDO_COR_INICIO)
        }
        if (cf != null) {
            estado[MeuPontoWidget.Keys.KEY_FUNDO_COR_FIM] = cf
        } else {
            estado.remove(MeuPontoWidget.Keys.KEY_FUNDO_COR_FIM)
        }
        estado[MeuPontoWidget.Keys.KEY_FONTE_AJUSTE] = padrao.ajusteFonte
        estado[MeuPontoWidget.Keys.KEY_CONFIGURADO_UMA_VEZ] = true
    }
}

// =============================================================================
// WIDGET: Geral (4x1) — três colunas
// =============================================================================

class MeuPontoWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        aplicarPadraoSeNuncaConfigurado(context, id, "MeuPontoWidget")
        provideContent {
            val prefs = currentState<Preferences>()
            CompositionLocalProvider(
                LocalWidgetFontAjuste provides (prefs[Keys.KEY_FONTE_AJUSTE] ?: 0)
            ) {
                GlanceTheme {
                    GeralContent(prefs = prefs, context = context)
                }
            }
        }
    }

    object Keys {
        val KEY_APELIDO = stringPreferencesKey("apelido_emprego")
        val KEY_LOGO_PATH = stringPreferencesKey("emprego_logo_path")
        val KEY_DIA_ESPECIAL = stringPreferencesKey("dia_especial_label")
        val KEY_FUNDO_ATIVADO = booleanPreferencesKey("fundo_ativado")
        val KEY_FUNDO_MODO = stringPreferencesKey("fundo_modo")
        val KEY_FUNDO_COR_INICIO = intPreferencesKey("fundo_cor_inicio")
        val KEY_FUNDO_COR_FIM = intPreferencesKey("fundo_cor_fim")
        val KEY_FONTE_AJUSTE = intPreferencesKey("fonte_ajuste")
        val KEY_CONFIGURADO_UMA_VEZ = booleanPreferencesKey("configurado_uma_vez")

        // CHM-20260822-D8EEE0D0: ausente = nunca perguntado, true = ativado,
        // false = recusado (não perguntar de novo para este widget).
        val KEY_REGISTRO_RAPIDO_HABILITADO = booleanPreferencesKey("registro_rapido_habilitado")
        val KEY_HORAS_HOJE = stringPreferencesKey("horas_hoje")
        val KEY_SALDO_DIA = stringPreferencesKey("saldo_dia")
        val KEY_SALDO_DIA_NEG = stringPreferencesKey("saldo_dia_negativo")
        val KEY_SALDO_TOTAL = stringPreferencesKey("saldo_total")
        val KEY_SALDO_TOTAL_NEG = stringPreferencesKey("saldo_total_negativo")
        val KEY_SALDO_SEMANA = stringPreferencesKey("saldo_semana")
        val KEY_SALDO_SEMANA_NEG = stringPreferencesKey("saldo_semana_negativo")
        val KEY_SALDO_MES = stringPreferencesKey("saldo_mes")
        val KEY_SALDO_MES_NEG = stringPreferencesKey("saldo_mes_negativo")
        val KEY_REG1 = stringPreferencesKey("registro_1")
        val KEY_REG2 = stringPreferencesKey("registro_2")
        val KEY_REG3 = stringPreferencesKey("registro_3")
        val KEY_REG4 = stringPreferencesKey("registro_4")
        val KEY_PREVISAO = stringPreferencesKey("previsao_saida")
        val KEY_META_DIA = stringPreferencesKey("meta_dia")
        val KEY_PROGRESSO_DIA = stringPreferencesKey("progresso_dia")
        val KEY_TRABALHADO_MINUTOS = intPreferencesKey("trabalhado_minutos")
        val KEY_JORNADA_MINUTOS = intPreferencesKey("jornada_minutos")
        val KEY_ATUALIZACAO = stringPreferencesKey("ultima_atualizacao")
        val KEY_WIDGET_THEME = stringPreferencesKey("widget_theme")
        val KEY_FERIAS_TITULO = stringPreferencesKey("ferias_countdown_titulo")
        val KEY_FERIAS_DIAS = stringPreferencesKey("ferias_countdown_dias")
        val KEY_FERIAS_PERIODO = stringPreferencesKey("ferias_countdown_periodo")
        val KEY_FERIAS_DETALHE = stringPreferencesKey("ferias_countdown_detalhe")
        val KEY_FERIAS_AUSENCIA_ID = stringPreferencesKey("ferias_countdown_ausencia_id")
        val KEY_FERIAS_CONTAGEM_DIAS = longPreferencesKey("ferias_contagem_dias")
        val KEY_FERIAS_CONTAGEM_SEGUNDOS = longPreferencesKey("ferias_contagem_segundos")
    }
}


private fun tempoWidgetValorResumoDia(
    valor: String,
    exibirSinalPositivo: Boolean = true
): TempoWidgetVisualV2 {
    return tempoWidgetVisualV2(valor, exibirSinalPositivo = exibirSinalPositivo)
}

private fun textoHorarioResumoDia(previsao: String): String =
    previsao.takeIf { it.isNotBlank() && !it.startsWith("--") } ?: "--:--"

/**
 * Texto da porcentagem exibida ao lado do tempo trabalhado na barra do
 * widget. Abaixo de 10% o valor arredondado para inteiro (ex. "0%"/"3%")
 * praticamente não distingue frações de jornada (18min de 8h12 = 3,66%),
 * então usa 2 casas decimais nessa faixa; a partir de 10% volta a inteiro,
 * como já era, para não ocupar espaço extra na barra.
 *
 * CHM-20260817-3676A812: entre 10% e 100% usa floor (truncamento) em vez de
 * arredondamento — Math.round(99.59) = 100 exibia "100%" mesmo com a
 * jornada ainda não cumprida (ex. 490min de 492min). A partir de 100%
 * (hora extra) mantém Math.round normalmente, sem cap.
 */
private fun formatarProgressoBarraWidget(progressoPreciso: Double): String {
    val texto = if (progressoPreciso < 10.0) {
        String.format(Locale("pt", "BR"), "%.2f", progressoPreciso)
    } else if (progressoPreciso < 100.0) {
        kotlin.math.floor(progressoPreciso).toInt().toString()
    } else {
        Math.round(progressoPreciso).toString()
    }
    return "$texto%"
}

/**
 * Rótulo de um marcador da barra de progresso (jornada do dia ou tempo
 * atual). Usado tanto no posicionamento proporcional quanto no fallback em
 * Row quando os dois marcadores estão perto demais um do outro.
 */
@Composable
private fun RotuloBarra(
    texto: String,
    ehAtual: Boolean,
    corAtual: ColorProvider,
    palette: WidgetThemePalette
) {
    Text(
        text = texto,
        style = TextStyle(
            fontSize = if (ehAtual) widgetSp(11) else widgetSp(10),
            fontWeight = if (ehAtual) FontWeight.Bold else FontWeight.Normal,
            color = if (ehAtual) corAtual else palette.textPrimary
        ),
        maxLines = 1
    )
}

@Composable
private fun GeralContent(prefs: Preferences, context: Context) {
    val keys = MeuPontoWidget.Keys
    val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
    val fundoAtivado = prefs[keys.KEY_FUNDO_ATIVADO] != false
    val fundoModo = prefs[keys.KEY_FUNDO_MODO]
    val fundoCorInicio = prefs[keys.KEY_FUNDO_COR_INICIO]
    val fundoCorFim = prefs[keys.KEY_FUNDO_COR_FIM]

    /*
     * CHM-20260720-A2B39B56:
     * Layout conservador para garantir que o launcher consiga adicionar o widget.
     * Mantém os dados vindos do WidgetUpdateWorker, sem cálculo paralelo ao app.
     */
    val emprego = prefs[keys.KEY_APELIDO] ?: "Meu Ponto"
    val logoPath = prefs[keys.KEY_LOGO_PATH]?.takeIf { it.isNotBlank() }
    val logoBitmap = remember(logoPath) {
        logoPath?.let { path ->
            try {
                android.graphics.BitmapFactory.decodeFile(path)
            } catch (e: Exception) {
                null
            }
        }
    }
    val horasHojeRaw = prefs[keys.KEY_HORAS_HOJE] ?: "00h 00min"
    val saldoDiaRaw = prefs[keys.KEY_SALDO_DIA] ?: "00h 00min"
    val saldoTotalRaw = prefs[keys.KEY_SALDO_TOTAL] ?: "00h 00min"
    val metaDiaRaw = prefs[keys.KEY_META_DIA] ?: "08h 00min"
    val diaEspecial = prefs[keys.KEY_DIA_ESPECIAL]?.takeIf { it.isNotBlank() }
    val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
    val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
    val feriasContagemDias = prefs[keys.KEY_FERIAS_CONTAGEM_DIAS]
    val feriasContagemSegundos = prefs[keys.KEY_FERIAS_CONTAGEM_SEGUNDOS]

    val trabalhadoVisual = tempoWidgetValorResumoDia(
        valor = horasHojeRaw,
        exibirSinalPositivo = false
    )
    val saldoDiaVisual = tempoWidgetValorResumoDia(
        valor = saldoDiaRaw,
        exibirSinalPositivo = true
    )
    val bancoVisual = tempoWidgetValorResumoDia(
        valor = saldoTotalRaw,
        exibirSinalPositivo = true
    )
    val metaDiaVisual = tempoWidgetValorResumoDia(
        valor = metaDiaRaw,
        exibirSinalPositivo = false
    )

    /*
     * CHM-20260728-67A880BB / barra com legenda proporcional:
     * minutos brutos gravados pelo WidgetUpdateWorker (KEY_TRABALHADO_MINUTOS/
     * KEY_JORNADA_MINUTOS), não texto reparseado — permite desenhar a barra
     * de 3 segmentos (verde/azul/laranja) e as legendas posicionadas por
     * fração sem repetir cálculo de negócio aqui (só aritmética de exibição).
     *
     * totalBarraMinutos = max(trabalhado, jornada): a barra nunca cresce além
     * da largura do widget — quando trabalhado ultrapassa a jornada, o "0 até
     * jornada" vira proporcionalmente menor dentro do mesmo espaço. minutosAzul
     * (falta p/ completar a jornada) e minutosLaranja (hora extra) nunca são
     * positivos ao mesmo tempo.
     */
    val minutosTrabalhados = kotlin.math.max(0, prefs[keys.KEY_TRABALHADO_MINUTOS] ?: 0)
    val minutosJornada = kotlin.math.max(0, prefs[keys.KEY_JORNADA_MINUTOS] ?: 0)
    val totalBarraMinutos = kotlin.math.max(minutosTrabalhados, minutosJornada)
    val minutosVerde = kotlin.math.min(minutosTrabalhados, minutosJornada)
    val minutosAzul = kotlin.math.max(0, minutosJornada - minutosTrabalhados)
    val minutosLaranja = kotlin.math.max(0, minutosTrabalhados - minutosJornada)
    // Sem coerceIn: espelha porcentagemJornada de ResumoCard.kt, que passa de 100%
    // quando há hora extra.
    val progressoPreciso: Double =
        if (diaEspecial != null || minutosJornada <= 0) 0.0
        else (minutosTrabalhados.toDouble() * 100.0) / minutosJornada.toDouble()
    // CHM-20260817-3676A812: mesma regra de formatarProgressoBarraWidget (floor
    // abaixo de 100%, round a partir de 100%) para não divergir do texto exibido.
    val progresso = if (progressoPreciso < 100.0) {
        kotlin.math.floor(progressoPreciso).toInt()
    } else {
        Math.round(progressoPreciso).toInt()
    }
    // CHM-20260808-71AA83F9: abaixo de 10% o arredondamento pra inteiro escondia
    // a evolução real (ex. 18min de 8h12 virava só "4%"); ver formatarProgressoBarraWidget.
    val progressoTexto = formatarProgressoBarraWidget(progressoPreciso)
    val alturaWidget = LocalSize.current.height
    val compacto = alturaWidget < 150.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .clickable(actionStartActivityClass<MainActivity>())
    ) {
        WidgetBackgroundLayer(fundoAtivado, fundoModo, fundoCorInicio, fundoCorFim, palette)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = widgetDp(12), vertical = widgetDp(6))
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(widgetDp(34))
                        .background(if (logoBitmap != null) palette.surface else palette.primarySoft)
                        .cornerRadius(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoBitmap != null) {
                        Image(
                            provider = ImageProvider(logoBitmap),
                            contentDescription = "Logo do emprego",
                            modifier = GlanceModifier.fillMaxSize().cornerRadius(14.dp),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = "◔",
                            style = TextStyle(
                                fontSize = widgetSp(15),
                                fontWeight = FontWeight.Bold,
                                color = palette.primary
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(widgetDp(9)))

                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = emprego.uppercase(),
                        style = TextStyle(
                            fontSize = widgetSp(20),
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Resumo do dia",
                        style = TextStyle(
                            fontSize = widgetSp(12),
                            color = palette.textSecondary
                        ),
                        maxLines = 1
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    RefreshButton(context, palette = palette)
                    Text(
                        text = "Atualizado agora",
                        style = TextStyle(
                            fontSize = widgetSp(10),
                            color = palette.textSecondary
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(widgetDp(4)))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResumoDiaSafeCard(
                    context = context,
                    titulo = "Trab hoje",
                    valor = trabalhadoVisual.texto,
                    icon = "◴",
                    valorColor = palette.textPrimary,
                    valorColorArgb = palette.textPrimaryArgb,
                    fundo = palette.accentBlueSoft,
                    fundoAtivado = fundoAtivado,
                    palette = palette,
                    modifier = GlanceModifier.defaultWeight()
                )

                Spacer(modifier = GlanceModifier.width(7.dp))

                ResumoDiaSafeCard(
                    context = context,
                    titulo = "Saldo dia",
                    valor = saldoDiaVisual.texto,
                    icon = when {
                        saldoDiaVisual.isNegativo -> "↘"
                        saldoDiaVisual.isPositivo -> "↗"
                        else -> "•"
                    },
                    valorColor = corTempoWidgetV2(saldoDiaVisual, palette),
                    valorColorArgb = corTempoWidgetV2Argb(saldoDiaVisual, palette),
                    // Mesmo fundo dos outros dois cards (base: card "Banco"), em vez de
                    // variar por estado (positivo/negativo/neutro).
                    fundo = palette.accentBlueSoft,
                    fundoAtivado = fundoAtivado,
                    palette = palette,
                    modifier = GlanceModifier.defaultWeight()
                )

                Spacer(modifier = GlanceModifier.width(7.dp))

                ResumoDiaSafeCard(
                    context = context,
                    titulo = "Banco",
                    valor = bancoVisual.texto,
                    icon = "◷",
                    valorColor = corTempoWidgetV2(bancoVisual, palette),
                    valorColorArgb = corTempoWidgetV2Argb(bancoVisual, palette),
                    fundo = palette.accentBlueSoft,
                    fundoAtivado = fundoAtivado,
                    palette = palette,
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            if (!compacto) {
                Column(modifier = GlanceModifier.fillMaxWidth()) {
                    Spacer(modifier = GlanceModifier.height(widgetDp(3)))

                    /*
                     * LocalSize.current.width é a largura TOTAL do widget, sem
                     * descontar o padding horizontal da Column raiz (widgetDp(12) de
                     * cada lado, linha ~438). Usar o valor bruto aqui fazia a barra e
                     * as legendas calcularem posições além da área realmente visível,
                     * cortando texto na borda direita do widget.
                     */
                    val totalWidth =
                        (LocalSize.current.width - widgetDp(12) * 2).coerceAtLeast(0.dp)
                    // Frações de posição dentro da barra (0 a 1). Quando trabalhado
                    // ultrapassa a jornada, fracaoAtual vira 1 (ponta direita) e
                    // fracaoJornada passa a ser < 1 (marcador interno) — mesma
                    // fórmula nos dois casos, sem ramificação de layout.
                    val fracaoJornada = if (totalBarraMinutos > 0)
                        minutosJornada.toFloat() / totalBarraMinutos.toFloat() else 0f
                    val fracaoAtual = if (totalBarraMinutos > 0)
                        minutosTrabalhados.toFloat() / totalBarraMinutos.toFloat() else 0f
                    val corAtual =
                        if (progresso > 100) palette.accentOrange else palette.accentGreen
                    val textoJornada = metaDiaVisual.texto
                    val textoAtual = "${trabalhadoVisual.texto} - $progressoTexto"

                    /*
                     * Anti-colisão dos marcadores da barra:
                     * por construção (totalBarraMinutos = max(trabalhado, jornada)),
                     * sempre exatamente um dos dois marcadores está na ponta direita
                     * (fração 1) — o "outer" — e o outro é o "inner" (fração <= 1),
                     * que é quem pode colidir com o outer quando os valores estão
                     * próximos.
                     *
                     * Glance/RemoteViews não mede texto em tempo de composição, então
                     * não dá pra confiar 100% numa estimativa de largura por caractere
                     * para "encaixar" os dois com posições absolutas sem sobrepor. Em
                     * vez disso: usa a estimativa só para DETECTAR se colidiriam: se
                     * sim, abandona o posicionamento proporcional para os dois e cai
                     * num Row sequencial (inner à esquerda, outer à direita, ambos
                     * ancorados na ponta direita da barra) — um Row nunca sobrepõe
                     * filhos e nunca ultrapassa a largura disponível, então a garantia
                     * de "não sobrepor / não ultrapassar" não depende da precisão da
                     * estimativa, só a decisão de QUANDO usar o fallback depende.
                     */
                    /*
                     * CHM-20260819-F867170C: a estimativa antiga usava um único
                     * larguraCharDp (7f) para qualquer rótulo, mas o rótulo com
                     * ehAtual=true é sempre Bold e 11sp (RotuloBarra) contra Normal
                     * e 10sp do outro — negrito em fonte maior renderiza visivelmente
                     * mais largo por caractere. Estimativa única subestimava a
                     * largura do rótulo "atual" (que também é o mais comprido, por
                     * concatenar hora + " - " + porcentagem), fazendo
                     * innerSemEspacoProprio/colisaoComOuter não disparar no caso mais
                     * comum (início do dia, progresso baixo) e deixando o rótulo cair
                     * no caminho proporcional sem espaço — sobrepondo o "0h" e sendo
                     * cortado pela restrição de largura da Box. Diferenciar por
                     * negrito/tamanho e somar uma margem de segurança fixa (variação
                     * de densidade/fonte do launcher) enviesa a decisão para o
                     * fallback seguro (Row ancorado) sempre que houver dúvida.
                     */
                    val larguraCharDpNormal = 7f
                    val larguraCharDpAtual = 8.5f
                    val margemSegurancaTexto = 4.dp
                    fun larguraEstimadaTexto(texto: String, ehAtual: Boolean): Dp {
                        val charDp = if (ehAtual) larguraCharDpAtual else larguraCharDpNormal
                        return (texto.length * charDp).dp + margemSegurancaTexto
                    }
                    val gapEntreMarcadores = 6.dp

                    val atualEhOuter = minutosTrabalhados >= minutosJornada
                    val textoOuter = if (atualEhOuter) textoAtual else textoJornada
                    val textoInner = if (atualEhOuter) textoJornada else textoAtual
                    val fracaoInner = if (atualEhOuter) fracaoJornada else fracaoAtual
                    val trabalhadoEhInner = !atualEhOuter
                    val larguraOuter = larguraEstimadaTexto(textoOuter, atualEhOuter)
                    val larguraInner = larguraEstimadaTexto(textoInner, trabalhadoEhInner)
                    val posMaximaInner = (totalWidth - larguraOuter - gapEntreMarcadores)
                        .coerceAtLeast(0.dp)
                    val posNaturalInner = totalWidth * fracaoInner
                    // CHM-20260808-71AA83F9: "colisao" cobre o caso raro de fim de
                    // jornada (os dois marcadores próximos, quase colidindo) — nesse
                    // caso os dois vão juntos pro canto direito (fallback histórico).
                    // "innerSemEspacoProprio" cobre o caso comum de início do dia: o
                    // marcador interno (normalmente o trabalhado) não colide com o
                    // outro, só não cabe na SUA PRÓPRIA caixa proporcional (que é
                    // minúscula quando o progresso é baixo). Esse segundo caso não usa
                    // o fallback no canto direito — ele ancora o marcador interno à
                    // esquerda, junto do "0h", e volta ao posicionamento proporcional
                    // (acompanhando a barra) assim que a caixa crescer o suficiente.
                    val colisaoComOuter = minutosJornada > 0 && minutosTrabalhados > 0 &&
                            posNaturalInner > posMaximaInner
                    val innerSemEspacoProprio = minutosJornada > 0 && minutosTrabalhados > 0 &&
                            larguraInner > posNaturalInner
                    val innerAncoradoEsquerda = !colisaoComOuter && innerSemEspacoProprio

                    if (diaEspecial != null) {
                        Text(
                            text = diaEspecial,
                            style = TextStyle(
                                fontSize = widgetSp(11),
                                fontWeight = FontWeight.Bold,
                                color = palette.accentPink
                            ),
                            maxLines = 1
                        )
                    } else {
                        Box(modifier = GlanceModifier.fillMaxWidth()) {
                            if (innerAncoradoEsquerda) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "0h",
                                        style = TextStyle(
                                            fontSize = widgetSp(10),
                                            color = palette.textSecondary
                                        ),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = GlanceModifier.width(gapEntreMarcadores))
                                    RotuloBarra(
                                        textoInner,
                                        ehAtual = trabalhadoEhInner,
                                        corAtual = corAtual,
                                        palette = palette
                                    )
                                }
                            } else {
                                Text(
                                    text = "0h",
                                    style = TextStyle(
                                        fontSize = widgetSp(10),
                                        color = palette.textSecondary
                                    ),
                                    maxLines = 1
                                )
                            }

                            if (colisaoComOuter) {
                                /*
                                 * A Box que envolve o Row precisa ter a largura TOTAL da
                                 * barra (não a largura estimada do conteúdo) — Box em
                                 * Glance posiciona seus filhos usando o alinhamento do
                                 * PAI, não um alinhamento próprio; se a largura for menor
                                 * que a da barra, essa Box acaba ficando plantada no
                                 * início (TopStart padrão da Box externa), colada em cima
                                 * do "0h" em vez de ir para a direita, e ainda corta o
                                 * texto do Row por dentro. Com width = totalWidth, o
                                 * TopEnd desta Box já é a borda direita real da barra.
                                 */
                                Box(
                                    modifier = GlanceModifier.width(totalWidth),
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RotuloBarra(
                                            textoInner,
                                            ehAtual = trabalhadoEhInner,
                                            corAtual = corAtual,
                                            palette = palette
                                        )
                                        Spacer(modifier = GlanceModifier.width(gapEntreMarcadores))
                                        RotuloBarra(
                                            textoOuter,
                                            ehAtual = atualEhOuter,
                                            corAtual = corAtual,
                                            palette = palette
                                        )
                                    }
                                }
                            } else {
                                if (minutosJornada > 0 && !(!trabalhadoEhInner && innerAncoradoEsquerda)) {
                                    Box(
                                        modifier = GlanceModifier.width(totalWidth * fracaoJornada),
                                        contentAlignment = Alignment.TopEnd
                                    ) {
                                        RotuloBarra(
                                            textoJornada,
                                            ehAtual = false,
                                            corAtual = corAtual,
                                            palette = palette
                                        )
                                    }
                                }

                                if (minutosTrabalhados > 0 && !(trabalhadoEhInner && innerAncoradoEsquerda)) {
                                    Box(
                                        modifier = GlanceModifier.width(totalWidth * fracaoAtual),
                                        contentAlignment = Alignment.TopEnd
                                    ) {
                                        RotuloBarra(
                                            textoAtual,
                                            ehAtual = true,
                                            corAtual = corAtual,
                                            palette = palette
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(widgetDp(3)))

                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(widgetDp(6))
                            .background(if (fundoAtivado) palette.primarySoft else COLOR_TRANSPARENTE)
                            .cornerRadius(8.dp)
                    ) {
                        // Barra de 3 segmentos: verde (trabalhado até a jornada) +
                        // azul (falta p/ completar a jornada) OU laranja (hora extra
                        // além da jornada) — azul e laranja nunca coexistem. A barra
                        // representa sempre 0..max(trabalhado, jornada), nunca cresce
                        // além da largura do widget.
                        if (totalBarraMinutos > 0) {
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxHeight()
                                    .cornerRadius(8.dp)
                            ) {
                                if (minutosVerde > 0) {
                                    Box(
                                        modifier = GlanceModifier
                                            .width(totalWidth * (minutosVerde.toFloat() / totalBarraMinutos.toFloat()))
                                            .fillMaxHeight()
                                            .background(palette.accentGreen)
                                    ) {}
                                }
                                if (minutosAzul > 0) {
                                    Box(
                                        modifier = GlanceModifier
                                            .width(totalWidth * (minutosAzul.toFloat() / totalBarraMinutos.toFloat()))
                                            .fillMaxHeight()
                                            .background(palette.accentBlue)
                                    ) {}
                                }
                                if (minutosLaranja > 0) {
                                    Box(
                                        modifier = GlanceModifier
                                            .width(totalWidth * (minutosLaranja.toFloat() / totalBarraMinutos.toFloat()))
                                            .fillMaxHeight()
                                            .background(palette.accentOrange)
                                    ) {}
                                }
                            }
                        }

                        // Linha divisória fina marcando onde a jornada termina dentro
                        // da barra estendida (só existe quando há hora extra).
                        if (minutosLaranja > 0) {
                            Box(
                                modifier = GlanceModifier.width(totalWidth * fracaoJornada),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(ColorProvider(Color(0x99FFFFFF)))
                                ) {}
                            }
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(widgetDp(4)))

                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(if (fundoAtivado) palette.primarySoft else COLOR_TRANSPARENTE)
                            .cornerRadius(16.dp)
                            .padding(horizontal = widgetDp(10), vertical = widgetDp(5))
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Previsão de saída: ${textoHorarioResumoDia(previsao)}",
                                style = TextStyle(
                                    fontSize = widgetSp(12),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textSecondary
                                ),
                                modifier = GlanceModifier.defaultWeight(),
                                maxLines = 1
                            )

                            Text(
                                text = compactarAtualizacaoWidget(atualizacao),
                                style = TextStyle(
                                    fontSize = widgetSp(10),
                                    color = palette.textPrimary
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    if (feriasContagemDias != null && feriasContagemSegundos != null) {
                        Spacer(modifier = GlanceModifier.height(widgetDp(4)))

                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(if (fundoAtivado) palette.primarySoft else COLOR_TRANSPARENTE)
                                .cornerRadius(16.dp)
                                .padding(horizontal = widgetDp(10), vertical = widgetDp(5))
                        ) {
                            val feriasFontSp = widgetSpValue(12)
                            val feriasRemoteViews = remember(
                                feriasContagemDias,
                                feriasContagemSegundos,
                                palette.textSecondaryArgb,
                                feriasFontSp
                            ) {
                                RemoteViews(
                                    context.packageName,
                                    R.layout.widget_ferias_chronometer
                                ).apply {
                                    setTextViewText(R.id.feriasPrefixo, "faltam ")
                                    setTextColor(R.id.feriasPrefixo, palette.textSecondaryArgb)
                                    setTextViewTextSize(
                                        R.id.feriasPrefixo,
                                        TypedValue.COMPLEX_UNIT_SP,
                                        feriasFontSp
                                    )

                                    setTextViewText(R.id.feriasDias, "$feriasContagemDias dias ")
                                    setTextColor(R.id.feriasDias, palette.textSecondaryArgb)
                                    setTextViewTextSize(
                                        R.id.feriasDias,
                                        TypedValue.COMPLEX_UNIT_SP,
                                        feriasFontSp
                                    )

                                    setTextColor(R.id.feriasChronometer, palette.textSecondaryArgb)
                                    setTextViewTextSize(
                                        R.id.feriasChronometer,
                                        TypedValue.COMPLEX_UNIT_SP,
                                        feriasFontSp
                                    )
                                    setChronometerCountDown(R.id.feriasChronometer, true)
                                    setChronometer(
                                        R.id.feriasChronometer,
                                        SystemClock.elapsedRealtime() + feriasContagemSegundos * 1000,
                                        null,
                                        true
                                    )

                                    setTextViewText(R.id.feriasSufixo, " para suas férias")
                                    setTextColor(R.id.feriasSufixo, palette.textSecondaryArgb)
                                    setTextViewTextSize(
                                        R.id.feriasSufixo,
                                        TypedValue.COMPLEX_UNIT_SP,
                                        feriasFontSp
                                    )
                                }
                            }
                            AndroidRemoteViews(
                                remoteViews = feriasRemoteViews,
                                modifier = GlanceModifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}








// =============================================================================
// WIDGET: Registro de ponto (1x1) — ação rápida
// =============================================================================

class MeuPontoWidgetRegistroPonto : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        // CHM-20260822-D8EEE0D0: registra direto em segundo plano,
                        // sem abrir o app (ver WidgetRegistrarPontoActionCallback).
                        .clickable(actionRunCallback<WidgetRegistrarPontoActionCallback>()),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(R.mipmap.ic_launcher),
                            contentDescription = "Registro de ponto",
                            modifier = GlanceModifier.size(40.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = "+",
                            style = TextStyle(
                                fontSize = widgetSp(18),
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.primary
                            )
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// WIDGET: Banco de horas (2x1)
// =============================================================================

class MeuPontoWidgetSaldoTotal : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        aplicarPadraoSeNuncaConfigurado(context, id, "MeuPontoWidgetSaldoTotal")
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            CompositionLocalProvider(
                LocalWidgetFontAjuste provides (prefs[keys.KEY_FONTE_AJUSTE] ?: 0)
            ) {
                Widget2x1Content(
                    titulo = "Banco",
                    valor = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h 00min",
                    isNegativo = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true",
                    previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                    atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                    context = context,
                    palette = palette,
                    fundoAtivado = prefs[keys.KEY_FUNDO_ATIVADO] != false,
                    fundoModo = prefs[keys.KEY_FUNDO_MODO],
                    fundoCorInicio = prefs[keys.KEY_FUNDO_COR_INICIO],
                    fundoCorFim = prefs[keys.KEY_FUNDO_COR_FIM]
                )
            }
        }
    }
}


@Composable
private fun ResumoDiaSafeCard(
    context: Context,
    titulo: String,
    valor: String,
    icon: String,
    valorColor: ColorProvider,
    valorColorArgb: Int,
    fundo: ColorProvider,
    palette: WidgetThemePalette,
    fundoAtivado: Boolean = true,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(if (fundoAtivado) fundo else COLOR_TRANSPARENTE)
            .cornerRadius(20.dp)
            .padding(horizontal = widgetDp(8), vertical = widgetDp(7))
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = icon,
                    style = TextStyle(
                        fontSize = widgetSp(11),
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    ),
                    maxLines = 1
                )

                Spacer(modifier = GlanceModifier.width(widgetDp(4)))

                Text(
                    text = titulo,
                    style = TextStyle(
                        fontSize = widgetSp(11),
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    ),
                    maxLines = 2,
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            Spacer(modifier = GlanceModifier.height(widgetDp(6)))

            val ajusteFonte = LocalWidgetFontAjuste.current
            val faixaValor = faixaAutosizeValor(ajusteFonte)
            val layoutValor = when (faixaValor) {
                FaixaAutosizeValor.MINUSCULA -> R.layout.widget_valor_autosize_minuscula
                FaixaAutosizeValor.PEQUENA -> R.layout.widget_valor_autosize_pequena
                FaixaAutosizeValor.MEDIA -> R.layout.widget_valor_autosize
                FaixaAutosizeValor.GRANDE -> R.layout.widget_valor_autosize_grande
                FaixaAutosizeValor.EXTRA_GRANDE -> R.layout.widget_valor_autosize_extra_grande
            }
            val valorRemoteViews = remember(valor, valorColorArgb, layoutValor) {
                RemoteViews(context.packageName, layoutValor).apply {
                    setTextViewText(R.id.valorAutosize, valor)
                    setTextColor(R.id.valorAutosize, valorColorArgb)
                }
            }
            // Altura da caixa nativa acompanha o teto de fonte da faixa selecionada
            // (CHM-20260808-71AA83F9: altura fixa cortava o texto nas faixas GRANDE/EXTRA_GRANDE).
            AndroidRemoteViews(
                remoteViews = valorRemoteViews,
                modifier = GlanceModifier.fillMaxWidth().height(widgetDp(faixaValor.boxHeightDp))
            )
        }
    }
}

// =============================================================================
// WIDGET: Saldo do dia (2x1)
// =============================================================================


class MeuPontoWidgetSaldoDia : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        aplicarPadraoSeNuncaConfigurado(context, id, "MeuPontoWidgetSaldoDia")
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val valor = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min"
            val isNegativo = prefs[keys.KEY_SALDO_DIA_NEG] == "true"
            val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
            val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])

            val visual = saldoDiaVisualWidget(valor, isNegativo)

            CompositionLocalProvider(
                LocalWidgetFontAjuste provides (prefs[keys.KEY_FONTE_AJUSTE] ?: 0)
            ) {
                WidgetCompactMetricContent(
                    titulo = "Saldo do dia",
                    valor = valor,
                    legenda = "${visual.indicador} ${visual.legenda}",
                    isNegativo = visual.isNegativo,
                    isNeutral = visual.isNeutral,
                    previsao = previsao,
                    atualizacao = atualizacao,
                    context = context,
                    palette = palette,
                    fundoAtivado = prefs[keys.KEY_FUNDO_ATIVADO] != false,
                    fundoModo = prefs[keys.KEY_FUNDO_MODO],
                    fundoCorInicio = prefs[keys.KEY_FUNDO_COR_INICIO],
                    fundoCorFim = prefs[keys.KEY_FUNDO_COR_FIM]
                )
            }
        }
    }
}


// =============================================================================
// WIDGET: Trab. no dia (2x1)
// =============================================================================


class MeuPontoWidgetTrabDia : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        aplicarPadraoSeNuncaConfigurado(context, id, "MeuPontoWidgetTrabDia")
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val valor = prefs[keys.KEY_HORAS_HOJE] ?: "--h --min"
            val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
            val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])

            CompositionLocalProvider(
                LocalWidgetFontAjuste provides (prefs[keys.KEY_FONTE_AJUSTE] ?: 0)
            ) {
                WidgetCompactMetricContent(
                    titulo = "Trab. no dia",
                    valor = valor,
                    legenda = "Trabalhado",
                    isNegativo = false,
                    isNeutral = true,
                    previsao = previsao,
                    atualizacao = atualizacao,
                    context = context,
                    palette = palette,
                    fundoAtivado = prefs[keys.KEY_FUNDO_ATIVADO] != false,
                    fundoModo = prefs[keys.KEY_FUNDO_MODO],
                    fundoCorInicio = prefs[keys.KEY_FUNDO_COR_INICIO],
                    fundoCorFim = prefs[keys.KEY_FUNDO_COR_FIM]
                )
            }
        }
    }
}


// =============================================================================
// WIDGET: Contador de férias (2x1)
// =============================================================================

class MeuPontoWidgetFeriasCountdown : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        aplicarPadraoSeNuncaConfigurado(context, id, "MeuPontoWidgetFeriasCountdown")
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])

            CompositionLocalProvider(
                LocalWidgetFontAjuste provides (prefs[keys.KEY_FONTE_AJUSTE] ?: 0)
            ) {
                FeriasCountdownWidgetContent(
                    titulo = prefs[keys.KEY_FERIAS_TITULO] ?: "Sem férias no contador",
                    dias = prefs[keys.KEY_FERIAS_DIAS] ?: "",
                    periodo = prefs[keys.KEY_FERIAS_PERIODO]
                        ?: "Ative o contador em uma férias futura.",
                    detalhe = prefs[keys.KEY_FERIAS_DETALHE] ?: "",
                    ausenciaId = prefs[keys.KEY_FERIAS_AUSENCIA_ID]?.toLongOrNull(),
                    atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                    context = context,
                    palette = palette,
                    fundoAtivado = prefs[keys.KEY_FUNDO_ATIVADO] != false,
                    fundoModo = prefs[keys.KEY_FUNDO_MODO],
                    fundoCorInicio = prefs[keys.KEY_FUNDO_COR_INICIO],
                    fundoCorFim = prefs[keys.KEY_FUNDO_COR_FIM]
                )
            }
        }
    }
}


@Composable
private fun FeriasCountdownWidgetContent(
    titulo: String,
    dias: String,
    periodo: String,
    detalhe: String,
    ausenciaId: Long?,
    atualizacao: String,
    context: Context,
    palette: WidgetThemePalette,
    fundoAtivado: Boolean = true,
    fundoModo: String? = null,
    fundoCorInicio: Int? = null,
    fundoCorFim: Int? = null
) {
    val editarIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_EDITAR_AUSENCIA
        putExtra(MainActivity.EXTRA_AUSENCIA_ID, ausenciaId ?: -1L)
        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    val openAction = if (ausenciaId != null && ausenciaId > 0L) {
        actionStartActivity(editarIntent)
    } else {
        actionStartActivityClass<MainActivity>()
    }

    val temFeriasAtiva = dias.isNotBlank()
    val atualizadoCurto = compactarAtualizacaoWidget(atualizacao)

    /*
     * CHM-20260720-A2B39B56:
     * o widget de férias não pode depender de textos longos em 2x1.
     * Quando não há férias configurada, usa uma mensagem curta e centralizada.
     * Quando há contador ativo, reserva uma coluna fixa para os dias e mantém
     * título/período em uma linha cada.
     */
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(openAction)
    ) {
        WidgetBackgroundLayer(fundoAtivado, fundoModo, fundoCorInicio, fundoCorFim, palette)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Férias",
                    style = TextStyle(
                        fontSize = widgetSp(9),
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                RefreshButton(context, palette = palette)
            }

            if (!temFeriasAtiva) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = "Sem férias",
                            style = TextStyle(
                                fontSize = widgetSp(17),
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "Ative em uma férias futura",
                            style = TextStyle(
                                fontSize = widgetSp(9),
                                color = palette.textSecondary
                            ),
                            maxLines = 1
                        )
                    }
                }
            } else {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .width(46.dp)
                            .fillMaxHeight()
                            .background(palette.primarySoft)
                            .cornerRadius(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dias,
                                style = TextStyle(
                                    fontSize = if (dias.length <= 2) widgetSp(18) else widgetSp(15),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = if (dias == "1") "dia" else "dias",
                                style = TextStyle(
                                    fontSize = widgetSp(9),
                                    color = palette.textSecondary
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.width(8.dp))

                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = titulo.ifBlank { "Férias" },
                            style = TextStyle(
                                fontSize = widgetSp(13),
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = periodo.ifBlank { detalhe.ifBlank { "Período não informado" } },
                            style = TextStyle(
                                fontSize = widgetSp(9),
                                color = palette.textSecondary
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = atualizadoCurto,
                style = TextStyle(
                    fontSize = widgetSp(9),
                    color = palette.textSecondary
                ),
                maxLines = 1
            )
        }
    }
}

// =============================================================================
// WIDGET: Últimos registros (4x1)
// =============================================================================


class MeuPontoWidgetRegistros : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        aplicarPadraoSeNuncaConfigurado(context, id, "MeuPontoWidgetRegistros")
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            val fundoAtivado = prefs[keys.KEY_FUNDO_ATIVADO] != false
            val fundoModo = prefs[keys.KEY_FUNDO_MODO]
            val fundoCorInicio = prefs[keys.KEY_FUNDO_COR_INICIO]
            val fundoCorFim = prefs[keys.KEY_FUNDO_COR_FIM]
            val atualizadoCurto = compactarAtualizacaoWidget(
                prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            )
            val registros = listOf(
                prefs[keys.KEY_REG1] to "Ent.",
                prefs[keys.KEY_REG2] to "Saí.",
                prefs[keys.KEY_REG3] to "Ent.",
                prefs[keys.KEY_REG4] to "Saí."
            )

            CompositionLocalProvider(
                LocalWidgetFontAjuste provides (prefs[keys.KEY_FONTE_AJUSTE] ?: 0)
            ) {
                /*
                 * CHM-20260720-A2B39B56:
                 * Últimos registros precisa ser um cartão horizontal compacto.
                 * O layout anterior ficava alto demais em launchers Samsung, deixando
                 * muito espaço vazio ao redor dos horários.
                 */
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .clickable(actionStartActivityClass<MainActivity>())
                ) {
                    WidgetBackgroundLayer(
                        fundoAtivado,
                        fundoModo,
                        fundoCorInicio,
                        fundoCorFim,
                        palette
                    )

                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Últimos registros",
                                style = TextStyle(
                                    fontSize = widgetSp(12),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textSecondary
                                ),
                                modifier = GlanceModifier.defaultWeight(),
                                maxLines = 1
                            )
                            RefreshButton(context, palette = palette)
                        }

                        Spacer(modifier = GlanceModifier.height(5.dp))

                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            registros.forEach { (hora, rotulo) ->
                                Column(
                                    modifier = GlanceModifier.defaultWeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rotulo,
                                        style = TextStyle(
                                            fontSize = widgetSp(12),
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textSecondary
                                        ),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = GlanceModifier.height(2.dp))
                                    Text(
                                        text = hora ?: "--:--",
                                        style = TextStyle(
                                            fontSize = widgetSp(24),
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = GlanceModifier.height(3.dp))

                        Text(
                            text = "Prev. ${prefs[keys.KEY_PREVISAO] ?: "--:--"} · $atualizadoCurto",
                            style = TextStyle(
                                fontSize = widgetSp(12),
                                color = palette.textSecondary
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}


// =============================================================================
// WIDGET: Detalhado (4x2)
// =============================================================================


class MeuPontoWidgetDetalhado : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        aplicarPadraoSeNuncaConfigurado(context, id, "MeuPontoWidgetDetalhado")
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            val fundoAtivado = prefs[keys.KEY_FUNDO_ATIVADO] != false
            val fundoModo = prefs[keys.KEY_FUNDO_MODO]
            val fundoCorInicio = prefs[keys.KEY_FUNDO_COR_INICIO]
            val fundoCorFim = prefs[keys.KEY_FUNDO_COR_FIM]
            val atualizadoCurto = compactarAtualizacaoWidget(
                prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            )

            CompositionLocalProvider(
                LocalWidgetFontAjuste provides (prefs[keys.KEY_FONTE_AJUSTE] ?: 0)
            ) {
            /*
             * CHM-20260720-A2B39B56:
             * Resumo detalhado deve priorizar leitura rápida em 4x1. Mantém
             * os três números principais com fonte maior e desloca semana/mês
             * para uma linha curta, removendo o vazio vertical do 4x2.
             */
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivityClass<MainActivity>())
            ) {
                WidgetBackgroundLayer(fundoAtivado, fundoModo, fundoCorInicio, fundoCorFim, palette)

                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = (prefs[keys.KEY_APELIDO] ?: "Meu Ponto").uppercase(),
                                style = TextStyle(
                                    fontSize = widgetSp(13),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "Resumo detalhado",
                                style = TextStyle(
                                    fontSize = widgetSp(9),
                                    color = palette.textSecondary
                                ),
                                maxLines = 1
                            )
                        }
                        RefreshButton(context, palette = palette)
                    }

                    Spacer(modifier = GlanceModifier.height(6.dp))

                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoColunaDetalhadaCompacta(
                            titulo = "Trabalhado",
                            valor = prefs[keys.KEY_HORAS_HOJE] ?: "--h--min",
                            isNegativo = false,
                            isNeutral = true,
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )

                        val saldoDiaValor = prefs[keys.KEY_SALDO_DIA] ?: "+00h00min"
                        val saldoDiaVisual = saldoDiaVisualWidget(
                            valor = saldoDiaValor,
                            isNegativoPersistido = prefs[keys.KEY_SALDO_DIA_NEG] == "true"
                        )

                        InfoColunaDetalhadaCompacta(
                            titulo = "Saldo",
                            valor = saldoDiaValor,
                            isNegativo = saldoDiaVisual.isNegativo,
                            isNeutral = saldoDiaVisual.isNeutral,
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )

                        InfoColunaDetalhadaCompacta(
                            titulo = "Banco",
                            valor = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h00min",
                            isNegativo = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true",
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sem. ${tempoWidgetVisualV2(prefs[keys.KEY_SALDO_SEMANA] ?: "+00h 00min").texto}",
                            style = TextStyle(
                                fontSize = widgetSp(9),
                                color = palette.textSecondary
                            ),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1
                        )

                        Text(
                            text = "Mês ${tempoWidgetVisualV2(prefs[keys.KEY_SALDO_MES] ?: "+00h 00min").texto}",
                            style = TextStyle(
                                fontSize = widgetSp(9),
                                color = palette.textSecondary
                            ),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1
                        )

                        Text(
                            text = "Prev. ${prefs[keys.KEY_PREVISAO] ?: "--:--"} · $atualizadoCurto",
                            style = TextStyle(
                                fontSize = widgetSp(9),
                                color = palette.textSecondary
                            ),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1
                        )
                    }
                }
            }
            }
        }
    }
}


// =============================================================================
// LAYOUTS REUTILIZÁVEIS
// =============================================================================


private data class SaldoDiaVisualWidget(
    val legenda: String,
    val indicador: String,
    val isNegativo: Boolean,
    val isNeutral: Boolean
)

private fun saldoDiaVisualWidget(
    valor: String,
    isNegativoPersistido: Boolean
): SaldoDiaVisualWidget {
    /*
     * CHM-20260720-A2B39B56:
     * o saldo do dia precisa diferenciar claramente zero, positivo e negativo.
     * Zero não é positivo nem negativo, então deve usar visual neutro.
     */
    val minutos = extrairMinutosSaldoWidget(valor)
    return when {
        minutos == 0 -> SaldoDiaVisualWidget(
            legenda = "Neutro",
            indicador = "•",
            isNegativo = false,
            isNeutral = true
        )

        minutos > 0 -> SaldoDiaVisualWidget(
            legenda = "Positivo",
            indicador = "↗",
            isNegativo = false,
            isNeutral = false
        )

        minutos < 0 -> SaldoDiaVisualWidget(
            legenda = "Negativo",
            indicador = "↘",
            isNegativo = true,
            isNeutral = false
        )

        isNegativoPersistido -> SaldoDiaVisualWidget(
            legenda = "Negativo",
            indicador = "↘",
            isNegativo = true,
            isNeutral = false
        )

        else -> SaldoDiaVisualWidget(
            legenda = "Positivo",
            indicador = "↗",
            isNegativo = false,
            isNeutral = false
        )
    }
}


private fun extrairMinutosSaldoWidget(valor: String): Int {
    val normalizado = valor
        .trim()
        .lowercase()
        .replace(" ", "")

    val sinal = when {
        normalizado.startsWith("-") -> -1
        normalizado.startsWith("+") -> 1
        else -> 1
    }

    val horas = Regex("""(\d+)h""").find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val minutos = Regex("""h(\d+)min""").find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull()
        ?: Regex("""(\d+)min""").find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull()
        ?: 0

    return sinal * ((horas * 60) + minutos)
}


private data class TempoWidgetVisualV2(
    val texto: String,
    val label: String,
    val isPositivo: Boolean,
    val isNegativo: Boolean,
    val isNeutro: Boolean
)

private fun tempoWidgetVisualV2(
    valor: String,
    exibirSinalPositivo: Boolean = true
): TempoWidgetVisualV2 {
    val minutos = minutosTempoWidgetV2(valor)
    val absoluto = kotlin.math.abs(minutos)
    val horas = absoluto / 60
    val mins = absoluto % 60
    val base = "${horas.toString().padStart(2, '0')}h ${mins.toString().padStart(2, '0')}m"

    val texto = when {
        minutos > 0 && exibirSinalPositivo -> "+$base"
        minutos < 0 -> "-$base"
        else -> base
    }

    return TempoWidgetVisualV2(
        texto = texto,
        label = when {
            minutos > 0 -> "Positivo"
            minutos < 0 -> "Negativo"
            else -> "Neutro"
        },
        isPositivo = minutos > 0,
        isNegativo = minutos < 0,
        isNeutro = minutos == 0
    )
}

private fun formatarTempoWidgetV2(valor: String): String {
    return tempoWidgetVisualV2(valor, exibirSinalPositivo = false).texto
}

private fun corTempoWidgetV2(
    visual: TempoWidgetVisualV2,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) = when {
    visual.isNeutro -> palette.textPrimary
    visual.isNegativo -> palette.accentPink
    else -> COLOR_POSITIVE
}

private fun corTempoWidgetV2Argb(
    visual: TempoWidgetVisualV2,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
): Int = when {
    visual.isNeutro -> palette.textPrimaryArgb
    visual.isNegativo -> palette.accentPinkArgb
    else -> COLOR_POSITIVE_ARGB
}

private fun minutosTempoWidgetV2(valor: String): Int {
    val normalizado = valor
        .trim()
        .lowercase()
        .replace(" ", "")

    val sinal = when {
        normalizado.startsWith("-") -> -1
        else -> 1
    }

    val horas = Regex("""(\d+)h""").find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val minutos = Regex("""h(\d+)min""").find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull()
        ?: Regex("""(\d+)min""").find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull()
        ?: 0

    return sinal * ((horas * 60) + minutos)
}


@Composable
private fun WidgetCompactMetricContent(
    titulo: String,
    valor: String,
    legenda: String,
    isNegativo: Boolean,
    isNeutral: Boolean = false,
    previsao: String,
    atualizacao: String,
    context: Context,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark,
    fundoAtivado: Boolean = true,
    fundoModo: String? = null,
    fundoCorInicio: Int? = null,
    fundoCorFim: Int? = null
) {
    val isSaldo = titulo.contains("Saldo", ignoreCase = true)
    val visual = tempoWidgetVisualV2(
        valor = valor,
        exibirSinalPositivo = isSaldo
    )
    val valorExibido = if (isSaldo) visual.texto else formatarTempoWidgetV2(valor)
    val valorFontSp = widgetSpValue(18)
    val legendaFinal = if (isSaldo) "● ${visual.label}" else legenda
    val corValor = if (isSaldo) {
        corTempoWidgetV2(visual, palette)
    } else {
        palette.textPrimary
    }
    val atualizadoCurto = compactarAtualizacaoWidget(atualizacao)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivityClass<MainActivity>())
    ) {
        WidgetBackgroundLayer(fundoAtivado, fundoModo, fundoCorInicio, fundoCorFim, palette)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titulo,
                    style = TextStyle(
                        fontSize = widgetSp(12),
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                RefreshButton(context, palette = palette)
            }

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text(
                        text = valorExibido,
                        style = TextStyle(
                            fontSize = valorFontSp.sp,
                            fontWeight = FontWeight.Bold,
                            color = corValor
                        ),
                        maxLines = 1
                    )
                    if (legendaFinal.isNotBlank()) {
                        Text(
                            text = legendaFinal,
                            style = TextStyle(
                                fontSize = widgetSp(9),
                                color = palette.textSecondary
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = "Prev. $previsao · $atualizadoCurto",
                style = TextStyle(
                    fontSize = widgetSp(9),
                    color = palette.textSecondary
                ),
                maxLines = 1
            )
        }
    }
}



@Composable
private fun Widget2x1Content(
    titulo: String,
    valor: String,
    isNegativo: Boolean,
    isNeutral: Boolean = false,
    previsao: String,
    atualizacao: String,
    context: Context,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark,
    fundoAtivado: Boolean = true,
    fundoModo: String? = null,
    fundoCorInicio: Int? = null,
    fundoCorFim: Int? = null
) {
    val corValor = when {
        isNeutral -> palette.textPrimary
        isNegativo -> palette.accentPink
        else -> COLOR_POSITIVE
    }

    /*
     * CHM-20260720-A2B39B56:
     * o widget 2x1 tem área útil pequena em alguns launchers Samsung/Android 16.
     * O valor principal não pode disputar espaço com rodapé em duas linhas, senão
     * o banco de horas fica cortado. O layout abaixo reserva uma faixa flexível
     * para o valor e usa rodapé compacto de uma linha.
     */
    val valorFontSp = widgetSpValue(17)
    val valorExibido = valor.trim()

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivityClass<MainActivity>())
    ) {
        WidgetBackgroundLayer(fundoAtivado, fundoModo, fundoCorInicio, fundoCorFim, palette)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titulo,
                    style = TextStyle(
                        fontSize = widgetSp(12),
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                RefreshButton(context, palette = palette)
            }

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = valorExibido,
                    style = TextStyle(
                        fontSize = valorFontSp.sp,
                        fontWeight = FontWeight.Bold,
                        color = corValor
                    ),
                    maxLines = 1
                )
            }

            WidgetFooter(previsao = previsao, atualizacao = atualizacao, palette = palette)
        }
    }
}

// =============================================================================
// COMPONENTES COMPARTILHADOS
// =============================================================================

@Composable
private fun RefreshButton(
    context: Context,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) {
    Box(
        modifier = GlanceModifier
            .size(32.dp)
            .cornerRadius(12.dp)
            .clickable {
                WorkManager.getInstance(context).enqueueUniqueWork(
                    WidgetUpdateWorker.WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "↻",
            style = TextStyle(
                fontSize = widgetSp(16),
                fontWeight = FontWeight.Bold,
                color = palette.primary
            )
        )
    }
}

@Composable
private fun WidgetFooter(
    previsao: String,
    atualizacao: String,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) {
    val atualizadoCurto = compactarAtualizacaoWidget(atualizacao)
    Text(
        text = "Prev. $previsao · $atualizadoCurto",
        style = TextStyle(
            fontSize = widgetSp(9),
            color = palette.textSecondary
        ),
        maxLines = 1
    )
}

private fun compactarAtualizacaoWidget(atualizacao: String): String {
    if (atualizacao.isBlank() || atualizacao.startsWith("--")) return "--/--/-- --:--"

    val partes = atualizacao.trim().split(" ")
    val data = partes.getOrNull(0).orEmpty()
    val hora = partes.getOrNull(1).orEmpty()

    val dataCurta = data.split("/").let { pedacos ->
        when {
            pedacos.size >= 3 -> "${pedacos[0]}/${pedacos[1]}/${pedacos[2].takeLast(2)}"
            pedacos.size == 2 -> "${pedacos[0]}/${pedacos[1]}"
            else -> data
        }
    }

    val horaCurta = hora.split(":").let { pedacos ->
        if (pedacos.size >= 2) "${pedacos[0]}:${pedacos[1]}" else hora
    }

    return listOf(dataCurta, horaCurta)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "--/--/-- --:--" }
}

@Composable
private fun InfoColunaDetalhadaCompacta(
    titulo: String,
    valor: String,
    isNegativo: Boolean,
    isNeutral: Boolean = false,
    modifier: GlanceModifier = GlanceModifier,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) {
    val isSaldoOuBanco = titulo.contains("Saldo", ignoreCase = true) ||
            titulo.contains("Banco", ignoreCase = true)

    val visual = tempoWidgetVisualV2(
        valor = valor,
        exibirSinalPositivo = isSaldoOuBanco
    )

    val valorExibido = if (isSaldoOuBanco) visual.texto else formatarTempoWidgetV2(valor)
    val valorFontSp = widgetSpValue(16)
    val corValor = if (isSaldoOuBanco) {
        corTempoWidgetV2(visual, palette)
    } else {
        palette.textPrimary
    }

    Column(
        modifier = modifier.wrapContentHeight(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = titulo,
            style = TextStyle(
                fontSize = widgetSp(12),
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = valorExibido,
            style = TextStyle(
                fontSize = valorFontSp.sp,
                fontWeight = FontWeight.Bold,
                color = corValor
            ),
            maxLines = 1
        )
    }
}


// =============================================================================
// RECEIVERS
// =============================================================================


class MeuPontoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}



class MeuPontoWidgetRegistroPontoReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidgetRegistroPonto()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}

class MeuPontoWidgetSaldoTotalReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidgetSaldoTotal()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}

class MeuPontoWidgetSaldoDiaReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidgetSaldoDia()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}

class MeuPontoWidgetTrabDiaReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidgetTrabDia()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}


class MeuPontoWidgetFeriasCountdownReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidgetFeriasCountdown()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}

class MeuPontoWidgetRegistrosReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidgetRegistros()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}

class MeuPontoWidgetDetalhadoReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeuPontoWidgetDetalhado()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}
