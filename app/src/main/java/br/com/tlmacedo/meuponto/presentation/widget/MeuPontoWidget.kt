// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/MeuPontoWidget.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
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
import androidx.glance.action.actionStartActivity as actionStartActivityClass

private val COLOR_POSITIVE = ColorProvider(Color(0xFF4CD964))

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
    val textPrimary: ColorProvider,
    val textSecondary: ColorProvider,
    val tagBg: ColorProvider
)

private object WidgetThemePalettes {
    val PremiumDark = WidgetThemePalette(
        id = "premium_dark",
        background = ColorProvider(Color(0xFF080814)),
        surface = ColorProvider(Color(0xFF171226)),
        surfaceAlt = ColorProvider(Color(0xFF211631)),
        border = ColorProvider(Color(0xFF382A63)),
        primary = ColorProvider(Color(0xFFB15CFF)),
        primarySoft = ColorProvider(Color(0x553C1F66)),
        accentPink = ColorProvider(Color(0xFFFF4FA3)),
        accentPinkSoft = ColorProvider(Color(0x55271428)),
        accentGreen = ColorProvider(Color(0xFF45E07A)),
        accentGreenSoft = ColorProvider(Color(0x55113525)),
        accentBlue = ColorProvider(Color(0xFF3F8CFF)),
        accentBlueSoft = ColorProvider(Color(0x55122645)),
        textPrimary = ColorProvider(Color(0xFFFFFFFF)),
        textSecondary = ColorProvider(Color(0xFFB2A7D8)),
        tagBg = ColorProvider(Color(0x443B1F5E))
    )

    val Light = WidgetThemePalette(
        id = "light",
        background = ColorProvider(Color(0xFFF3F0FF)),
        surface = ColorProvider(Color(0xFFFFFFFF)),
        surfaceAlt = ColorProvider(Color(0xFFEDE7FF)),
        border = ColorProvider(Color(0xFFD5C7FF)),
        primary = ColorProvider(Color(0xFF6D35D4)),
        primarySoft = ColorProvider(Color(0x226D35D4)),
        accentPink = ColorProvider(Color(0xFFD81B60)),
        accentPinkSoft = ColorProvider(Color(0x22D81B60)),
        accentGreen = ColorProvider(Color(0xFF1E9B55)),
        accentGreenSoft = ColorProvider(Color(0x221E9B55)),
        accentBlue = ColorProvider(Color(0xFF1565C0)),
        accentBlueSoft = ColorProvider(Color(0x221565C0)),
        textPrimary = ColorProvider(Color(0xFF151223)),
        textSecondary = ColorProvider(Color(0xFF655D7C)),
        tagBg = ColorProvider(Color(0x226D35D4))
    )

