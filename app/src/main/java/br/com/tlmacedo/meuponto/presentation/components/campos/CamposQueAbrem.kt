package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/**
 * Texto do valor de um campo que abre algo: à direita (data, período, hora, duração) ou à esquerda (seleção).
 * Sem valor mostra a [dica] apagada.
 */
@Composable
private fun ValorDoCampo(texto: String?, dica: String, alinhamento: TextAlign) {
    Text(
        text = texto ?: dica,
        style = MaterialTheme.typography.bodyLarge,
        color = if (texto != null) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        textAlign = alinhamento,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Abre o seletor de hora existente; exibe `08:00` (pt-BR) ou `8:00 AM` (en-US). Campo clicável por inteiro.
 * [horaSugerida]: onde o relógio abre quando o campo está vazio (padrão 00:00). [tituloDoSeletor]: título do relógio
 * (padrão: o rótulo), para dar contexto, como "Entrada — Turno 1".
 */
@Composable
fun CampoHora(
    hora: LocalTime?,
    onHoraChange: (LocalTime) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    horaSugerida: LocalTime = LocalTime.MIDNIGHT,
    tituloDoSeletor: String = rotulo,
    locale: Locale = localeDosCampos(),
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        aoClicar = { aberto = true },
        descricaoDaAcao = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_campo_selecionar_hora), "Select time"),
        acessorio = { IconeDoCampo(IconesApp.Ponto) },
    ) { ValorDoCampo(hora?.let { FormatoCampos.formatarHora(it, locale) }, "--:--", TextAlign.End) }

    if (aberto) {
        TimePickerDialog(
            titulo = tituloDoSeletor,
            horaInicial = hora ?: horaSugerida,
            onConfirm = {
                onHoraChange(it)
                aberto = false
            },
            onDismiss = { aberto = false },
        )
    }
}

/** Abre o seletor de duração existente; exibe `8h 12min`. O valor é em minutos. */
@Composable
fun CampoDuracao(
    minutos: Long?,
    onMinutosChange: (Long) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    maxHoras: Int = 999,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    val total = minutos ?: 0L
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        aoClicar = { aberto = true },
        descricaoDaAcao = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_campo_selecionar_duracao), "Select duration"),
        acessorio = { IconeDoCampo(IconesApp.BancoHoras) },
    ) { ValorDoCampo(minutos?.let(FormatoCampos::formatarDuracao), "0min", TextAlign.End) }

    if (aberto) {
        TimePickerDialog(
            titulo = rotulo,
            horasIniciais = (total / 60L).toInt(),
            minutosIniciais = (total % 60L).toInt(),
            maxHoras = maxHoras,
            onConfirmDuration = { horas, mins ->
                onMinutosChange(horas * 60L + mins)
                aberto = false
            },
            onDismiss = { aberto = false },
        )
    }
}

/**
 * Duração em segundos, editada em minutos e segundos (hora noturna: 52min 30s). Mesma moldura e mesmo diálogo do
 * [CampoDuracao]; o valor é limitado a [minimoSegundos]..[maximoSegundos].
 */
@Composable
fun CampoDuracaoSegundos(
    segundos: Int,
    onSegundosChange: (Int) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    maximoSegundos: Int = 3600,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        aoClicar = { aberto = true },
        descricaoDaAcao = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_campo_selecionar_duracao), "Select duration"),
        acessorio = { IconeDoCampo(IconesApp.BancoHoras) },
    ) { ValorDoCampo(FormatoCampos.formatarMinutosSegundos(segundos), "0min", TextAlign.End) }

    if (aberto) {
        TimePickerDialog(
            titulo = rotulo,
            horasIniciais = segundos / 60,
            minutosIniciais = segundos % 60,
            maxHoras = maximoSegundos / 60,
            emSegundos = true,
            onConfirmDuration = { min, seg ->
                // Sem ajuste silencioso: o valor vai como escolhido e quem chama valida a faixa e mostra [erro].
                onSegundosChange(min * 60 + seg)
                aberto = false
            },
            onDismiss = { aberto = false },
        )
    }
}

/**
 * Abre o calendário padrão; exibe a data no formato do idioma (pt-BR `01/03/2026`, en-US `03-01-2026`).
 * Tocar em qualquer parte do campo, inclusive o rótulo, abre o calendário. [onLimpar] opcional mostra o botão
 * "Limpar" no calendário (data opcional).
 */
