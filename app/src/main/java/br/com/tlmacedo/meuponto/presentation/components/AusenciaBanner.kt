// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/AusenciaBanner.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.TextosDocumentosFerias
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.MetadataFerias
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.presentation.mapper.toTipoAusenciaCor
import br.com.tlmacedo.meuponto.presentation.model.TipoAusenciaCor
import br.com.tlmacedo.meuponto.presentation.theme.DarkBlueBg
import br.com.tlmacedo.meuponto.presentation.theme.DarkBlueContent
import br.com.tlmacedo.meuponto.presentation.theme.DarkGreenBg
import br.com.tlmacedo.meuponto.presentation.theme.DarkGreenContent
import br.com.tlmacedo.meuponto.presentation.theme.DarkRedBg
import br.com.tlmacedo.meuponto.presentation.theme.DarkRedContent
import br.com.tlmacedo.meuponto.presentation.theme.Error
import br.com.tlmacedo.meuponto.presentation.theme.ErrorLight
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.InfoLight
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.SidiaDarkGreen
import br.com.tlmacedo.meuponto.presentation.theme.SidiaSoftGreen
import br.com.tlmacedo.meuponto.util.helper.dateFormatterCompleto
import br.com.tlmacedo.meuponto.util.helper.formatarAquisitivoFerias
import br.com.tlmacedo.meuponto.util.helper.formatarComoDuracaoCurta
import br.com.tlmacedo.meuponto.util.helper.formatarGozoFerias
import br.com.tlmacedo.meuponto.util.helper.horaFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun AusenciaBanner(
    ausencia: Ausencia,
    metadataFerias: MetadataFerias? = null,
    minutosAlemJornada: Int = 0,
    verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase? = null,
    ausenciaRepository: AusenciaRepository? = null,
    modifier: Modifier = Modifier,
    onVerAnexo: (() -> Unit)? = null,
    onEditarImagem: (() -> Unit)? = null,
    onAdicionarImagemCamera: (() -> Unit)? = null,
    onAdicionarImagemGaleria: (() -> Unit)? = null,
    onRemoverImagem: (() -> Unit)? = null,
    onExcluir: (() -> Unit)? = null,
    onEditar: (() -> Unit)? = null,
    /** Quantidade de documentos anexados (só usada para Férias). */
    quantidadeDocumentos: Int = 0,
    /** Abre a janela de documentos. Só aparece o ícone (e só em Férias) quando não é nulo. */
    onAbrirDocumentos: (() -> Unit)? = null
) {
    val theme = LocalAppThemeController.current
    val systemInDark = isSystemInDarkTheme()
    val isDark = theme.themeKey == "dark" || theme.themeKey == "dark_premium" ||
            theme.themeKey == "darkula" ||
            (theme.themeKey == "system" && systemInDark)
    val backgroundColor = ausencia.tipo.getBackgroundColor(isDark)
    val contentColor = ausencia.tipo.getContentColor(isDark)

    val isDeclaracao = ausencia.tipo == TipoAusencia.Declaracao
    val isAbono = ausencia.tipo == TipoAusencia.Abono
    val isParcialComAbono = isDeclaracao || isAbono
    val possuiImagem = !ausencia.imagemUri.isNullOrBlank()

    val titulo = when {
        isDeclaracao -> "Declaração"
        isAbono -> "Abono"
        else -> ausencia.tipo.descricao
    }

    val subtituloPrincipal = when {
        isParcialComAbono -> {
            val periodo = (ausencia.duracaoDeclaracaoMinutos ?: 0).formatarComoDuracaoCurta()
            val abonado = (ausencia.duracaoAbonoMinutos ?: 0).formatarComoDuracaoCurta()
            val prefixo = if (isAbono) "Período" else "Declarado"
            "$prefixo $periodo • Abonado $abonado"
        }

        else -> null
    }

    val motivoResumoColapsado = ausencia.observacao
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    when {
        possuiImagem -> "Comprovante anexado"
        isDeclaracao -> "Comprovante obrigatório pendente"
        else -> "Sem comprovante"
    }

    // Cálculo assíncrono do dia de retorno
    val deveMostrarRetorno = !isParcialComAbono

    val dataRetornoState =
        if (
            deveMostrarRetorno &&
            verificarDiaEspecialUseCase != null &&
            ausenciaRepository != null
        ) {
            produceState<LocalDate?>(initialValue = null, ausencia.dataFim) {
                value = withContext(Dispatchers.IO) {
                    var dataCandidata = ausencia.dataFim.plusDays(1)
                    var encontrado = false

                    for (i in 0..30) {
                        val diaEspecial = verificarDiaEspecialUseCase(
                            data = dataCandidata,
                            empregoId = ausencia.empregoId
                        )

                        val temAusencia = ausenciaRepository.existeAusenciaEmData(
                            empregoId = ausencia.empregoId,
                            data = dataCandidata
                        )

                        if (diaEspecial.isDiaUtil && !temAusencia) {
                            encontrado = true
                            break
                        }

                        dataCandidata = dataCandidata.plusDays(1)
                    }

                    if (encontrado) dataCandidata else null
                }
            }
        } else {
            null
        }

    val textoTipo = buildString {
        append(titulo)

        if (deveMostrarRetorno) {
            dataRetornoState?.value?.let { retorno ->
                append(" • retorno ")
                append(retorno.format(dateFormatterCompleto))
            }
        }
    }

    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Header com ícone, tipo, subtítulo e toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = contentColor.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = ausencia.tipo.getIcon(),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = textoTipo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val subtituloText = when {
                        isParcialComAbono -> subtituloPrincipal
                            ?: "Ausência parcial com abono de jornada"

                        else -> stringResource(
                            R.string.banner_ausencia_hoje,
                            ausencia.tipo.descricao
                        )
                    }
                    Text(
                        text = subtituloText,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!isExpanded && motivoResumoColapsado != null) {
                        Text(
                            text = motivoResumoColapsado,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (ausencia.tipo == TipoAusencia.Ferias && onAbrirDocumentos != null) {
                    BotaoDocumentosFerias(
                        quantidade = quantidadeDocumentos,
                        contentColor = contentColor,
                        onClick = onAbrirDocumentos
                    )
                }

                // Expand/Collapse
                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Recolher" else "Expandir",
                        tint = contentColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                AusenciaBannerMenuActions(
                    rotuloAcao = rotuloAcaoAusencia(ausencia.tipo),
                    possuiImagem = possuiImagem,
                    contentColor = contentColor,
                    onVerAnexo = onVerAnexo,
                    onEditarImagem = onEditarImagem,
                    onAdicionarImagemCamera = onAdicionarImagemCamera,
                    onAdicionarImagemGaleria = onAdicionarImagemGaleria,
                    onRemoverImagem = onRemoverImagem,
                    onExcluir = onExcluir,
                    onEditar = onEditar,
                    textoConfirmacaoExclusao = if (ausencia.tipo == TipoAusencia.Ferias) {
                        TextosDocumentosFerias.confirmacaoExcluirFerias(quantidadeDocumentos)
                    } else {
                        null
                    }
                )
            }

            // Conteúdo colapsável
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))

                    when (ausencia.tipo) {
                        TipoAusencia.Ferias -> FeriasContent(
                            ausencia = ausencia,
                            metadata = metadataFerias,
                            contentColor = contentColor
                        )

                        TipoAusencia.Declaracao,
                        TipoAusencia.Abono -> DeclaracaoContent(
                            ausencia = ausencia,
                            contentColor = contentColor,
                            possuiImagem = possuiImagem,
                            minutosAlemJornada = minutosAlemJornada
                        )

                        else -> DefaultAusenciaContent(
                            ausencia = ausencia,
                            contentColor = contentColor
                        )
                    }
                }
            }
        }
    }
}


