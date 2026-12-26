// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/LinhaDoTempo.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Peças da linha do tempo do dia (PR 5 do redesenho da Home): uma linha por batida, marcador pequeno
 * contornado e, entre as batidas, uma linha fina com a duração do turno ou do intervalo.
 *
 * O fio vertical é desenhado por cada peça no eixo da coluna do marcador, para continuar certo com
 * qualquer tamanho de fonte (a altura de cada linha muda; o centro do marcador acompanha).
 */

/** Largura da coluna do marcador; o eixo do fio passa no meio dela. */
private val ColunaMarcador = 34.dp
private val EspacoAposMarcador = 10.dp
private val AlturaMinimaBatida = 52.dp
private val AlturaMinimaLigacao = 34.dp
private val TamanhoMarcador = 30.dp

/** O fio passa um pouco da borda para encostar na peça vizinha, mesmo com o espaço entre os itens da lista. */
private val SobraDoFio = 8.dp

/** Recuo do texto das ligações: alinha com o horário da batida. */
internal val RecuoDoTexto = ColunaMarcador + EspacoAposMarcador

/** Alvo de toque dos indicadores (largura reduzida para caberem câmera, pino, balão e editado). */
private val AlvoIndicadorLargura = 40.dp
private val AlvoIndicadorAltura = 48.dp

/** Cor do fio já composta sobre o fundo, para os encontros entre peças não ficarem mais escuros. */
@Composable
private fun corDoFio(): Color =
    acentoSecundario().copy(alpha = 0.46f).compositeOver(MaterialTheme.colorScheme.background)

/** Fio de uma linha de ligação ou de um complemento: de ponta a ponta. */
private fun Modifier.fioInteiro(cor: Color, comSobraNoTopo: Boolean = true, ateOFim: Boolean = true): Modifier =
    drawBehind {
        val x = ColunaMarcador.toPx() / 2
        val sobra = SobraDoFio.toPx()
        val inicio = if (comSobraNoTopo) -sobra else 0f
        val fim = if (ateOFim) size.height + sobra else size.height / 2
        drawLine(cor, Offset(x, inicio), Offset(x, fim), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }

/** Fio da linha da batida: sobe até o centro do marcador se há batida antes, desce dele se há depois. */
private fun Modifier.fioDaBatida(cor: Color, temAnterior: Boolean, temProximo: Boolean, temComplemento: Boolean): Modifier =
    drawBehind {
        val x = ColunaMarcador.toPx() / 2
        val centro = size.height / 2
        val sobra = SobraDoFio.toPx()
        val largura = 2.dp.toPx()
        if (temAnterior) {
            drawLine(cor, Offset(x, -sobra), Offset(x, centro), strokeWidth = largura, cap = StrokeCap.Round)
        }
        if (temProximo) {
            val fim = if (temComplemento) size.height else size.height + sobra
            drawLine(cor, Offset(x, centro), Offset(x, fim), strokeWidth = largura, cap = StrokeCap.Round)
        }
    }

/** Marcador pequeno e contornado; tracejado quando o horário ainda é previsão. */
@Composable
internal fun MarcadorDaBatida(cor: Color, icone: ImageVector?, previsto: Boolean = false) {
    val fundo = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .size(TamanhoMarcador)
            .background(fundo, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(TamanhoMarcador)) {
            val traco = 2.dp.toPx()
            drawCircle(
                color = cor,
                radius = (size.minDimension - traco) / 2,
                style = Stroke(
                    width = traco,
                    pathEffect = if (previsto) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null
                )
            )
        }
        if (icone != null) {
            Icon(imageVector = icone, contentDescription = null, tint = cor, modifier = Modifier.size(15.dp))
        }
    }
}

/**
 * Linha de ligação entre duas batidas (duração do turno, intervalo, contador em andamento).
 * [ultima]: é a última peça da lista; o fio termina nela em vez de seguir para baixo.
 */
@Composable
internal fun LinhaDeLigacao(
    modifier: Modifier = Modifier,
    ultima: Boolean = false,
    conteudo: @Composable RowScope.() -> Unit
) {
    val fio = corDoFio()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AlturaMinimaLigacao)
            .fioInteiro(fio, ateOFim = !ultima)
            .padding(start = RecuoDoTexto),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = conteudo
    )
}