@Composable
fun CampoData(
    data: LocalDate?,
    onDataChange: (LocalDate) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    minimo: LocalDate? = null,
    maximo: LocalDate? = null,
    feriados: Set<LocalDate> = emptySet(),
    onLimpar: (() -> Unit)? = null,
    locale: Locale = localeDosCampos(),
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        aoClicar = { aberto = true },
        descricaoDaAcao = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_selecionar_data), "Select date"),
        acessorio = { IconeDoCampo(IconesApp.Calendario) },
    ) { ValorDoCampo(data?.let { FormatoCampos.formatarData(it, locale) }, "--/--/----", TextAlign.End) }

    if (aberto) {
        CalendarioPadrao(
            dataInicial = data,
            onConfirmar = {
                onDataChange(it)
                aberto = false
            },
            onCancelar = { aberto = false },
            minimo = minimo,
            maximo = maximo,
            feriados = feriados,
            onLimpar = onLimpar?.let { limpar ->
                {
                    limpar()
                    aberto = false
                }
            },
            locale = locale,
        )
    }
}

/**
 * Abre o calendário padrão em modo período; exibe `09/03/2026 – 20/03/2026`. [cicloDoBanco] opcional habilita o
 * atalho "Ciclo do banco".
 */
@Composable
fun CampoPeriodo(
    inicio: LocalDate?,
    fim: LocalDate?,
    onPeriodoChange: (inicio: LocalDate, fim: LocalDate) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    minimo: LocalDate? = null,
    maximo: LocalDate? = null,
    feriados: Set<LocalDate> = emptySet(),
    cicloDoBanco: ClosedRange<LocalDate>? = null,
    onLimpar: (() -> Unit)? = null,
    locale: Locale = localeDosCampos(),
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    val texto = if (inicio != null && fim != null) FormatoCampos.formatarPeriodo(inicio, fim, locale) else null
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        aoClicar = { aberto = true },
        descricaoDaAcao = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_campo_selecionar_periodo), "Select period"),
        acessorio = { IconeDoCampo(IconesApp.Calendario) },
    ) { ValorDoCampo(texto, "--/--/---- – --/--/----", TextAlign.End) }

    if (aberto) {
        CalendarioPadraoPeriodo(
            periodoInicial = SelecaoPeriodo(inicio, fim),
            onConfirmar = { i, f ->
                onPeriodoChange(i, f)
                aberto = false
            },
            onCancelar = { aberto = false },
            minimo = minimo,
            maximo = maximo,
            feriados = feriados,
            cicloDoBanco = cicloDoBanco,
            onLimpar = onLimpar?.let { limpar ->
                {
                    limpar()
                    aberto = false
                }
            },
            locale = locale,
        )
    }
}

/**
 * Seleção com lista de opções (menu abaixo do campo); seta para baixo à direita, valor à esquerda.
 * [valorExibido] nulo mostra a [dica].
 */
@Composable
fun <T> CampoSelecao(
    valorExibido: String?,
    opcoes: List<T>,
    rotuloDaOpcao: (T) -> String,
    onSelecionar: (T) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    dica: String = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_campo_selecione), "Select"),
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        CampoSelecao(
            valorExibido = valorExibido,
            onClick = { aberto = true },
            rotulo = rotulo,
            dica = dica,
            ajuda = ajuda,
            erro = erro,
            habilitado = habilitado,
        valorAnterior = valorAnterior,
        )
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEach { opcao ->
                DropdownMenuItem(
                    text = { Text(rotuloDaOpcao(opcao)) },
                    onClick = {
                        aberto = false
                        onSelecionar(opcao)
                    },
                )
            }
        }
    }
}

/** Seleção cuja lista de opções é aberta pela própria tela (folha ou diálogo próprio). */
@Composable
fun CampoSelecao(
    valorExibido: String?,
    onClick: () -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    dica: String = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_campo_selecione), "Select"),
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
) {
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        aoClicar = onClick,
        descricaoDaAcao = textoDoIdioma(localeDosCampos(), stringResource(R.string.comp_campo_abrir_opcoes), "Open options"),
        acessorio = { IconeDoCampo(IconesApp.Expandir) },
    ) { ValorDoCampo(valorExibido, dica, TextAlign.Start) }
}

/** Texto curto por idioma (pt-BR ou en-US) até a tradução completa do C-88. */
internal fun textoDoIdioma(locale: Locale, pt: String, en: String): String = if (FormatoCampos.ehEnUs(locale)) en else pt
