package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.presentation.components.painel.SplitFlapRow
import br.com.tlmacedo.meuponto.presentation.components.swipe.SwipeablePontoRow
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.EntradaBg
import br.com.tlmacedo.meuponto.presentation.theme.EntradaColor
import br.com.tlmacedo.meuponto.presentation.theme.LocalVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.PainelAmbar
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixa
import br.com.tlmacedo.meuponto.presentation.theme.PainelCostura
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfim
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfimApagado
import br.com.tlmacedo.meuponto.presentation.theme.PainelVerde
import br.com.tlmacedo.meuponto.presentation.theme.PainelVermelho
import br.com.tlmacedo.meuponto.presentation.theme.SaidaBg
import br.com.tlmacedo.meuponto.presentation.theme.SaidaColor
import java.time.format.DateTimeFormatter

/**
 * Item individual de ponto para exibição em listas. O visual muda com
 * [LocalVisualStyle]: Material 3 Moderno por padrão, ou Painel de Embarque
 * quando selecionado em Aparência.
 *
 * @param ponto O objeto Ponto a ser exibido.
 * @param tipoPonto O tipo de ponto (Entrada ou Saída).
 * @param onEditar Callback para ação de editar.
 * @param onExcluir Callback para ação de excluir.
 * @param onVerLocalizacao Callback para ver a localização do ponto.
 * @param onVerFoto Callback para ver a foto associada ao ponto.
 * @param modifier Modificador opcional.
 */
@Composable
fun PontoItem(
    ponto: Ponto,
    tipoPonto: TipoPonto,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    when (LocalVisualStyle.current) {
        AppVisualStyle.PAINEL_AEROPORTO -> PontoItemPainel(
            ponto, tipoPonto, onEditar, onExcluir, onVerLocalizacao, onVerFoto, modifier
        )

        AppVisualStyle.EXTRATO_BANCARIO -> PontoItemExtrato(
            ponto, tipoPonto, onEditar, onExcluir, onVerLocalizacao, onVerFoto, modifier
        )

        AppVisualStyle.CARTEIRA_TRABALHO -> PontoItemCtps(
            ponto, tipoPonto, onEditar, onExcluir, onVerLocalizacao, onVerFoto, modifier
        )

        AppVisualStyle.MATERIAL3 -> PontoItemMaterial3(
            ponto, tipoPonto, onEditar, onExcluir, onVerLocalizacao, onVerFoto, modifier
        )
    }
}