/** Ícone de documentos no cartão da férias, com a quantidade de arquivos (alvo de toque de 48dp). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BotaoDocumentosFerias(
    quantidade: Int,
    contentColor: Color,
    onClick: () -> Unit
) {
    val descricao = when (quantidade) {
        0 -> "Documentos das férias, nenhum documento"
        1 -> "Documentos das férias, 1 documento"
        else -> "Documentos das férias, $quantidade documentos"
    }
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        BadgedBox(
            badge = {
                if (quantidade > 0) {
                    // A descrição do botão já diz a quantidade; o número só é visual.
                    Badge(modifier = Modifier.semantics { invisibleToUser() }) { Text(quantidade.toString()) }
                }
            }
        ) {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = descricao,
                tint = contentColor
            )
        }
    }
}

private fun rotuloAcaoAusencia(tipo: TipoAusencia): String =
    tipo.descricao.lowercase()

@Composable
private fun AusenciaBannerMenuActions(
    rotuloAcao: String,
    possuiImagem: Boolean,
    contentColor: Color,
    onVerAnexo: (() -> Unit)?,
    onEditarImagem: (() -> Unit)?,
    onAdicionarImagemCamera: (() -> Unit)?,
    onAdicionarImagemGaleria: (() -> Unit)?,
    onRemoverImagem: (() -> Unit)?,
    onExcluir: (() -> Unit)?,
    onEditar: (() -> Unit)?,
    textoConfirmacaoExclusao: String? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }

    if (confirmarExclusao) {
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = {
                Text(
                    text = "Excluir $rotuloAcao?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    textoConfirmacaoExclusao
                        ?: "Este registro de $rotuloAcao será removido e os valores do dia serão recalculados."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarExclusao = false
                        onExcluir?.invoke()
                    }
                ) {
                    Text(
                        text = "Excluir",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExclusao = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    IconButton(
        onClick = { menuExpanded = true },
        modifier = Modifier.size(32.dp)
    ) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = "Opções de $rotuloAcao",
            tint = contentColor.copy(alpha = 0.78f),
            modifier = Modifier.size(20.dp)
        )
    }

    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false }
    ) {
        if (possuiImagem) {
            onVerAnexo?.let { action ->
                DropdownMenuItem(
                    text = { Text("Ver imagem") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }

            onRemoverImagem?.let { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Remover imagem",
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.RemoveCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
        } else {
            val adicionarImagem = onAdicionarImagemGaleria ?: onAdicionarImagemCamera

            adicionarImagem?.let { action ->
                DropdownMenuItem(
                    text = { Text("Adicionar imagem") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
        }

        onEditar?.let { action ->
            DropdownMenuItem(
                text = { Text("Editar $rotuloAcao") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null
                    )
                },
                onClick = {
                    menuExpanded = false
                    action()
                }
            )
        }

        onExcluir?.let {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Excluir $rotuloAcao",
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    menuExpanded = false
                    confirmarExclusao = true
                }
            )
        }
    }
}

/**
 * Conteúdo específico para Férias - exibe detalhes do período e saldo.
 */