    val Amoled = WidgetThemePalette(
        id = "amoled",
        background = ColorProvider(Color(0xFF000000)),
        surface = ColorProvider(Color(0xFF111111)),
        surfaceAlt = ColorProvider(Color(0xFF181818)),
        border = ColorProvider(Color(0xFF2C2C2C)),
        primary = ColorProvider(Color(0xFF8E5CFF)),
        primarySoft = ColorProvider(Color(0x332A1A55)),
        accentPink = ColorProvider(Color(0xFFFF4FA3)),
        accentPinkSoft = ColorProvider(Color(0x332A1020)),
        accentGreen = ColorProvider(Color(0xFF45E07A)),
        accentGreenSoft = ColorProvider(Color(0x33103018)),
        accentBlue = ColorProvider(Color(0xFF3F8CFF)),
        accentBlueSoft = ColorProvider(Color(0x33102035)),
        textPrimary = ColorProvider(Color(0xFFFFFFFF)),
        textSecondary = ColorProvider(Color(0xFFA8A8A8)),
        tagBg = ColorProvider(Color(0x338E5CFF))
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


private val COLOR_BG = WidgetThemePalettes.PremiumDark.background
private val COLOR_CARD_BG = WidgetThemePalettes.PremiumDark.surface
private val COLOR_CARD_PINK = WidgetThemePalettes.PremiumDark.accentPinkSoft
private val COLOR_CARD_GREEN = WidgetThemePalettes.PremiumDark.accentGreenSoft
private val COLOR_CARD_BLUE = WidgetThemePalettes.PremiumDark.accentBlueSoft
private val COLOR_PURPLE = WidgetThemePalettes.PremiumDark.primary
private val COLOR_PINK = WidgetThemePalettes.PremiumDark.accentPink
private val COLOR_GREEN = WidgetThemePalettes.PremiumDark.accentGreen
private val COLOR_BLUE = WidgetThemePalettes.PremiumDark.accentBlue
private val COLOR_ICON_PINK = WidgetThemePalettes.PremiumDark.accentPinkSoft
private val COLOR_ICON_GREEN = WidgetThemePalettes.PremiumDark.accentGreenSoft
private val COLOR_ICON_BLUE = WidgetThemePalettes.PremiumDark.accentBlueSoft
private val COLOR_ICON_PURPLE = WidgetThemePalettes.PremiumDark.primarySoft
private val COLOR_TEXT_PRIMARY = WidgetThemePalettes.PremiumDark.textPrimary
private val COLOR_TEXT_SECONDARY = WidgetThemePalettes.PremiumDark.textSecondary
private val COLOR_TAG_BG = WidgetThemePalettes.PremiumDark.tagBg

// =============================================================================
// WIDGET: Geral (4x1) — três colunas
// =============================================================================

class MeuPontoWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            GlanceTheme {
                GeralContent(prefs = prefs, context = context)
            }
        }
    }

    object Keys {
        val KEY_APELIDO        = stringPreferencesKey("apelido_emprego")
        val KEY_HORAS_HOJE     = stringPreferencesKey("horas_hoje")
        val KEY_SALDO_DIA      = stringPreferencesKey("saldo_dia")
        val KEY_SALDO_DIA_NEG  = stringPreferencesKey("saldo_dia_negativo")
        val KEY_SALDO_TOTAL    = stringPreferencesKey("saldo_total")
        val KEY_SALDO_TOTAL_NEG = stringPreferencesKey("saldo_total_negativo")
        val KEY_SALDO_SEMANA   = stringPreferencesKey("saldo_semana")
        val KEY_SALDO_SEMANA_NEG = stringPreferencesKey("saldo_semana_negativo")
        val KEY_SALDO_MES      = stringPreferencesKey("saldo_mes")
        val KEY_SALDO_MES_NEG  = stringPreferencesKey("saldo_mes_negativo")
        val KEY_REG1           = stringPreferencesKey("registro_1")
        val KEY_REG2           = stringPreferencesKey("registro_2")
        val KEY_REG3           = stringPreferencesKey("registro_3")
        val KEY_REG4           = stringPreferencesKey("registro_4")
        val KEY_PREVISAO       = stringPreferencesKey("previsao_saida")
        val KEY_META_DIA       = stringPreferencesKey("meta_dia")
        val KEY_PROGRESSO_DIA  = stringPreferencesKey("progresso_dia")
        val KEY_ATUALIZACAO    = stringPreferencesKey("ultima_atualizacao")
        val KEY_WIDGET_THEME   = stringPreferencesKey("widget_theme")
        val KEY_FERIAS_TITULO = stringPreferencesKey("ferias_countdown_titulo")
        val KEY_FERIAS_DIAS = stringPreferencesKey("ferias_countdown_dias")
        val KEY_FERIAS_PERIODO = stringPreferencesKey("ferias_countdown_periodo")
        val KEY_FERIAS_DETALHE = stringPreferencesKey("ferias_countdown_detalhe")
        val KEY_FERIAS_AUSENCIA_ID = stringPreferencesKey("ferias_countdown_ausencia_id")
    }
}