/**
 * Linha de uma batida (entrada ou saída): marcador, horário, tipo e menu ⋮.
 * O NSR (quando habilitado) vai numa linha abaixo; os indicadores ficam à direita do horário.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinhaDaBatida(
    ponto: Ponto,
    tipo: TipoRegistroTimeline,
    horaReal: String,
    horaConsiderada: String?,
    nsr: String?,
    temAnterior: Boolean,
    temProximo: Boolean,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit
) {
    val fio = corDoFio()
    var menuAberto by remember { mutableStateOf(false) }
    var observacaoAberta by remember { mutableStateOf(false) }
    val temComplemento = !nsr.isNullOrBlank()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AlturaMinimaBatida)
            .fioDaBatida(fio, temAnterior, temProximo, temComplemento),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(ColunaMarcador), contentAlignment = Alignment.Center) {
            MarcadorDaBatida(cor = tipo.color, icone = tipo.icon)
        }
        Spacer(modifier = Modifier.width(EspacoAposMarcador))

        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            HoraRegistroLinha(
                horaReal = horaReal,
                horaConsiderada = horaConsiderada,
                ocr = ponto.horaAutoFilled,
                corDestaque = tipo.color
            )
            Text(
                text = stringResource(tipo.label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tipo.color,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }

        IndicadoresDaBatida(
            ponto = ponto,
            onVerFoto = { onVerFoto(ponto) },
            onVerLocalizacao = { onVerLocalizacao(ponto) },
            onVerObservacao = { observacaoAberta = true }
        )

        Box {
            IconButton(onClick = { menuAberto = true }) {
                Icon(
                    imageVector = IconesApp.MaisAcoes,
                    contentDescription = stringResource(R.string.comp_opcoes_do_ponto),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MenuDaBatida(
                aberto = menuAberto,
                ponto = ponto,
                onFechar = { menuAberto = false },
                onEditar = onEditar,
                onExcluir = onExcluir,
                onVerFoto = onVerFoto,
                onVerLocalizacao = onVerLocalizacao,
                onVerObservacao = { observacaoAberta = true }
            )
        }
    }

    if (temComplemento) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Sem batida depois, o fio termina no marcador: o complemento não leva fio (evita um pedaço solto).
                .then(if (temProximo) Modifier.fioInteiro(fio, comSobraNoTopo = false) else Modifier)
                .padding(start = RecuoDoTexto, bottom = 4.dp)
        ) {
            NsrLinha(nsr = nsr.orEmpty(), ocr = ponto.nsrAutoFilled)
        }
    }

    if (observacaoAberta) {
        DialogoObservacao(texto = ponto.observacao.orEmpty(), onFechar = { observacaoAberta = false })
    }
}

/** Linha de uma batida ainda prevista (marcador tracejado, sem menu nem indicadores). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinhaDaBatidaPrevista(
    titulo: String,
    hora: String?,
    temAnterior: Boolean,
    temProximo: Boolean
) {
    val fio = corDoFio()
    val apagado = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AlturaMinimaBatida)
            .fioDaBatida(fio, temAnterior, temProximo, temComplemento = false),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(ColunaMarcador), contentAlignment = Alignment.Center) {
            MarcadorDaBatida(cor = apagado, icone = null, previsto = true)
        }
        Spacer(modifier = Modifier.width(EspacoAposMarcador))
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = hora ?: "--:--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = apagado,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = apagado,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }
}

/** Câmera, pino, balão de observação e "editado", só os que existirem. */
@Composable
internal fun IndicadoresDaBatida(
    ponto: Ponto,
    onVerFoto: () -> Unit,
    onVerLocalizacao: () -> Unit,
    onVerObservacao: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (ponto.temFotoComprovante) {
            Indicador(IconesApp.Camera, stringResource(R.string.comp_ver_comprovante_do_ponto), acentoSecundario(), onVerFoto)
        }
        if (ponto.temLocalizacao) {
            Indicador(IconesApp.Local, stringResource(R.string.comp_ver_localizacao_do_ponto), MaterialTheme.colorScheme.tertiary, onVerLocalizacao)
        }
        if (ponto.temObservacao) {
            Indicador(IconesApp.Observacao, stringResource(R.string.comp_ver_observacao_do_ponto), MaterialTheme.colorScheme.onSurfaceVariant, onVerObservacao)
        }
        if (ponto.isEditadoManualmente) {
            Indicador(IconesApp.Editar, stringResource(R.string.comp_registro_editado_manualmente), MaterialTheme.colorScheme.secondary, null)
        }
    }
}

@Composable
private fun Indicador(icone: ImageVector, descricao: String, cor: Color, aoTocar: (() -> Unit)?) {
    Box(
        modifier = Modifier
            .size(width = AlvoIndicadorLargura, height = AlvoIndicadorAltura)
            .then(if (aoTocar != null) Modifier.clickable(onClick = aoTocar, role = Role.Button) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icone, contentDescription = descricao, tint = cor, modifier = Modifier.size(20.dp))
    }
}

/** Menu ⋮: Editar, Excluir e, só quando existem, Ver comprovante, Ver localização e Ver observação. */
@Composable
internal fun MenuDaBatida(
    aberto: Boolean,
    ponto: Ponto,
    onFechar: () -> Unit,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    onVerObservacao: () -> Unit
) {
    DropdownMenu(expanded = aberto, onDismissRequest = onFechar) {
        ItemDoMenu(stringResource(R.string.comp_editar_2), IconesApp.Editar) { onFechar(); onEditar(ponto) }
        ItemDoMenu(stringResource(R.string.comp_excluir_2), IconesApp.Lixeira) { onFechar(); onExcluir(ponto) }
        if (ponto.temFotoComprovante) {
            ItemDoMenu(stringResource(R.string.comp_ver_comprovante), IconesApp.Imagem) { onFechar(); onVerFoto(ponto) }
        }
        if (ponto.temLocalizacao) {
            ItemDoMenu(stringResource(R.string.comp_ver_localizacao), IconesApp.Local) { onFechar(); onVerLocalizacao(ponto) }
        }
        if (ponto.temObservacao) {
            ItemDoMenu(stringResource(R.string.comp_ver_observacao), IconesApp.Observacao) { onFechar(); onVerObservacao() }
        }
    }
}

@Composable
private fun ItemDoMenu(texto: String, icone: ImageVector, aoTocar: () -> Unit) {
    DropdownMenuItem(
        text = { Text(texto) },
        leadingIcon = { Icon(icone, contentDescription = null) },
        onClick = aoTocar
    )
}

/** O texto da observação deixa de aparecer solto na lista: ele abre aqui. */
@Composable
internal fun DialogoObservacao(texto: String, onFechar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(stringResource(R.string.comp_observacao)) },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.comp_fechar)) } }
    )
}
