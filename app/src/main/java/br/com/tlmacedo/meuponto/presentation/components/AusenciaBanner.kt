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
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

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
        isDeclaracao -> stringResource(R.string.comp_declaracao)
        isAbono -> stringResource(R.string.comp_abono)
        else -> ausencia.tipo.descricao
    }

    val subtituloPrincipal = when {
        isParcialComAbono -> {
            val periodo = (ausencia.duracaoDeclaracaoMinutos ?: 0).formatarComoDuracaoCurta()
            val abonado = (ausencia.duracaoAbonoMinutos ?: 0).formatarComoDuracaoCurta()
            val prefixo = if (isAbono) stringResource(R.string.comp_periodo) else stringResource(R.string.comp_declarado)
            stringResource(R.string.comp_abonado, prefixo, periodo, abonado)
        }

        else -> null
    }

    val motivoResumoColapsado = ausencia.observacao
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    when {
        possuiImagem -> stringResource(R.string.comp_comprovante_anexado)
        isDeclaracao -> stringResource(R.string.comp_comprovante_obrigatorio_pendente)
        else -> stringResource(R.string.comp_sem_comprovante)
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
                append(stringResource(R.string.comp_retorno))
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
                            ?: stringResource(R.string.comp_ausencia_parcial_com_abono_de_jornada)

                        else -> stringResource(R.string.banner_ausencia_hoje, ausencia.tipo.descricao)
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
                        imageVector = if (isExpanded) IconesApp.Recolher else IconesApp.Expandir,
                        contentDescription = if (isExpanded) stringResource(R.string.comp_recolher) else stringResource(R.string.comp_expandir),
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
                        TextosDocumentosFerias.confirmacaoExcluirFerias(androidx.compose.ui.platform.LocalContext.current.resources, quantidadeDocumentos)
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
        0 -> stringResource(R.string.comp_documentos_das_ferias_nenhum_documento)
                else -> pluralStringResource(R.plurals.comp_documentos_das_ferias, formaPlural(quantidade), quantidade)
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
                imageVector = IconesApp.Documento,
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
                    text = stringResource(R.string.comp_excluir, rotuloAcao),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    textoConfirmacaoExclusao
                        ?: stringResource(R.string.comp_este_registro_de_sera_removido_e, rotuloAcao)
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
                        text = stringResource(R.string.comp_excluir_2),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExclusao = false }) {
                    Text(stringResource(R.string.comp_cancelar))
                }
            }
        )
    }

    IconButton(
        onClick = { menuExpanded = true },
        modifier = Modifier.size(32.dp)
    ) {
        Icon(
            imageVector = IconesApp.MaisAcoes,
            contentDescription = stringResource(R.string.comp_opcoes_de, rotuloAcao),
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
                    text = { Text(stringResource(R.string.comp_ver_imagem)) },
                    leadingIcon = {
                        Icon(
                            imageVector = IconesApp.VerImagem,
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
                            text = stringResource(R.string.comp_remover_imagem),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = IconesApp.RemoverItem,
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
                    text = { Text(stringResource(R.string.comp_adicionar_imagem)) },
                    leadingIcon = {
                        Icon(
                            imageVector = IconesApp.Galeria,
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
                text = { Text(stringResource(R.string.comp_editar, rotuloAcao)) },
                leadingIcon = {
                    Icon(
                        imageVector = IconesApp.Editar,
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
                        text = stringResource(R.string.comp_excluir_3, rotuloAcao),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = IconesApp.Lixeira,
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
                    icon = IconesApp.Ponto,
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
                        valor = stringResource(R.string.comp_d, m.diasMarcados, m.diasGanhos),
                        contentColor = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                    SaldoItem(
                        label = stringResource(R.string.ausencia_ferias_saldo_aproveitados),
                        valor = stringResource(R.string.comp_d_2, m.diasAproveitados),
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
                        valor = stringResource(R.string.comp_d_2, m.diasRestantesParaMarcar),
                        contentColor = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                    SaldoItem(
                        label = stringResource(R.string.ausencia_ferias_saldo_restante_aproveitar),
                        valor = stringResource(R.string.comp_d_2, m.diasRestantesParaAproveitar),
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
                    icon = IconesApp.Ponto,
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
                    if (ausencia.tipo == TipoAusencia.Abono) stringResource(R.string.comp_periodo) else stringResource(R.string.comp_declarado)
                InfoChip(
                    icon = IconesApp.HorasExtras,
                    text = "$labelPeriodo ${tempoDeclarado.formatarComoDuracaoCurta()}",
                    contentColor = contentColor
                )
            }

            if (tempoAbonado > 0) {
                DestaqueChip(
                    icon = IconesApp.Ponto,
                    text = stringResource(R.string.comp_abonado_2, tempoAbonado.formatarComoDuracaoCurta()),
                    contentColor = contentColor
                )
            }

            if (minutosAlemJornada > 0) {
                DestaqueChip(
                    icon = IconesApp.TendenciaAlta,
                    text = stringResource(
                        R.string.comp_alem_da_jornada, minutosAlemJornada.formatarComoDuracaoCurta()
                    ),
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
                        IconesApp.UsarItem
                    } else {
                        IconesApp.Limpar
                    },
                    contentDescription = null,
                    tint = if (possuiImagem) contentColor else Error,
                    modifier = Modifier.size(13.dp)
                )

                Text(
                    text = if (possuiImagem) {
                        stringResource(R.string.comp_comprovante_anexado)
                    } else {
                        stringResource(R.string.comp_comprovante_obrigatorio_pendente)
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
                    imageVector = IconesApp.VerImagem,
                    contentDescription = stringResource(R.string.comp_ver_comprovante),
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
                        imageVector = IconesApp.Editar,
                        contentDescription = stringResource(R.string.comp_editar_comprovante),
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
                    imageVector = IconesApp.RemoverItem,
                    contentDescription = stringResource(R.string.comp_remover_comprovante),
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
                    imageVector = IconesApp.Camera,
                    contentDescription = stringResource(R.string.comp_adicionar_pela_camera),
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
                    imageVector = IconesApp.Galeria,
                    contentDescription = stringResource(R.string.comp_adicionar_da_galeria),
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
                imageVector = IconesApp.Editar,
                contentDescription = stringResource(R.string.comp_editar_ausencia),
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
                imageVector = IconesApp.Lixeira,
                contentDescription = stringResource(R.string.comp_excluir_ausencia),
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
                    imageVector = IconesApp.Ausencia,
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
                    text = stringResource(R.string.comp_dias, ausencia.quantidadeDias),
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
    val icon = if (isJustificada) IconesApp.UsarItem else IconesApp.Limpar
    val texto = if (isJustificada) stringResource(R.string.comp_justificada) else stringResource(R.string.comp_injustificada)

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
    TipoAusencia.Ferias -> IconesApp.Ferias
    TipoAusencia.Atestado -> IconesApp.Saude
    TipoAusencia.Declaracao,
    TipoAusencia.Abono -> IconesApp.Comprovante
    TipoAusencia.DayOff,
    TipoAusencia.Folga -> IconesApp.Inicio
    TipoAusencia.Treinamento -> IconesApp.Escola

    TipoAusencia.Feriado.Oficial,
    TipoAusencia.Feriado.DiaPonte,
    TipoAusencia.Feriado.Facultativo,
    TipoAusencia.CompensacaoBanco,
    TipoAusencia.Falta.Justificada,
    TipoAusencia.Falta.Injustificada -> IconesApp.Ausencia
}