@Composable
private fun GeralContent(prefs: Preferences, context: Context) {
    val keys = MeuPontoWidget.Keys

    val apelido = prefs[keys.KEY_APELIDO] ?: "MEU EMPREGO"
    val horasHoje = prefs[keys.KEY_HORAS_HOJE] ?: "00h 00min"
    val saldoDia = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min"
    val saldoDiaNeg = prefs[keys.KEY_SALDO_DIA_NEG] == "true"
    val saldoTotal = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h 00min"
    val saldoTotalNeg = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true"
    val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
    val metaDia = prefs[keys.KEY_META_DIA] ?: "08h 00min"
    val progressoDia = prefs[keys.KEY_PROGRESSO_DIA]?.toIntOrNull() ?: 0
    val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
    val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.background)
            .cornerRadius(24.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable(actionStartActivityClass<MainActivity>())
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            WidgetGeralHeader(
                apelido = apelido,
                atualizadoAgora = atualizacao != "--/--/---- --:--",
                palette = palette,
                context = context
            )

            Spacer(modifier = GlanceModifier.height(5.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(72.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetMetricCard(
                    icon = "▣",
                    titulo = "Trab. dia",
                    valor = horasHoje,
                    sub = "Meta: $metaDia",
                    valueColor = palette.textPrimary,
                    cardBg = palette.accentPinkSoft,
                    iconBg = palette.accentPinkSoft,
                    iconColor = palette.accentPink,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    palette = palette
                )

                Spacer(modifier = GlanceModifier.width(8.dp))

                WidgetMetricCard(
                    icon = "↗",
                    titulo = "Saldo dia",
                    valor = saldoDia,
                    sub = if (saldoDiaNeg) "● Negativo" else "● Positivo",
                    valueColor = if (saldoDiaNeg) palette.accentPink else palette.accentGreen,
                    cardBg = palette.accentGreenSoft,
                    iconBg = palette.accentGreenSoft,
                    iconColor = palette.accentGreen,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    palette = palette
                )

                Spacer(modifier = GlanceModifier.width(8.dp))

                WidgetMetricCard(
                    icon = "◷",
                    titulo = "Banco",
                    valor = saldoTotal,
                    sub = "● Acumulado",
                    valueColor = if (saldoTotalNeg) palette.accentPink else palette.accentBlue,
                    cardBg = palette.accentBlueSoft,
                    iconBg = palette.accentBlueSoft,
                    iconColor = palette.accentBlue,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    palette = palette
                )
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            WidgetDayProgressBar(
                percent = progressoDia,
                metaLabel = metaDia,
                palette = palette
            )

            Spacer(modifier = GlanceModifier.height(4.dp))

            WidgetGeralFooter(
                previsao = previsao,
                atualizacao = atualizacao,
                palette = palette
            )
        }
    }
}


@Composable
private fun WidgetGeralHeader(
    apelido: String,
    atualizadoAgora: Boolean,
    palette: WidgetThemePalette,
    context: Context
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(34.dp)
                .background(palette.primarySoft)
                .cornerRadius(17.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "◔",
                style = TextStyle(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary
                )
            )
        }

        Spacer(modifier = GlanceModifier.width(9.dp))

        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = apelido.uppercase(),
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                ),
                maxLines = 1
            )
            Text(
                text = "Resumo do dia",
                style = TextStyle(
                    fontSize = 10.sp,
                    color = palette.textSecondary
                ),
                maxLines = 1
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            RefreshButton(context = context, palette = palette)
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = if (atualizadoAgora) "Atualizado agora" else "Toque para atualizar",
                style = TextStyle(
                    fontSize = 9.sp,
                    color = palette.textSecondary
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WidgetGeralFooter(
    previsao: String,
    atualizacao: String,
    palette: WidgetThemePalette
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(palette.surfaceAlt)
            .cornerRadius(16.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(26.dp)
                .background(palette.primarySoft)
                .cornerRadius(13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▦",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary
                )
            )
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        Column(
            modifier = GlanceModifier.defaultWeight()
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Previsão",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                )

                Spacer(modifier = GlanceModifier.width(6.dp))

                Text(
                    text = "HOJE",
                    style = TextStyle(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary
                    )
                )
            }

            Text(
                text = previsao,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            )
        }

        Text(
            text = atualizacao,
            style = TextStyle(
                fontSize = 9.sp,
                color = palette.textSecondary
            )
        )
    }
}