@Composable
private fun PontoItemMaterial3(
    ponto: Ponto,
    tipoPonto: TipoPonto,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")
    val isEntrada = tipoPonto == TipoPonto.ENTRADA
    val corPrimaria = if (isEntrada) EntradaColor else SaidaColor
    val corFundo = if (isEntrada) EntradaBg else SaidaBg
    val icone = if (isEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout

    val corSparkle = MaterialTheme.colorScheme.tertiary

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande),
        modifier = modifier.fillMaxWidth()
    ) {
        SwipeablePontoRow(
            ponto = ponto,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(corFundo)
                    ) {
                        Icon(
                            imageVector = icone,
                            contentDescription = tipoPonto.descricao,
                            tint = corPrimaria,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.size(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tipoPonto.descricao,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = corPrimaria
                        )

                        if (!ponto.observacao.isNullOrBlank()) {
                            Text(
                                text = ponto.observacao,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!ponto.nsr.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "NSR ${ponto.nsr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (ponto.nsrAutoFilled) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Preenchido por OCR",
                                        tint = corSparkle,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        val horaReal = ponto.dataHora.toLocalTime().format(formatadorHora)
                        val horaConsiderada = ponto.horaConsiderada.format(formatadorHora)

                        if (horaConsiderada != horaReal) {
                            Text(
                                text = horaReal,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                textDecoration = TextDecoration.LineThrough
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = horaConsiderada,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = corPrimaria
                                )
                                if (ponto.horaAutoFilled) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Horário detectado por OCR",
                                        tint = corSparkle,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = horaReal,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (ponto.horaAutoFilled) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Horário detectado por OCR",
                                        tint = corSparkle,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ponto.temLocalizacao) {
                        IconButton(
                            onClick = { onVerLocalizacao(ponto) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Ver localização",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (ponto.temFotoComprovante) {
                        IconButton(
                            onClick = { onVerFoto(ponto) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Photo,
                                contentDescription = "Ver comprovante",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onEditar(ponto) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onExcluir(ponto) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PontoItemPainel(
    ponto: Ponto,
    tipoPonto: TipoPonto,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")
    val isEntrada = tipoPonto == TipoPonto.ENTRADA
    val corSinal = if (isEntrada) PainelVerde else PainelVermelho
    val icone = if (isEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout

    val corSparkle = corSinal

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            .background(PainelCaixa)
    ) {
        SwipeablePontoRow(
            ponto = ponto,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Ícone de tipo (entrada/saída)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(corSinal.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = icone,
                            contentDescription = tipoPonto.descricao,
                            tint = corSinal,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.size(12.dp))

                    // Label + observação + NSR
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tipoPonto.descricao.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 0.8.sp,
                            color = corSinal
                        )

                        if (!ponto.observacao.isNullOrBlank()) {
                            Text(
                                text = ponto.observacao,
                                style = MaterialTheme.typography.bodySmall,
                                color = PainelMarfimApagado
                            )
                        }

                        if (!ponto.nsr.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "NSR ${ponto.nsr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PainelMarfimApagado
                                )
                                if (ponto.nsrAutoFilled) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Preenchido por OCR",
                                        tint = corSparkle,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Hora real / considerada + sparkle OCR — dígitos de painel.
                    // Divergência acende em âmbar, a cor de sinalização do painel.
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        val horaReal = ponto.dataHora.toLocalTime().format(formatadorHora)
                        val horaConsiderada = ponto.horaConsiderada.format(formatadorHora)
                        val divergente = horaConsiderada != horaReal

                        if (divergente) {
                            Text(
                                text = horaReal,
                                style = MaterialTheme.typography.bodySmall,
                                color = PainelMarfimApagado,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Spacer(modifier = Modifier.size(2.dp))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SplitFlapRow(
                                text = if (divergente) horaConsiderada else horaReal,
                                charWidth = 13.dp,
                                charHeight = 20.dp,
                                gap = 1.dp,
                                textColor = if (divergente) PainelAmbar else PainelMarfim,
                                background = PainelCaixa
                            )
                            if (ponto.horaAutoFilled) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "Horário detectado por OCR",
                                    tint = corSparkle,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                // Barra de ações rápidas
                HorizontalDivider(
                    thickness = 1.dp,
                    color = PainelCostura
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ponto.temLocalizacao) {
                        IconButton(
                            onClick = { onVerLocalizacao(ponto) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Ver localização",
                                tint = PainelMarfimApagado,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (ponto.temFotoComprovante) {
                        IconButton(
                            onClick = { onVerFoto(ponto) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Photo,
                                contentDescription = "Ver comprovante",
                                tint = PainelMarfimApagado,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onEditar(ponto) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = PainelMarfimApagado,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onExcluir(ponto) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir",
                            tint = PainelVermelho,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Extrato Bancário: a batida como um lançamento — hora em monoespaçada, tipo como rótulo. */
@Composable
private fun PontoItemExtrato(
    ponto: Ponto,
    tipoPonto: TipoPonto,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")
    val isEntrada = tipoPonto == TipoPonto.ENTRADA
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val papel = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelClaro
    val tinta = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaClaro
    val linha = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoLinhaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoLinhaClaro
    val corSinal = if (isEntrada) {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoVerdeCedulaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoVerdeCedula
    } else {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoVermelhoEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoVermelho
    }
    val monoFamily = androidx.compose.ui.text.font.FontFamily.Monospace

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            .background(papel)
    ) {
        SwipeablePontoRow(
            ponto = ponto,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tipoPonto.descricao.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = corSinal,
                            letterSpacing = 0.6.sp
                        )
                        if (!ponto.observacao.isNullOrBlank()) {
                            Text(
                                text = ponto.observacao,
                                style = MaterialTheme.typography.bodySmall,
                                color = tintaApagada
                            )
                        }
                        if (!ponto.nsr.isNullOrBlank()) {
                            Text(
                                text = "NSR ${ponto.nsr}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = monoFamily,
                                color = tintaApagada
                            )
                        }
                    }

                    val horaReal = ponto.dataHora.toLocalTime().format(formatadorHora)
                    val horaConsiderada = ponto.horaConsiderada.format(formatadorHora)
                    Column(horizontalAlignment = Alignment.End) {
                        if (horaConsiderada != horaReal) {
                            Text(
                                text = horaReal,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = monoFamily,
                                color = tintaApagada,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                            )
                        }
                        Text(
                            text = horaConsiderada,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = monoFamily,
                            fontWeight = FontWeight.Bold,
                            color = tinta
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                br.com.tlmacedo.meuponto.presentation.components.painel.LinhaPontilhada(color = linha)
                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ponto.temLocalizacao) {
                        IconButton(onClick = { onVerLocalizacao(ponto) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.LocationOn, "Ver localização", tint = tintaApagada, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (ponto.temFotoComprovante) {
                        IconButton(onClick = { onVerFoto(ponto) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Photo, "Ver comprovante", tint = tintaApagada, modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = { onEditar(ponto) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Edit, "Editar", tint = tintaApagada, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onExcluir(ponto) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Delete, "Excluir", tint = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoVermelhoEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoVermelho, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/** Carteira de Trabalho: a batida como um registro carimbado. */
@Composable
private fun PontoItemCtps(
    ponto: Ponto,
    tipoPonto: TipoPonto,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")
    val isEntrada = tipoPonto == TipoPonto.ENTRADA
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val kraft = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftClaro
    val tintaCaneta = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaCanetaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaCanetaClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaClaro
    val carimbo = if (isEntrada) {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVerdeEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVerde
    } else {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVermelhoEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVermelho
    }
    val icone = if (isEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            .background(kraft)
            .border(1.dp, tintaApagada.copy(alpha = 0.35f), RoundedCornerShape(MeuPontoTokens.Raio.Grande))
    ) {
        SwipeablePontoRow(
            ponto = ponto,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, carimbo.copy(alpha = 0.8f), CircleShape)
                    ) {
                        Icon(
                            imageVector = icone,
                            contentDescription = tipoPonto.descricao,
                            tint = carimbo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tipoPonto.descricao,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tintaCaneta
                        )
                        if (!ponto.observacao.isNullOrBlank()) {
                            Text(
                                text = ponto.observacao,
                                style = MaterialTheme.typography.bodySmall,
                                color = tintaApagada
                            )
                        }
                        if (!ponto.nsr.isNullOrBlank()) {
                            Text(
                                text = "NSR ${ponto.nsr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tintaApagada
                            )
                        }
                    }
                    val horaReal = ponto.dataHora.toLocalTime().format(formatadorHora)
                    val horaConsiderada = ponto.horaConsiderada.format(formatadorHora)
                    Column(horizontalAlignment = Alignment.End) {
                        if (horaConsiderada != horaReal) {
                            Text(
                                text = horaReal,
                                style = MaterialTheme.typography.bodySmall,
                                color = tintaApagada,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                            )
                        }
                        Text(
                            text = horaConsiderada,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tintaCaneta
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = tintaApagada.copy(alpha = 0.25f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ponto.temLocalizacao) {
                        IconButton(onClick = { onVerLocalizacao(ponto) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.LocationOn, "Ver localização", tint = tintaApagada, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (ponto.temFotoComprovante) {
                        IconButton(onClick = { onVerFoto(ponto) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Photo, "Ver comprovante", tint = tintaApagada, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { onEditar(ponto) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Edit, "Editar", tint = tintaCaneta, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onExcluir(ponto) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            "Excluir",
                            tint = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVermelhoEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVermelho,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
