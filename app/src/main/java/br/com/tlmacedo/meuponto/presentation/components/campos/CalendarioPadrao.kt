package br.com.tlmacedo.meuponto.presentation.components.campos

import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Textos do calendário por idioma. O português vem dos recursos; o inglês segue no código, escolhido pelo [Locale],
 * até o `values-en` do C-88.
 */
internal class TextosCalendario(locale: Locale, private val recursos: Resources) {
    private val en = FormatoCampos.ehEnUs(locale)
    val hoje = if (en) "Today" else recursos.getString(R.string.comp_hoje)
    val esteMes = if (en) "This month" else recursos.getString(R.string.comp_calendario_este_mes)
    val mesPassado = if (en) "Last month" else recursos.getString(R.string.comp_calendario_mes_passado)
    val cicloDoBanco = if (en) "Bank cycle" else recursos.getString(R.string.comp_ciclo_do_banco_3)
    val inicio = if (en) "Start" else recursos.getString(R.string.ciclos_inicio)
    val fim = if (en) "End" else recursos.getString(R.string.ciclos_fim)
    val cancelar = if (en) "Cancel" else recursos.getString(R.string.comp_cancelar)
    val confirmar = if (en) "Confirm" else recursos.getString(R.string.comp_confirmar)
    val limpar = if (en) "Clear" else recursos.getString(R.string.comp_limpar)
    val mesAnterior = if (en) "Previous month" else recursos.getString(R.string.relatorios_mes_anterior)
    val proximoMes = if (en) "Next month" else recursos.getString(R.string.relatorios_proximo_mes)
    fun dias(n: Int) = if (en) {
        if (n == 1) "1 day" else "$n days"
    } else {
        recursos.getQuantityString(R.plurals.comp_calendario_dias, formaPlural(n), n)
    }
}

/**
 * Calendário padrão para escolher UMA data (o mesmo em todo campo de data). Abre no dia já escolhido (ou hoje).
 * [feriados] (opcional) ficam sublinhados; [minimo]/[maximo] desabilitam os dias fora do limite; [onLimpar]
 * (opcional) mostra o botão "Limpar" para datas opcionais.
 */
@Composable
fun CalendarioPadrao(
    dataInicial: LocalDate?,
    onConfirmar: (LocalDate) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier,
    minimo: LocalDate? = null,
    maximo: LocalDate? = null,
    feriados: Set<LocalDate> = emptySet(),
    onLimpar: (() -> Unit)? = null,
    hoje: LocalDate = LocalDate.now(),
    locale: Locale = localeDosCampos(),
) {
    Dialog(onDismissRequest = onCancelar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CalendarioConteudo(
            modoPeriodo = false,
            selecaoInicial = SelecaoPeriodo(inicio = dataInicial),
            minimo = minimo,
            maximo = maximo,
            feriados = feriados,
            cicloDoBanco = null,
            hoje = hoje,
            locale = locale,
            onConfirmar = { it.inicio?.let(onConfirmar) },
            onCancelar = onCancelar,
            onLimpar = onLimpar,
            modifier = modifier,
        )
    }
}

/**
 * Calendário padrão em modo período: 1º toque marca o início, 2º o fim (antes do início, os dois trocam), 3º
 * recomeça. [cicloDoBanco] (opcional) habilita o atalho "Ciclo do banco".
 */
@Composable
fun CalendarioPadraoPeriodo(
    periodoInicial: SelecaoPeriodo,
    onConfirmar: (inicio: LocalDate, fim: LocalDate) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier,
    minimo: LocalDate? = null,
    maximo: LocalDate? = null,
    feriados: Set<LocalDate> = emptySet(),
    cicloDoBanco: ClosedRange<LocalDate>? = null,
    hoje: LocalDate = LocalDate.now(),
    onLimpar: (() -> Unit)? = null,
    locale: Locale = localeDosCampos(),
) {
    Dialog(onDismissRequest = onCancelar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CalendarioConteudo(
            modoPeriodo = true,
            selecaoInicial = periodoInicial,
            minimo = minimo,
            maximo = maximo,
            feriados = feriados,
            cicloDoBanco = cicloDoBanco,
            hoje = hoje,
            locale = locale,
            onConfirmar = { s ->
                val i = s.inicio
                val f = s.fim
                if (i != null && f != null) onConfirmar(i, f)
            },
            onCancelar = onCancelar,
            onLimpar = onLimpar,
            modifier = modifier,
        )
    }
}

