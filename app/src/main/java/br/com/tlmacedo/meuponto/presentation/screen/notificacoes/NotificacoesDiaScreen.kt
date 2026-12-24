package br.com.tlmacedo.meuponto.presentation.screen.notificacoes

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter

@Composable
fun NotificacoesDiaScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificacoesDiaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = rememberEmpregoAtivoBarra().logo,
                title = stringResource(R.string.notificacoes_dia_titulo),
                subtitle = stringResource(R.string.notificacoes_dia_subtitulo),
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    IconButton(onClick = viewModel::atualizar) {
                        Icon(
                            IconesApp.Reiniciar,
                            contentDescription = stringResource(R.string.notificacoes_dia_atualizar)
                        )
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        NotificacoesDiaConteudo(
            podeAgendarExato = uiState.podeAgendarExato,
            carregando = uiState.isLoading,
            notificacoes = uiState.notificacoes,
            onAbrirConfiguracao = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        )
    }
}

/** Conteúdo da tela (sem Hilt nem Scaffold), separado para poder ser capturado em teste. */
@Composable
internal fun NotificacoesDiaConteudo(
    podeAgendarExato: Boolean,
    carregando: Boolean,
    notificacoes: List<NotificacaoDia>,
    onAbrirConfiguracao: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        if (!podeAgendarExato) {
            item { PermissaoAlarmeCard(onAbrirConfiguracao) }
        }

        if (notificacoes.isEmpty() && !carregando) {
            item { CartaoNeutro { EstadoVazio() } }
        } else if (notificacoes.isNotEmpty()) {
            // Um único cartão neutro; as linhas são separadas por linha fina.
            item {
                CartaoNeutro {
                    notificacoes.forEachIndexed { index, notificacao ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NotificacaoDiaLinha(notificacao)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

/** Cartão neutro padrão da tela (mesmo desenho do cartão do ano nas Ausências). */
@Composable
private fun CartaoNeutro(conteudo: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { conteudo() }
    }
}

@Composable
private fun EstadoVazio() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(16.dp)
    ) {
        Icon(
            imageVector = IconesApp.Alarme,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = stringResource(R.string.notificacoes_dia_vazio),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PermissaoAlarmeCard(onOpenSettings: () -> Unit) {
    val corAviso = MaterialTheme.appColors.warning
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Faixa âmbar à esquerda: único destaque de cor do aviso.
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(corAviso)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = IconesApp.Alerta,
                        contentDescription = null,
                        tint = corAviso,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.notificacoes_dia_alarme_titulo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.notificacoes_dia_alarme_descricao),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BotaoSecundario(
                    texto = stringResource(R.string.notificacoes_dia_abrir_configuracao),
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun NotificacaoDiaLinha(notificacao: NotificacaoDia) {
    // Status só por ícone e rótulo próprio, sempre no mesmo tom neutro.
    val icon = when (notificacao.status) {
        StatusNotificacaoDia.AGENDADA -> IconesApp.Alarme
        StatusNotificacaoDia.DISPARADA -> IconesApp.UsarItem
        StatusNotificacaoDia.CANCELADA -> IconesApp.Erro
        StatusNotificacaoDia.INDISPONIVEL -> IconesApp.Ponto
    }
    val rotuloStatus = stringResource(
        when (notificacao.status) {
            StatusNotificacaoDia.AGENDADA -> R.string.notificacoes_dia_status_agendada
            StatusNotificacaoDia.DISPARADA -> R.string.notificacoes_dia_status_disparada
            StatusNotificacaoDia.CANCELADA -> R.string.notificacoes_dia_status_cancelada
            StatusNotificacaoDia.INDISPONIVEL -> R.string.notificacoes_dia_status_indisponivel
        }
    )
    val horario = notificacao.horario?.format(DateTimeFormatter.ofPattern("HH:mm"))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = rotuloStatus,
            tint = acentoSecundario(),
            modifier = Modifier.size(24.dp)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                text = notificacao.titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Sem horário, o rótulo do status ocupa o lugar dele no texto de apoio.
            val detalhe = notificacao.motivo ?: notificacao.mensagem
            Text(
                text = if (horario != null) detalhe.ifBlank { rotuloStatus } else rotuloStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (horario == null && detalhe.isNotBlank()) {
                Text(
                    text = detalhe,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (horario != null) {
            Text(
                text = horario,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}
