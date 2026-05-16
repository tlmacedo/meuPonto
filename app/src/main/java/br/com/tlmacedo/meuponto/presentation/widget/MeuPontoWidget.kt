// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/MeuPontoWidget.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.Context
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
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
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

private val COLOR_POSITIVE = ColorProvider(Color(0xFF4DB86E))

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
        val KEY_ATUALIZACAO    = stringPreferencesKey("ultima_atualizacao")
    }
}

@Composable
private fun GeralContent(prefs: Preferences, context: Context) {
    val keys = MeuPontoWidget.Keys
    val apelido = prefs[keys.KEY_APELIDO] ?: ""
    val horasHoje = prefs[keys.KEY_HORAS_HOJE] ?: "--h --min"
    val saldoDia = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min"
    val saldoDiaNeg = prefs[keys.KEY_SALDO_DIA_NEG] == "true"
    val saldoTotal = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h 00min"
    val saldoTotalNeg = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true"
    val previsao = prefs[keys.KEY_PREVISAO] ?: "--:--"
    val atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .clickable(actionStartActivity<MainActivity>())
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
                    text = apelido.uppercase().takeIf { it.isNotEmpty() } ?: "MEU PONTO",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onSurfaceVariant
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                RefreshButton(context)
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfoColuna(
                    titulo = "Trab. no dia",
                    valor = horasHoje,
                    isNegativo = false,
                    isNeutral = true,
                    modifier = GlanceModifier.defaultWeight()
                )
                InfoColuna(
                    titulo = "Saldo do dia",
                    valor = saldoDia,
                    isNegativo = saldoDiaNeg,
                    modifier = GlanceModifier.defaultWeight()
                )
                InfoColuna(
                    titulo = "Banco de horas",
                    valor = saldoTotal,
                    isNegativo = saldoTotalNeg,
                    modifier = GlanceModifier.defaultWeight()
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            WidgetFooter(previsao = previsao, atualizacao = atualizacao)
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
        provideContent {
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        .clickable(actionStartActivity<MainActivity>()),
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
            GlanceTheme {
                Widget2x1Content(
                    titulo = "Banco de horas",
                    valor = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h 00min",
                    isNegativo = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true",
                    previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                    atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                    context = context
                )
            }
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
            GlanceTheme {
                Widget2x1Content(
                    titulo = "Saldo do dia",
                    valor = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min",
                    isNegativo = prefs[keys.KEY_SALDO_DIA_NEG] == "true",
                    previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                    atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                    context = context
                )
            }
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
            GlanceTheme {
                Widget2x1Content(
                    titulo = "Trab. no dia",
                    valor = prefs[keys.KEY_HORAS_HOJE] ?: "--h --min",
                    isNegativo = false,
                    isNeutral = true,
                    previsao = prefs[keys.KEY_PREVISAO] ?: "--:--",
                    atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--",
                    context = context
                )
            }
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
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        .clickable(actionStartActivity<MainActivity>())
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
                                    color = GlanceTheme.colors.onSurfaceVariant
                                ),
                                modifier = GlanceModifier.defaultWeight()
                            )
                            RefreshButton(context)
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
                                                color = GlanceTheme.colors.onSurfaceVariant
                                            ),
                                            maxLines = 1
                                        )
                                        Spacer(modifier = GlanceModifier.height(2.dp))
                                        Text(
                                            text = time ?: "--:--",
                                            style = TextStyle(
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GlanceTheme.colors.onSurface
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
                            atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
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

    override val stateDefinition: GlanceStateDefinition<*>
        get() = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val keys = MeuPontoWidget.Keys
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        .clickable(actionStartActivity<MainActivity>())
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
                                    color = GlanceTheme.colors.onSurfaceVariant
                                ),
                                modifier = GlanceModifier.defaultWeight(),
                                maxLines = 1
                            )
                            RefreshButton(context)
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
                                modifier = GlanceModifier.defaultWeight()
                            )
                            InfoColuna(
                                titulo = "Saldo dia",
                                valor = prefs[keys.KEY_SALDO_DIA] ?: "+00h 00min",
                                isNegativo = prefs[keys.KEY_SALDO_DIA_NEG] == "true",
                                modifier = GlanceModifier.defaultWeight()
                            )
                            InfoColuna(
                                titulo = "Banco de horas",
                                valor = prefs[keys.KEY_SALDO_TOTAL] ?: "+00h 00min",
                                isNegativo = prefs[keys.KEY_SALDO_TOTAL_NEG] == "true",
                                modifier = GlanceModifier.defaultWeight()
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
                                modifier = GlanceModifier.defaultWeight()
                            )
                            InfoColuna(
                                titulo = "Saldo mês",
                                valor = prefs[keys.KEY_SALDO_MES] ?: "+00h 00min",
                                isNegativo = prefs[keys.KEY_SALDO_MES_NEG] == "true",
                                modifier = GlanceModifier.defaultWeight()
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
                                                color = GlanceTheme.colors.onSurfaceVariant
                                            ),
                                            maxLines = 1
                                        )
                                        Spacer(modifier = GlanceModifier.height(1.dp))
                                        Text(
                                            text = time ?: "--:--",
                                            style = TextStyle(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GlanceTheme.colors.onSurface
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
                            atualizacao = prefs[keys.KEY_ATUALIZACAO] ?: "--/--/---- --:--"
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

@Composable
private fun Widget2x1Content(
    titulo: String,
    valor: String,
    isNegativo: Boolean,
    isNeutral: Boolean = false,
    previsao: String,
    atualizacao: String,
    context: Context
) {
    val corValor = when {
        isNeutral  -> GlanceTheme.colors.onSurface
        isNegativo -> GlanceTheme.colors.error
        else       -> COLOR_POSITIVE
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .clickable(actionStartActivity<MainActivity>())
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
                        color = GlanceTheme.colors.onSurfaceVariant
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                RefreshButton(context)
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

            WidgetFooter(previsao = previsao, atualizacao = atualizacao)
        }
    }
}

// =============================================================================
// COMPONENTES COMPARTILHADOS
// =============================================================================

@Composable
private fun RefreshButton(context: Context) {
    Box(
        modifier = GlanceModifier
            .clickable {
                WorkManager.getInstance(context).enqueueUniqueWork(
                    WidgetUpdateWorker.WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()
                )
            }
            .padding(4.dp)
    ) {
        Text(
            text = "↻",
            style = TextStyle(
                fontSize = 18.sp,
                color = GlanceTheme.colors.primary
            )
        )
    }
}

@Composable
private fun WidgetFooter(previsao: String, atualizacao: String) {
    Column {
        Text(
            text = "Previsão de saída: $previsao",
            style = TextStyle(
                fontSize = 12.sp,
                color = GlanceTheme.colors.onSurfaceVariant
            )
        )
        Text(
            text = "Atualizado: $atualizacao",
            style = TextStyle(
                fontSize = 11.sp,
                color = GlanceTheme.colors.onSurfaceVariant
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
    modifier: GlanceModifier = GlanceModifier
) {
    val corValor = when {
        isNeutral  -> GlanceTheme.colors.onSurface
        isNegativo -> GlanceTheme.colors.error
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
                color = GlanceTheme.colors.onSurfaceVariant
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