/** Conteúdo da folha (fora do `Dialog`, para as capturas de tela). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarioConteudo(
    modoPeriodo: Boolean,
    selecaoInicial: SelecaoPeriodo,
    minimo: LocalDate?,
    maximo: LocalDate?,
    feriados: Set<LocalDate>,
    cicloDoBanco: ClosedRange<LocalDate>?,
    hoje: LocalDate,
    locale: Locale,
    onConfirmar: (SelecaoPeriodo) -> Unit,
    onCancelar: () -> Unit,
    onLimpar: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val recursos = LocalContext.current.resources
    val textos = remember(locale, recursos) { TextosCalendario(locale, recursos) }
    // rememberSaveable: girar o aparelho não fecha nem perde a escolha em andamento.
    var selecao by rememberSaveable(stateSaver = SelecaoPeriodoSaver) { mutableStateOf(selecaoInicial) }
    var mes by rememberSaveable(stateSaver = YearMonthSaver) { mutableStateOf(YearMonth.from(selecaoInicial.inicio ?: hoje)) }

    fun escolher(nova: SelecaoPeriodo) {
        selecao = nova
        nova.inicio?.let { mes = YearMonth.from(it) }
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.padding(16.dp).widthIn(max = 420.dp),
    ) {
        // Dentro do calendário a fonte para de crescer em 1,3× (proposta aprovada em 2026-12-19): com 2.0× os dias
        // ficavam colados e o "Confirmar" quebrava. O resto do app segue a fonte do sistema.
        val densidade = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(densidade.density, minOf(densidade.fontScale, LIMITE_FONTE_CALENDARIO)),
        ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { mes = mes.minusMonths(1) }) {
                    Icon(IconesApp.Anterior, contentDescription = textos.mesAnterior, modifier = Modifier.padding(2.dp))
                }
                Text(
                    text = tituloDoMes(mes, locale),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { mes = mes.plusMonths(1) }) {
                    Icon(IconesApp.Avancar, contentDescription = textos.proximoMes, modifier = Modifier.padding(2.dp))
                }
            }

            // Atalho só fica ativo se a(s) data(s) dele estiverem dentro de [minimo, maximo] (mesma regra da grade).
            fun permitido(d: LocalDate) = (minimo == null || !d.isBefore(minimo)) && (maximo == null || !d.isAfter(maximo))
            fun permitido(p: SelecaoPeriodo) = listOfNotNull(p.inicio, p.fim).all(::permitido)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                if (modoPeriodo) {
                    val esteMes = SelecaoPeriodo(YearMonth.from(hoje).atDay(1), YearMonth.from(hoje).atEndOfMonth())
                    val passado = YearMonth.from(hoje).minusMonths(1)
                    val mesPassado = SelecaoPeriodo(passado.atDay(1), passado.atEndOfMonth())
                    AtalhoChip(textos.esteMes, selecao == esteMes, permitido(esteMes)) { escolher(esteMes) }
                    AtalhoChip(textos.mesPassado, selecao == mesPassado, permitido(mesPassado)) { escolher(mesPassado) }
                    cicloDoBanco?.let { ciclo ->
                        val sel = SelecaoPeriodo(ciclo.start, ciclo.endInclusive)
                        AtalhoChip(textos.cicloDoBanco, selecao == sel, permitido(sel)) { escolher(sel) }
                    }
                } else {
                    // Só "Hoje" (decisão do dono, 2026-12-19): "Ontem" e "Início do mês" saíram por não serem necessários.
                    AtalhoChip(textos.hoje, selecao.inicio == hoje, permitido(hoje)) { escolher(SelecaoPeriodo(hoje)) }
                }
            }

            if (modoPeriodo) ResumoDoPeriodo(selecao, textos, locale)

            CabecalhoDiasDaSemana(locale)
            GradeDoMes(
                mes = mes,
                selecao = selecao,
                modoPeriodo = modoPeriodo,
                hoje = hoje,
                minimo = minimo,
                maximo = maximo,
                feriados = feriados,
                locale = locale,
                onDia = { data ->
                    if (modoPeriodo) {
                        selecao = selecao.tocar(data)
                    } else {
                        selecao = SelecaoPeriodo(inicio = data)
                    }
                    // Tocar num dia de fora do mês leva a grade para o mês dele.
                    mes = YearMonth.from(data)
                },
            )

            // Rodapé separado da grade por uma linha; Confirmar é o botão cheio (ação principal), numa linha só.
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) {
                if (onLimpar != null) {
                    TextButton(onClick = onLimpar) { Text(textos.limpar) }
                    Spacer(modifier = Modifier.weight(1f))
                }
                TextButton(onClick = onCancelar) {
                    Text(textos.cancelar, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = { onConfirmar(selecao) },
                    enabled = (if (modoPeriodo) selecao.completo else selecao.inicio != null) && permitido(selecao),
                ) { Text(textos.confirmar, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
            }
        }
        }
    }
}

/** Teto da escala de fonte dentro do calendário. */
private const val LIMITE_FONTE_CALENDARIO = 1.3f