@Composable
private fun FeriasContent(
    ausencia: Ausencia,
    metadata: MetadataFerias?,
    contentColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Linha 1: Período de Gozo Completo
        Text(
            text = formatarGozoFerias(ausencia.dataInicio, ausencia.dataFim),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = contentColor
        )

        // Linha 2: Período Aquisitivo e Sequência
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Chip: Período Aquisitivo
            formatarAquisitivoFerias(
                ausencia.dataInicioPeriodoAquisitivo,
                ausencia.dataFimPeriodoAquisitivo
            )?.let { periodo ->
                InfoChip(
                    text = stringResource(R.string.ausencia_periodo_aquisitivo) + ": $periodo",
                    icon = Icons.Default.Schedule,
                    contentColor = contentColor
                )
            }

            // Chip: Sequência (ex: 1º período)
            metadata?.let {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = contentColor.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = stringResource(
                            R.string.ausencia_sequencia_ferias,
                            it.sequenciaPeriodo
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Nova Grade de Informações de Saldo
        metadata?.let { m ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Primeira linha: Marcados e Aproveitados
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SaldoItem(
                        label = stringResource(R.string.ausencia_ferias_saldo_marcados),
                        valor = "${m.diasMarcados}/${m.diasGanhos} d",
                        contentColor = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                    SaldoItem(
                        label = stringResource(R.string.ausencia_ferias_saldo_aproveitados),
                        valor = "${m.diasAproveitados} d",
                        contentColor = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Segunda linha: Restantes para Marcar e Aproveitar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SaldoItem(
                        label = stringResource(R.string.ausencia_ferias_saldo_restante_marcar),
                        valor = "${m.diasRestantesParaMarcar} d",
                        contentColor = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                    SaldoItem(
                        label = stringResource(R.string.ausencia_ferias_saldo_restante_aproveitar),
                        valor = "${m.diasRestantesParaAproveitar} d",
                        contentColor = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SaldoItem(
    label: String,
    valor: String,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = contentColor.copy(alpha = 0.05f),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.7f),
            )
            Text(
                text = valor,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

/**
 * Conteúdo específico para Declaração - layout compacto com todas as informações.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeclaracaoContent(
    ausencia: Ausencia,
    contentColor: Color,
    possuiImagem: Boolean,
    minutosAlemJornada: Int = 0
) {
    val inicio = ausencia.horaInicio
    val fim = ausencia.horaFimDeclaracao

    val tempoDeclarado = ausencia.duracaoDeclaracaoMinutos ?: 0
    val tempoAbonado = ausencia.duracaoAbonoMinutos ?: 0

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (inicio != null) {
                InfoChip(
                    icon = Icons.Default.Schedule,
                    text = if (fim != null) {
                        "${inicio.format(horaFormatter)} - ${fim.format(horaFormatter)}"
                    } else {
                        inicio.format(horaFormatter)
                    },
                    contentColor = contentColor
                )
            }

            if (tempoDeclarado > 0) {
                val labelPeriodo =
                    if (ausencia.tipo == TipoAusencia.Abono) "Período" else "Declarado"
                InfoChip(
                    icon = Icons.Default.Timer,
                    text = "$labelPeriodo ${tempoDeclarado.formatarComoDuracaoCurta()}",
                    contentColor = contentColor
                )
            }

            if (tempoAbonado > 0) {
                DestaqueChip(
                    icon = Icons.Default.AccessTime,
                    text = "Abonado ${tempoAbonado.formatarComoDuracaoCurta()}",
                    contentColor = contentColor
                )
            }

            if (minutosAlemJornada > 0) {
                DestaqueChip(
                    icon = Icons.Default.TrendingUp,
                    text = "+${minutosAlemJornada.formatarComoDuracaoCurta()} Além da jornada",
                    contentColor = contentColor
                )
            }
        }

        ausencia.observacao
            ?.takeIf { it.isNotBlank() }
            ?.let { observacao ->
                Text(
                    text = observacao,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (possuiImagem) {
                contentColor.copy(alpha = 0.12f)
            } else {
                Error.copy(alpha = 0.10f)
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (possuiImagem) {
                        Icons.Outlined.CheckCircle
                    } else {
                        Icons.Outlined.Cancel
                    },
                    contentDescription = null,
                    tint = if (possuiImagem) contentColor else Error,
                    modifier = Modifier.size(13.dp)
                )

                Text(
                    text = if (possuiImagem) {
                        "Comprovante anexado"
                    } else {
                        "Comprovante obrigatório pendente"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (possuiImagem) contentColor else Error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DestaqueChip(
    text: String,
    icon: ImageVector,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = contentColor.copy(alpha = 0.20f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AusenciaBannerActions(
    possuiImagem: Boolean,
    contentColor: Color,
    onVerAnexo: (() -> Unit)?,
    onEditarImagem: (() -> Unit)?,
    onAdicionarImagemCamera: (() -> Unit)?,
    onAdicionarImagemGaleria: (() -> Unit)?,
    onRemoverImagem: (() -> Unit)?,
    onExcluir: (() -> Unit)?,
    onEditar: (() -> Unit)?
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (possuiImagem) {
            IconButton(
                onClick = { onVerAnexo?.invoke() },
                enabled = onVerAnexo != null,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "Ver comprovante",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            onEditarImagem?.let { onEdit ->
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar comprovante",
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = { onRemoverImagem?.invoke() },
                enabled = onRemoverImagem != null,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RemoveCircleOutline,
                    contentDescription = "Remover comprovante",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            IconButton(
                onClick = { onAdicionarImagemCamera?.invoke() },
                enabled = onAdicionarImagemCamera != null,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Adicionar pela câmera",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = { onAdicionarImagemGaleria?.invoke() },
                enabled = onAdicionarImagemGaleria != null,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Adicionar da galeria",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        IconButton(
            onClick = { onEditar?.invoke() },
            enabled = onEditar != null,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = "Editar ausência",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }

        IconButton(
            onClick = { onExcluir?.invoke() },
            enabled = onExcluir != null,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DeleteForever,
                contentDescription = "Excluir ausência",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Conteúdo padrão para outros tipos de ausência.
 */
@Composable
private fun DefaultAusenciaContent(
    ausencia: Ausencia,
    contentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Chip com período
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = contentColor.copy(alpha = 0.12f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EventBusy,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ausencia.formatarPeriodo(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = contentColor
                )
            }
        }

        // Quantidade de dias (se for período)
        if (ausencia.isPeriodo) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = contentColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "${ausencia.quantidadeDias} dias",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }

    // Descrição (se houver e diferente do tipo)
    ausencia.descricao?.takeIf { it != ausencia.tipo.descricao }?.let { desc ->
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = desc,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    // Observação (se houver)
    ausencia.observacao?.let { obs ->
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = obs,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Chip de informação reutilizável.
 */
@Composable
private fun InfoChip(
    text: String,
    icon: ImageVector,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = contentColor.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

/**
 * Badge de status (justificada ou não).
 */
@Composable
private fun AusenciaStatusBadge(
    isJustificada: Boolean,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val icon = if (isJustificada) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel
    val texto = if (isJustificada) "Justificada" else "Injustificada"

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = contentColor.copy(alpha = 0.1f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor,
            )
        }
    }
}

// ============================================================================
// UI Helper Extensions for TipoAusencia
// ============================================================================

// Dark mode colors for ausência banners — defined in theme/Color.kt

/**
 * Retorna a cor de fundo apropriada para cada tipo de ausência, respeitando o tema.
 */
private fun TipoAusencia.getBackgroundColor(isDark: Boolean): Color =
    when (this.toTipoAusenciaCor()) {
        TipoAusenciaCor.VERDE -> if (isDark) DarkGreenBg else SidiaSoftGreen
        TipoAusenciaCor.AZUL -> if (isDark) DarkBlueBg else InfoLight
        TipoAusenciaCor.VERMELHO -> if (isDark) DarkRedBg else ErrorLight
    }

/**
 * Retorna a cor de conteúdo apropriada para cada tipo de ausência, respeitando o tema.
 */
private fun TipoAusencia.getContentColor(isDark: Boolean): Color = when (this.toTipoAusenciaCor()) {
    TipoAusenciaCor.VERDE -> if (isDark) DarkGreenContent else SidiaDarkGreen
    TipoAusenciaCor.AZUL -> if (isDark) DarkBlueContent else Info
    TipoAusenciaCor.VERMELHO -> if (isDark) DarkRedContent else Error
}

/**
 * Retorna o ícone apropriado para cada tipo de ausência.
 */
private fun TipoAusencia.getIcon(): ImageVector = when (this) {
    TipoAusencia.Ferias -> Icons.Default.BeachAccess
    TipoAusencia.Atestado -> Icons.Default.LocalHospital
    TipoAusencia.Declaracao,
    TipoAusencia.Abono -> Icons.Default.Receipt
    TipoAusencia.DayOff,
    TipoAusencia.Folga -> Icons.Default.Home
    TipoAusencia.Treinamento -> Icons.Default.School

    TipoAusencia.Feriado.Oficial,
    TipoAusencia.Feriado.DiaPonte,
    TipoAusencia.Feriado.Facultativo,
    TipoAusencia.CompensacaoBanco,
    TipoAusencia.Falta.Justificada,
    TipoAusencia.Falta.Injustificada -> Icons.Default.EventBusy
}