@Composable
private fun WidgetMetricCard(
    icon: String,
    titulo: String,
    valor: String,
    sub: String,
    valueColor: ColorProvider,
    cardBg: ColorProvider,
    iconBg: ColorProvider,
    iconColor: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
    palette: WidgetThemePalette
) {
    Column(
        modifier = modifier
            .background(cardBg)
            .cornerRadius(18.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(23.dp)
                    .background(iconBg)
                    .cornerRadius(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = iconColor
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(5.dp))

            Text(
                text = titulo,
                style = TextStyle(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary
                )
            )
        }

        Box(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = valor,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
            )
        }

        Text(
            text = sub,
            style = TextStyle(
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium,
                color = valueColor
            )
        )
    }
}


@Composable
private fun WidgetDayProgressBar(
    percent: Int,
    metaLabel: String,
    palette: WidgetThemePalette
) {
    val filled = percent.coerceIn(0, 100)
    val metaAtingida = filled >= 100
    val fillColor = if (metaAtingida) palette.accentGreen else palette.accentPink
    val totalWidth = LocalSize.current.width
    val filledWidth = totalWidth * (filled / 100f)

    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(8.dp)
                .background(palette.surfaceAlt)
                .cornerRadius(4.dp)
        ) {
            if (filled > 0) {
                Box(
                    modifier = GlanceModifier
                        .width(filledWidth)
                        .fillMaxHeight()
                        .background(fillColor)
                        .cornerRadius(4.dp)
                ) {}
            }
        }

        Spacer(modifier = GlanceModifier.height(3.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = "0h",
                style = TextStyle(fontSize = 9.sp, color = palette.textSecondary),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$filled% · $metaLabel",
                style = TextStyle(fontSize = 9.sp, color = fillColor)
            )
        }
    }
}

@Composable
private fun WidgetCard(
    icon: String,
    titulo: String,
    valor: String,
    sub: String,
    valueColor: ColorProvider = COLOR_TEXT_PRIMARY,
    cardBg: ColorProvider = COLOR_CARD_BG,
    iconBg: ColorProvider = COLOR_TAG_BG,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .background(cardBg)
            .cornerRadius(12.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Ícone + título
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier
                        .size(22.dp)
                        .background(iconBg)
                        .cornerRadius(11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = icon, style = TextStyle(fontSize = 10.sp))
                }
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = titulo,
                    style = TextStyle(fontSize = 9.sp, color = COLOR_TEXT_SECONDARY),
                    maxLines = 1
                )
            }
            // Valor centralizado verticalmente no espaço restante
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = valor,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = valueColor
                    ),
                    maxLines = 1
                )
            }
            // Sub-label
            Text(
                text = sub,
                style = TextStyle(fontSize = 8.sp, color = COLOR_TEXT_SECONDARY),
                maxLines = 1
            )
        }
    }
}

// =============================================================================
// WIDGET: Registro de ponto (1x1) — ação rápida
// =============================================================================

class MeuPontoWidgetRegistroPonto : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val registrarIntent = Intent(context, MainActivity::class.java).apply {
            action = "br.com.tlmacedo.meuponto.ACTION_REGISTRAR_PONTO"
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        provideContent {
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        .clickable(actionStartActivity(registrarIntent)),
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
                                fontSize = 18.sp,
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

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            Widget2x1Content(
                titulo = "Banco de horas",
                valor = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h 00min",
                isNegativo = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true",
                previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                context = context,
                palette = palette
            )
        }
    }
}