@Composable
private fun AtalhoChip(rotulo: String, selecionado: Boolean, habilitado: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selecionado, onClick = onClick, enabled = habilitado, label = { Text(rotulo, maxLines = 1) })
}

/**
 * Grupo "Início | Fim · N dias" do modo período: fundo próprio, divisória entre as datas e a contagem em destaque.
 * Em fonte grande a contagem desce para a linha de baixo (FlowRow), sem cortar texto.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResumoDoPeriodo(selecao: SelecaoPeriodo, textos: TextosCalendario, locale: Locale) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            DataDoResumo(textos.inicio, selecao.inicio, locale)
            Box(
                Modifier
                    .width(1.dp)
                    .height(32.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            DataDoResumo(textos.fim, selecao.fim, locale)
            selecao.totalDias?.let {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        textos.dias(it),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DataDoResumo(rotulo: String, data: LocalDate?, locale: Locale) {
    Column {
        Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            data?.let { FormatoCampos.formatarData(it, locale) } ?: "—",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** `Março de 2026` (pt-BR) ou `March 2026` (en-US). */
internal fun tituloDoMes(mes: YearMonth, locale: Locale): String {
    val idioma = FormatoCampos.idiomaEfetivo(locale)
    val nome = mes.month.getDisplayName(TextStyle.FULL_STANDALONE, idioma)
        .replaceFirstChar { it.titlecase(idioma) }
    return if (FormatoCampos.ehEnUs(locale)) "$nome ${mes.year}" else "$nome de ${mes.year}"
}

/** Guarda a seleção como dias desde 1970 (vazio = [Long.MIN_VALUE], que não é data válida), para a rotação. */
private val SelecaoPeriodoSaver = Saver<SelecaoPeriodo, List<Long>>(
    save = { listOf(it.inicio?.toEpochDay() ?: Long.MIN_VALUE, it.fim?.toEpochDay() ?: Long.MIN_VALUE) },
    restore = { (i, f) ->
        fun data(d: Long) = d.takeIf { it != Long.MIN_VALUE }?.let(LocalDate::ofEpochDay)
        SelecaoPeriodo(data(i), data(f))
    },
)

private val YearMonthSaver = Saver<YearMonth, String>(save = { it.toString() }, restore = { YearMonth.parse(it) })
