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
import androidx.glance.appwidget.SizeMode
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
import kotlin.math.roundToInt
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

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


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
        val KEY_APELIDO = stringPreferencesKey("apelido_emprego")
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
        val KEY_ATUALIZACAO = stringPreferencesKey("ultima_atualizacao")
        val KEY_WIDGET_THEME = stringPreferencesKey("widget_theme")
        val KEY_FERIAS_TITULO = stringPreferencesKey("ferias_countdown_titulo")
        val KEY_FERIAS_DIAS = stringPreferencesKey("ferias_countdown_dias")
        val KEY_FERIAS_PERIODO = stringPreferencesKey("ferias_countdown_periodo")
        val KEY_FERIAS_DETALHE = stringPreferencesKey("ferias_countdown_detalhe")
        val KEY_FERIAS_AUSENCIA_ID = stringPreferencesKey("ferias_countdown_ausencia_id")
    }
}


private data class ResumoDiaPremiumScale(
    val outerPadding: Int,
    val headerTitle: Int,
    val headerSubtitle: Int,
    val headerInfo: Int,
    val logoSize: Int,
    val refreshSize: Int,
    val cardPadding: Int,
    val cardIconBox: Int,
    val cardTitle: Int,
    val cardValue: Int,
    val cardSub: Int,
    val progressLabel: Int,
    val footerTitle: Int,
    val footerInfo: Int,
    val gap: Int
)

@Composable
private fun resumoDiaPremiumScale(): ResumoDiaPremiumScale {
    val size = LocalSize.current
    return when {
        size.width >= 420.dp -> ResumoDiaPremiumScale(
            outerPadding = 16,
            headerTitle = 26,
            headerSubtitle = 15,
            headerInfo = 13,
            logoSize = 52,
            refreshSize = 44,
            cardPadding = 13,
            cardIconBox = 34,
            cardTitle = 14,
            cardValue = 28,
            cardSub = 12,
            progressLabel = 13,
            footerTitle = 15,
            footerInfo = 14,
            gap = 10
        )

        size.width >= 360.dp -> ResumoDiaPremiumScale(
            outerPadding = 13,
            headerTitle = 22,
            headerSubtitle = 13,
            headerInfo = 11,
            logoSize = 44,
            refreshSize = 40,
            cardPadding = 10,
            cardIconBox = 30,
            cardTitle = 12,
            cardValue = 23,
            cardSub = 10,
            progressLabel = 11,
            footerTitle = 13,
            footerInfo = 12,
            gap = 8
        )

        else -> ResumoDiaPremiumScale(
            outerPadding = 10,
            headerTitle = 18,
            headerSubtitle = 11,
            headerInfo = 10,
            logoSize = 36,
            refreshSize = 34,
            cardPadding = 8,
            cardIconBox = 26,
            cardTitle = 10,
            cardValue = 18,
            cardSub = 9,
            progressLabel = 10,
            footerTitle = 11,
            footerInfo = 10,
            gap = 6
        )
    }
}

private fun tempoWidgetValorResumoDia(
    valor: String,
    exibirSinalPositivo: Boolean = true
): TempoWidgetVisualV2 {
    return tempoWidgetVisualV2(valor, exibirSinalPositivo = exibirSinalPositivo)
}

private fun textoAtualizadoResumoDia(atualizacao: String): String {
    if (atualizacao.isBlank() || atualizacao.startsWith("--")) return "Atualizado agora"
    return "Atualizado agora"
}

private fun textoHorarioResumoDia(previsao: String, atualizacao: String): String {
    val prev = previsao.takeIf { it.isNotBlank() && !it.startsWith("--") }
    if (prev != null) return prev

    if (atualizacao.isBlank() || atualizacao.startsWith("--")) return "--:--"
    return atualizacao
}

private fun textoFooterResumoDia(atualizacao: String): String {
    if (atualizacao.isBlank() || atualizacao.startsWith("--")) return "--/--/---- --:--"
    return atualizacao
}