// =============================================================================
// WIDGET: Saldo do dia (2x1)
// =============================================================================

class MeuPontoWidgetSaldoDia : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            Widget2x1Content(
                titulo = "Saldo do dia",
                valor = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min",
                isNegativo = prefs[keys.KEY_SALDO_DIA_NEG] == "true",
                previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                context = context,
                palette = palette
            )
        }
    }
}

// =============================================================================
// WIDGET: Trab. no dia (2x1)
// =============================================================================

class MeuPontoWidgetTrabDia : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            Widget2x1Content(
                titulo = "Trab. no dia",
                valor = prefs[keys.KEY_HORAS_HOJE] ?: "--h --min",
                isNegativo = false,
                isNeutral = true,
                previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                context = context,
                palette = palette
            )
        }
    }
}


// =============================================================================
// WIDGET: Contador de férias (2x1)
// =============================================================================

class MeuPontoWidgetFeriasCountdown : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])

            FeriasCountdownWidgetContent(
                titulo = prefs[keys.KEY_FERIAS_TITULO] ?: "Sem férias no contador",
                dias = prefs[keys.KEY_FERIAS_DIAS] ?: "",
                periodo = prefs[keys.KEY_FERIAS_PERIODO]
                    ?: "Ative o contador em uma férias futura.",
                detalhe = prefs[keys.KEY_FERIAS_DETALHE] ?: "",
                ausenciaId = prefs[keys.KEY_FERIAS_AUSENCIA_ID]?.toLongOrNull(),
                atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                context = context,
                palette = palette
            )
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
    palette: WidgetThemePalette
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

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.background)
            .clickable(openAction)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Contador de férias",
                    style = TextStyle(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )

                RefreshButton(context, palette = palette)
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .width(58.dp)
                        .fillMaxHeight()
                        .background(palette.primarySoft)
                        .cornerRadius(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dias.ifBlank { "—" },
                            style = TextStyle(
                                fontSize = if (dias.length <= 2) 24.sp else 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = if (dias == "1") "dia" else "dias",
                            style = TextStyle(
                                fontSize = 8.sp,
                                color = palette.textSecondary
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(10.dp))

                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = titulo,
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        ),
                        maxLines = 1
                    )

                    Text(
                        text = periodo,
                        style = TextStyle(
                            fontSize = 10.sp,
                            color = palette.textSecondary
                        ),
                        maxLines = 1
                    )

                    if (detalhe.isNotBlank()) {
                        Text(
                            text = detalhe,
                            style = TextStyle(
                                fontSize = 9.sp,
                                color = palette.primary
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = "Atualizado: $atualizacao",
                style = TextStyle(
                    fontSize = 9.sp,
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

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.background)
                    .clickable(actionStartActivityClass<MainActivity>())
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Últimos registros",
                            style = TextStyle(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        RefreshButton(context, palette = palette)
                    }

                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val regs = listOf(
                            prefs[keys.KEY_REG1] to "Entrada",
                            prefs[keys.KEY_REG2] to "Saída",
                            prefs[keys.KEY_REG3] to "Entrada",
                            prefs[keys.KEY_REG4] to "Saída"
                        )
                        regs.forEach { (time, label) ->
                            Box(
                                modifier = GlanceModifier.defaultWeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label,
                                        style = TextStyle(
                                            fontSize = 7.sp,
                                            color = palette.textSecondary
                                        ),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = GlanceModifier.height(2.dp))
                                    Text(
                                        text = time ?: "--:--",
                                        style = TextStyle(
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))
                    WidgetFooter(
                        previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                        atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                        palette = palette
                    )
                }
            }
        }
    }
}

// =============================================================================
// WIDGET: Detalhado (4x2)
// =============================================================================

