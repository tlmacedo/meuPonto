package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.theme.*
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.FeriasCountdown
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.core.texto.rotulos.detalheTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.periodoTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.tituloTexto
import androidx.compose.ui.res.stringResource

@Composable
internal fun FeriasCountdownHomeCard(
    countdown: FeriasCountdown,
    onClick: () -> Unit,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    ThemedOutlinedSurface(
        modifier = modifier
            .clickable(onClick = onClick, role = Role.Button)
            .animateContentSize(),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Folha),
        accentColor = acentoSecundario()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemedIconTile(
                icon = IconesApp.Calendario,
                tint = acentoSecundario(),
                size = 54.dp,
                iconSize = 28.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = countdown.tituloTexto(context),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = countdown.periodoTexto(context),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                countdown.detalheTexto(context)?.let { detalhe ->
                    Text(
                        text = detalhe,
                        style = MaterialTheme.typography.bodySmall,
                        color = acentoSecundario(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = pluralStringResource(
                        R.plurals.home_dias_para_ferias,
                        formaPlural(countdown.diasRestantes.toInt()),
                        countdown.diasRestantes
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = acentoSecundario(),
                fontWeight = FontWeight.Bold
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = IconesApp.MaisAcoes,
                        contentDescription = stringResource(R.string.home_opcoes_das_ferias),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.home_editar_ferias)) },
                        leadingIcon = {
                            Icon(
                                imageVector = IconesApp.Editar,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditar()
                        }
                    )

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.home_excluir_ferias)) },
                        leadingIcon = {
                            Icon(
                                imageVector = IconesApp.Lixeira,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onExcluir()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun rotuloAcaoAusenciaHome(tipo: TipoAusencia): String =
    stringResource(tipo.rotuloRes()).lowercase()