@Composable
private fun GeralContent(prefs: Preferences, context: Context) {
    val keys = MeuPontoWidget.Keys
    val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
    val scale = resumoDiaPremiumScale()

    /*
     * CHM-20260720-A2B39B56:
     * Layout conservador para garantir que o launcher consiga adicionar o widget.
     * Mantém os dados vindos do WidgetUpdateWorker, sem cálculo paralelo ao app.
     */
    val emprego = prefs[keys.KEY_APELIDO] ?: "Meu Ponto"
    val horasHojeRaw = prefs[keys.KEY_HORAS_HOJE] ?: "00h 00min"
    val saldoDiaRaw = prefs[keys.KEY_SALDO_DIA] ?: "00h 00min"
    val saldoTotalRaw = prefs[keys.KEY_SALDO_TOTAL] ?: "00h 00min"
    val metaDiaRaw = prefs[keys.KEY_META_DIA] ?: "08h 00min"
    val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
    val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"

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

    val minutosTrabalhados = kotlin.math.max(0, minutosTempoWidgetV2(horasHojeRaw))
    val minutosMeta = kotlin.math.max(1, kotlin.math.abs(minutosTempoWidgetV2(metaDiaRaw)))
    val progresso = ((minutosTrabalhados * 100) / minutosMeta).coerceIn(0, 100)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(android.graphics.Color.argb(232, 3, 5, 12)))
            .cornerRadius(26.dp)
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
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ColorProvider(android.graphics.Color.argb(50, 122, 91, 255)))
                        .cornerRadius(12.dp),
                    contentAlignment = Alignment.Center
                ) {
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

                Spacer(modifier = GlanceModifier.width(9.dp))

                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = emprego.uppercase(),
                        style = TextStyle(
                            fontSize = widgetSp(18),
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Resumo do dia",
                        style = TextStyle(
                            fontSize = widgetSp(11),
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
                            fontSize = widgetSp(9),
                            color = palette.textSecondary
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResumoDiaSafeCard(
                    titulo = "Trab hoje",
                    valor = trabalhadoVisual.texto,
                    detalhe = "Meta: ${metaDiaVisual.texto}",
                    icon = "◴",
                    valorColor = palette.textPrimary,
                    fundo = ColorProvider(android.graphics.Color.argb(48, 255, 54, 169)),
                    scale = scale,
                    modifier = GlanceModifier.defaultWeight()
                )

                Spacer(modifier = GlanceModifier.width(7.dp))

                ResumoDiaSafeCard(
                    titulo = "Saldo dia",
                    valor = saldoDiaVisual.texto,
                    detalhe = saldoDiaVisual.label,
                    icon = when {
                        saldoDiaVisual.isNegativo -> "↘"
                        saldoDiaVisual.isPositivo -> "↗"
                        else -> "•"
                    },
                    valorColor = corTempoWidgetV2(saldoDiaVisual, palette),
                    fundo = when {
                        saldoDiaVisual.isNegativo -> ColorProvider(
                            android.graphics.Color.argb(
                                48,
                                255,
                                80,
                                95
                            )
                        )

                        saldoDiaVisual.isPositivo -> ColorProvider(
                            android.graphics.Color.argb(
                                48,
                                42,
                                220,
                                132
                            )
                        )

                        else -> ColorProvider(android.graphics.Color.argb(38, 255, 255, 255))
                    },
                    scale = scale,
                    modifier = GlanceModifier.defaultWeight()
                )

                Spacer(modifier = GlanceModifier.width(7.dp))

                ResumoDiaSafeCard(
                    titulo = "Banco",
                    valor = bancoVisual.texto,
                    detalhe = "",
                    icon = "◷",
                    valorColor = corTempoWidgetV2(bancoVisual, palette),
                    fundo = ColorProvider(android.graphics.Color.argb(48, 47, 128, 255)),
                    scale = scale,
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "0h",
                    style = TextStyle(
                        fontSize = widgetSp(10),
                        color = palette.textSecondary
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )

                Text(
                    text = "$progresso% · ${metaDiaVisual.texto}",
                    style = TextStyle(
                        fontSize = widgetSp(11),
                        fontWeight = FontWeight.Bold,
                        color = palette.accentPink
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(5.dp))

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(ColorProvider(android.graphics.Color.argb(70, 255, 255, 255)))
                    .cornerRadius(8.dp)
            ) {}

            Spacer(modifier = GlanceModifier.height(7.dp))

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ColorProvider(android.graphics.Color.argb(42, 255, 255, 255)))
                    .cornerRadius(15.dp)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Previsão para hoje",
                        style = TextStyle(
                            fontSize = widgetSp(12),
                            fontWeight = FontWeight.Bold,
                            color = palette.textSecondary
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )

                    Text(
                        text = textoHorarioResumoDia(previsao, atualizacao),
                        style = TextStyle(
                            fontSize = widgetSp(11),
                            color = palette.textPrimary
                        ),
                        maxLines = 1
                    )
                }
            }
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
                    fontSize = widgetSp(21),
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
                    fontSize = widgetSp(16),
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
            RefreshButton(context = context, palette = palette)
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = if (atualizadoAgora) "Atualizado agora" else "Toque para atualizar",
                style = TextStyle(
                    fontSize = widgetSp(12),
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
                    fontSize = widgetSp(13),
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
                    text = "Previsão para hoje",
                    style = TextStyle(
                        fontSize = widgetSp(12),
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                )

                Spacer(modifier = GlanceModifier.width(6.dp))

                Text(
                    text = "HOJE",
                    style = TextStyle(
                        fontSize = widgetSp(9),
                        fontWeight = FontWeight.Bold,
                        color = palette.primary
                    )
                )
            }

            Text(
                text = previsao,
                style = TextStyle(
                    fontSize = widgetSp(15),
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            )
        }

        Text(
            text = atualizacao,
            style = TextStyle(
                fontSize = widgetSp(12),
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
                        fontSize = widgetSp(13),
                        fontWeight = FontWeight.Bold,
                        color = iconColor
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(5.dp))

            Text(
                text = titulo,
                style = TextStyle(
                    fontSize = widgetSp(12),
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
                    fontSize = widgetSp(15),
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
            )
        }

        Text(
            text = sub,
            style = TextStyle(
                fontSize = widgetSp(9),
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
                style = TextStyle(fontSize = widgetSp(12), color = palette.textSecondary),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$filled% · $metaLabel",
                style = TextStyle(fontSize = widgetSp(12), color = fillColor)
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
                    Text(text = icon, style = TextStyle(fontSize = widgetSp(12)))
                }
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = titulo,
                    style = TextStyle(fontSize = widgetSp(12), color = COLOR_TEXT_SECONDARY),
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
                        fontSize = widgetSp(15),
                        fontWeight = FontWeight.Bold,
                        color = valueColor
                    ),
                    maxLines = 1
                )
            }
            // Sub-label
            Text(
                text = sub,
                style = TextStyle(fontSize = widgetSp(9), color = COLOR_TEXT_SECONDARY),
                maxLines = 1
            )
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
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            Widget2x1Content(
                titulo = "Banco",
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


@Composable
private fun ResumoDiaSafeCard(
    titulo: String,
    valor: String,
    detalhe: String,
    icon: String,
    valorColor: ColorProvider,
    fundo: ColorProvider,
    scale: ResumoDiaPremiumScale,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(fundo)
            .cornerRadius(16.dp)
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = icon,
                    style = TextStyle(
                        fontSize = widgetSp(10),
                        fontWeight = FontWeight.Bold,
                        color = WidgetThemePalettes.PremiumDark.textSecondary
                    ),
                    maxLines = 1
                )

                Spacer(modifier = GlanceModifier.width(4.dp))

                Text(
                    text = titulo,
                    style = TextStyle(
                        fontSize = widgetSp(10),
                        fontWeight = FontWeight.Bold,
                        color = WidgetThemePalettes.PremiumDark.textSecondary
                    ),
                    maxLines = 2,
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            Spacer(modifier = GlanceModifier.height(5.dp))

            Text(
                text = valor,
                style = TextStyle(
                    fontSize = when {
                        valor.length >= 11 -> widgetSp(17)
                        valor.length >= 9 -> widgetSp(18)
                        else -> widgetSp(19)
                    },
                    fontWeight = FontWeight.Bold,
                    color = valorColor
                ),
                maxLines = 1
            )

            if (detalhe.isNotBlank()) {
                Spacer(modifier = GlanceModifier.height(2.dp))

                Text(
                    text = detalhe,
                    style = TextStyle(
                        fontSize = widgetSp(8),
                        color = WidgetThemePalettes.PremiumDark.textSecondary
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ResumoDiaPremiumCard(
    titulo: String,
    valor: String,
    detalhe: String,
    icon: String,
    valueColor: ColorProvider,
    accentColor: ColorProvider,
    backgroundColor: ColorProvider,
    scale: ResumoDiaPremiumScale,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(ColorProvider(android.graphics.Color.argb(64, 255, 255, 255)))
            .cornerRadius(18.dp)
            .padding(1.dp)
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(backgroundColor)
                .cornerRadius(17.dp)
                .padding(scale.cardPadding.dp)
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(scale.cardIconBox.dp)
                            .background(
                                ColorProvider(
                                    android.graphics.Color.argb(
                                        42,
                                        255,
                                        255,
                                        255
                                    )
                                )
                            )
                            .cornerRadius((scale.cardIconBox / 2).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = icon,
                            style = TextStyle(
                                fontSize = widgetSp(13),
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(7.dp))

                    Text(
                        text = titulo,
                        style = TextStyle(
                            fontSize = widgetSp(scale.cardTitle),
                            fontWeight = FontWeight.Bold,
                            color = WidgetThemePalettes.PremiumDark.textSecondary
                        ),
                        maxLines = 2,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                Text(
                    text = valor,
                    style = TextStyle(
                        fontSize = when {
                            valor.length >= 11 -> widgetSp(scale.cardValue - 4)
                            valor.length >= 9 -> widgetSp(scale.cardValue - 2)
                            else -> widgetSp(scale.cardValue)
                        },
                        fontWeight = FontWeight.Bold,
                        color = valueColor
                    ),
                    maxLines = 1
                )

                Spacer(modifier = GlanceModifier.height(3.dp))

                if (detalhe.isNotBlank()) {
                    Text(
                        text = detalhe,
                        style = TextStyle(
                            fontSize = widgetSp(scale.cardSub),
                            color = WidgetThemePalettes.PremiumDark.textSecondary
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}


@Composable
private fun WidgetDayProgressBarPremium(
    progresso: Int,
    metaLabel: String,
    palette: WidgetThemePalette,
    scale: ResumoDiaPremiumScale
) {
    val larguraPreenchida = when {
        progresso >= 100 -> 100
        progresso >= 90 -> 90
        progresso >= 80 -> 80
        progresso >= 70 -> 70
        progresso >= 60 -> 60
        progresso >= 50 -> 50
        progresso >= 40 -> 40
        progresso >= 30 -> 30
        progresso >= 20 -> 20
        progresso >= 10 -> 10
        progresso > 0 -> 6
        else -> 0
    }

    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(9.dp)
                .background(ColorProvider(android.graphics.Color.argb(72, 255, 255, 255)))
                .cornerRadius(10.dp)
        ) {
            if (larguraPreenchida > 0) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxHeight()
                        .width((larguraPreenchida * 3).dp)
                        .background(palette.accentPink)
                        .cornerRadius(10.dp)
                ) {}
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = "0h",
                style = TextStyle(
                    fontSize = widgetSp(scale.progressLabel),
                    color = palette.textSecondary
                ),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            Text(
                text = "$progresso% · $metaLabel",
                style = TextStyle(
                    fontSize = widgetSp(scale.progressLabel),
                    color = palette.accentPink
                ),
                maxLines = 1
            )
        }
    }
}


@Composable
private fun ResumoDiaPremiumFooter(
    previsao: String,
    atualizacao: String,
    palette: WidgetThemePalette,
    scale: ResumoDiaPremiumScale
) {
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(android.graphics.Color.argb(50, 255, 255, 255)))
            .cornerRadius(16.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(32.dp)
                    .background(ColorProvider(android.graphics.Color.argb(58, 122, 91, 255)))
                    .cornerRadius(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▣",
                    style = TextStyle(
                        fontSize = widgetSp(13),
                        color = palette.primary
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Text(
                text = "Previsão para hoje",
                style = TextStyle(
                    fontSize = widgetSp(scale.footerTitle),
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary
                ),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )

            Text(
                text = previsao,
                style = TextStyle(
                    fontSize = widgetSp(scale.footerInfo),
                    color = palette.textPrimary
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.width(10.dp))

            Text(
                text = atualizacao,
                style = TextStyle(
                    fontSize = widgetSp(scale.footerInfo),
                    color = palette.textSecondary
                ),
                maxLines = 1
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
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val valor = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min"
            val isNegativo = prefs[keys.KEY_SALDO_DIA_NEG] == "true"
            val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
            val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])

            val visual = saldoDiaVisualWidget(valor, isNegativo)

            WidgetCompactMetricContent(
                titulo = "Saldo do dia",
                valor = valor,
                legenda = "${visual.indicador} ${visual.legenda}",
                isNegativo = visual.isNegativo,
                isNeutral = visual.isNeutral,
                previsao = previsao,
                atualizacao = atualizacao,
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

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val valor = prefs[keys.KEY_HORAS_HOJE] ?: "--h --min"
            val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
            val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])

            WidgetCompactMetricContent(
                titulo = "Trab. no dia",
                valor = valor,
                legenda = "Trabalhado",
                isNegativo = false,
                isNeutral = true,
                previsao = previsao,
                atualizacao = atualizacao,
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

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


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
            .background(palette.background)
            .clickable(openAction)
    ) {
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
                                    fontSize = if (dias.length <= 2) 18.sp else 15.sp,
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
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            val atualizadoCurto = compactarAtualizacaoWidget(
                prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            )
            val registros = listOf(
                prefs[keys.KEY_REG1] to "Ent.",
                prefs[keys.KEY_REG2] to "Saí.",
                prefs[keys.KEY_REG3] to "Ent.",
                prefs[keys.KEY_REG4] to "Saí."
            )

            /*
             * CHM-20260720-A2B39B56:
             * Últimos registros precisa ser um cartão horizontal compacto.
             * O layout anterior ficava alto demais em launchers Samsung, deixando
             * muito espaço vazio ao redor dos horários.
             */
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.background)
                    .clickable(actionStartActivityClass<MainActivity>())
            ) {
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


// =============================================================================
// WIDGET: Detalhado (4x2)
// =============================================================================


class MeuPontoWidgetDetalhado : GlanceAppWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Exact


    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            val palette = WidgetThemePalettes.from(prefs[keys.KEY_WIDGET_THEME])
            val atualizadoCurto = compactarAtualizacaoWidget(
                prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
            )

            /*
             * CHM-20260720-A2B39B56:
             * Resumo detalhado deve priorizar leitura rápida em 4x1. Mantém
             * os três números principais com fonte maior e desloca semana/mês
             * para uma linha curta, removendo o vazio vertical do 4x2.
             */
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.background)
                    .clickable(actionStartActivityClass<MainActivity>())
            ) {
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
                            text = "Sem. ${compactarValorPrincipalWidget(prefs[keys.KEY_SALDO_SEMANA] ?: "+00h 00min")}",
                            style = TextStyle(
                                fontSize = widgetSp(9),
                                color = palette.textSecondary
                            ),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1
                        )

                        Text(
                            text = "Mês ${compactarValorPrincipalWidget(prefs[keys.KEY_SALDO_MES] ?: "+00h 00min")}",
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


@Composable
private fun widgetFontScale(): Float {
    /*
     * CHM-20260720-A2B39B56:
     * usa o tamanho real entregue pelo launcher para aumentar fonte quando
     * o widget é redimensionado. O valor é conservador para evitar cortes
     * em zoom/fonte alta do Android.
     */
    val size = LocalSize.current

    return when {
        size.width >= 360.dp || size.height >= 180.dp -> 1.22f
        size.width >= 320.dp || size.height >= 150.dp -> 1.16f
        size.width >= 260.dp || size.height >= 120.dp -> 1.11f
        size.width >= 190.dp || size.height >= 90.dp -> 1.07f
        else -> 1.04f
    }
}

@Composable
private fun widgetSp(base: Int) =
    (base * widgetFontScale())
        .roundToInt()
        .coerceAtLeast(base + 1)
        .sp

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
    val base = "${horas.toString().padStart(2, '0')}h ${mins.toString().padStart(2, '0')}min"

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
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) {
    val isSaldo = titulo.contains("Saldo", ignoreCase = true)
    val visual = tempoWidgetVisualV2(
        valor = valor,
        exibirSinalPositivo = isSaldo
    )
    val valorExibido = if (isSaldo) visual.texto else formatarTempoWidgetV2(valor)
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
            .background(palette.background)
            .clickable(actionStartActivityClass<MainActivity>())
    ) {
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
                            fontSize = when {
                                valorExibido.length >= 11 -> 15.sp
                                valorExibido.length >= 9 -> 16.sp
                                else -> 18.sp
                            },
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
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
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
    val valorExibido = compactarValorPrincipalWidget(valor)
    val valorFontSize = when {
        valorExibido.length >= 11 -> 14.sp
        valorExibido.length >= 9 -> 15.sp
        else -> 17.sp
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
                        fontSize = valorFontSize,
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

private fun compactarValorPrincipalWidget(valor: String): String {
    /*
     * CHM-20260720-A2B39B56:
     * alguns launchers aplicam zoom/fonte do sistema também ao widget.
     * Remover espaços internos reduz a largura visual sem perder o formato
     * de horas/minutos, evitando cortes como "+02h 52..." no 2x1.
     */
    return valor
        .trim()
        .replace(" ", "")
        .replace("mins", "min")
}

private fun compactarAtualizacaoWidget(atualizacao: String): String {
    if (atualizacao.isBlank() || atualizacao.startsWith("--")) return "--/-- --:--"

    val partes = atualizacao.trim().split(" ")
    val data = partes.getOrNull(0).orEmpty()
    val hora = partes.getOrNull(1).orEmpty()

    val dataCurta = data.split("/").let { pedacos ->
        if (pedacos.size >= 2) "${pedacos[0]}/${pedacos[1]}" else data
    }

    val horaCurta = hora.split(":").let { pedacos ->
        if (pedacos.size >= 2) "${pedacos[0]}:${pedacos[1]}" else hora
    }

    return listOf(dataCurta, horaCurta)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "--/-- --:--" }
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
        isNeutral -> palette.textPrimary
        isNegativo -> palette.accentPink
        else -> COLOR_POSITIVE
    }

    Column(
        modifier = modifier.wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = titulo,
            style = TextStyle(
                fontSize = widgetSp(9),
                color = palette.textSecondary
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(3.dp))
        Text(
            text = valor,
            style = TextStyle(
                fontSize = widgetSp(14),
                fontWeight = FontWeight.Bold,
                color = corValor
            ),
            maxLines = 1
        )
    }
}


@Composable
private fun InfoColunaDetalhada(
    titulo: String,
    valor: String,
    isNegativo: Boolean,
    isNeutral: Boolean = false,
    modifier: GlanceModifier = GlanceModifier,
    palette: WidgetThemePalette = WidgetThemePalettes.PremiumDark
) {
    val corValor = when {
        isNeutral -> palette.textPrimary
        isNegativo -> palette.accentPink
        else -> COLOR_POSITIVE
    }

    Column(
        modifier = modifier.wrapContentHeight(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = titulo,
            style = TextStyle(
                fontSize = widgetSp(9),
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = compactarValorPrincipalWidget(valor),
            style = TextStyle(
                fontSize = widgetSp(13),
                fontWeight = FontWeight.Bold,
                color = corValor
            ),
            maxLines = 1
        )
    }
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
                fontSize = when {
                    valorExibido.length >= 11 -> 14.sp
                    valorExibido.length >= 9 -> 15.sp
                    else -> 16.sp
                },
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


class MeuPontoWidgetReceiver : android.appwidget.AppWidgetProvider() {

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
        ResumoDiaRemoteViewsRenderer.updatePlaceholder(context, appWidgetManager, appWidgetIds)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        WidgetUpdateWorker.scheduleNow(context)
    }

    override fun onReceive(context: Context, intent: android.content.Intent) {
        super.onReceive(context, intent)

        if (intent.action == ResumoDiaRemoteViewsRenderer.ACTION_REFRESH_RESUMO_DIA) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val requestedId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )

            if (requestedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                ResumoDiaRemoteViewsRenderer.updatePlaceholder(
                    context,
                    appWidgetManager,
                    intArrayOf(requestedId)
                )
            }

            WidgetUpdateWorker.scheduleNow(context)
        }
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