class MeuPontoWidgetDetalhado : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.background)
                    .clickable(actionStartActivityClass<MainActivity>())
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = (prefs[keys.KEY_APELIDO] ?: "Meu emprego").uppercase(),
                            style = TextStyle(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            ),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1
                        )
                        RefreshButton(context, palette = palette)
                    }

                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoColuna(
                            titulo = "Trab. no dia",
                            valor = prefs[keys.KEY_HORAS_HOJE] ?: "--h --min",
                            isNegativo = false,
                            isNeutral = true,
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )
                        InfoColuna(
                            titulo = "Saldo dia",
                            valor = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min",
                            isNegativo = prefs[keys.KEY_SALDO_DIA_NEG] == "true",
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )
                        InfoColuna(
                            titulo = "Banco de horas",
                            valor = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h 00min",
                            isNegativo = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true",
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )
                    }

                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoColuna(
                            titulo = "Saldo semana",
                            valor = prefs[keys.KEY_SALDO_SEMANA] ?: "+00h 00min",
                            isNegativo = prefs[keys.KEY_SALDO_SEMANA_NEG] == "true",
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )
                        InfoColuna(
                            titulo = "Saldo mês",
                            valor = prefs[keys.KEY_SALDO_MES] ?: "+00h 00min",
                            isNegativo = prefs[keys.KEY_SALDO_MES_NEG] == "true",
                            modifier = GlanceModifier.defaultWeight(),
                            palette = palette
                        )
                    }

                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val regs = listOf(
                            prefs[keys.KEY_REG1] to "Entrada",
                            prefs[keys.KEY_REG2] to "Saída",
                            prefs[keys.KEY_REG3] to "Entrada",
                            prefs[keys.KEY_REG4] to "Saída"
                        )
                        regs.forEach { (time, label) ->
                            Box(
                                modifier = GlanceModifier.defaultWeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = label,
                                        style = TextStyle(
                                            fontSize = 6.sp,
                                            color = palette.textSecondary
                                        ),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = GlanceModifier.height(1.dp))
                                    Text(
                                        text = time ?: "--:--",
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))
                    WidgetFooter(
                        previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                        atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                        palette = palette
                    )
                }
            }
        }
    }
}

// =============================================================================
// LAYOUTS REUTILIZÁVEIS
// =============================================================================

@Composable
private fun Widget2x1Content(
    titulo: String,
    valor: String,
    isNegativo: Boolean,
    isNeutral: Boolean = false,
    previsao: String,
    atualizacao: String,
    context: Context,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) {
    val corValor = when {
        isNeutral  -> palette.textPrimary
        isNegativo -> palette.accentPink
        else       -> COLOR_POSITIVE
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.background)
            .clickable(actionStartActivityClass<MainActivity>())
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titulo,
                    style = TextStyle(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                RefreshButton(context, palette = palette)
            }

            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = valor,
                    style = TextStyle(
                        fontSize = 26.sp,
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
            .background(palette.tagBg)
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
                fontSize = 16.sp,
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
    Column {
        Text(
            text = "Previsão de saída: $previsao",
            style = TextStyle(
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        )
        Text(
            text = "Atualizado: $atualizacao",
            style = TextStyle(
                fontSize = 11.sp,
                color = palette.textSecondary
            )
        )
    }
}

@Composable
private fun InfoColuna(
    titulo: String,
    valor: String,
    isNegativo: Boolean,
    isNeutral: Boolean = false,
    modifier: GlanceModifier = GlanceModifier,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) {
    val corValor = when {
        isNeutral  -> palette.textPrimary
        isNegativo -> palette.accentPink
        else       -> COLOR_POSITIVE
    }

    Column(
        modifier = modifier.wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = titulo,
            style = TextStyle(
                fontSize = 8.sp,
                color = palette.textSecondary
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(3.dp))
        Text(
            text = valor,
            style = TextStyle(
                fontSize = 14.sp,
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

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }
}
