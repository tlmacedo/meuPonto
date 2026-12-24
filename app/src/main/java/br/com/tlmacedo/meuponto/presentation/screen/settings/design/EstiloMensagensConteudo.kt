package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario

/**
 * Conteúdo do card "Estilo das mensagens" (opções de tom + texto que acompanha a seleção).
 * Extraído de [NotificacoesScreen] para respeitar o limite de tamanho de arquivo.
 */
@Composable
internal fun EstiloMensagensConteudo(
    tomSelecionado: TomMensagensNotificacao,
    onSelecionar: (TomMensagensNotificacao) -> Unit
) {
    OpcaoTomMensagens(
        titulo = "Sérias",
        descricao = "Mensagens diretas, sem brincadeiras",
        selecionada = tomSelecionado == TomMensagensNotificacao.SERIAS,
        onClick = { onSelecionar(TomMensagensNotificacao.SERIAS) }
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    OpcaoTomMensagens(
        titulo = "Misturar",
        descricao = "Um pouco de cada tom",
        selecionada = tomSelecionado == TomMensagensNotificacao.MISTURAR,
        onClick = { onSelecionar(TomMensagensNotificacao.MISTURAR) }
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    OpcaoTomMensagens(
        titulo = "Engraçadas",
        descricao = "Mais humor nos lembretes",
        selecionada = tomSelecionado == TomMensagensNotificacao.ENGRACADAS,
        onClick = { onSelecionar(TomMensagensNotificacao.ENGRACADAS) }
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    OpcaoTomMensagens(
        titulo = "Sarcásticas",
        descricao = "Padrão: ironia e crítica na lata, com gíria e sem dó",
        selecionada = tomSelecionado == TomMensagensNotificacao.SARCASTICAS,
        onClick = { onSelecionar(TomMensagensNotificacao.SARCASTICAS) }
    )
    Text(
        text = when (tomSelecionado) {
            TomMensagensNotificacao.SERIAS ->
                "Todas as mensagens, inclusive avisos de atraso, limites de jornada e saldo negativo, usam texto sério e direto."
            TomMensagensNotificacao.MISTURAR ->
                "Os tons sério, engraçado e sarcástico se alternam, inclusive nos avisos de atraso, limites de jornada e saldo negativo."
            TomMensagensNotificacao.ENGRACADAS ->
                "Humor tem mais chance de aparecer, inclusive nos avisos de atraso, limites de jornada e saldo negativo. Os outros tons ainda podem surgir."
            TomMensagensNotificacao.SARCASTICAS ->
                "Ironia tem mais chance de aparecer, inclusive nos avisos de atraso, limites de jornada e saldo negativo. Os outros tons ainda podem surgir."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
internal fun OpcaoTomMensagens(
    titulo: String,
    descricao: String,
    selecionada: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selecionada, onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rádio neutro: cor de acento secundário (Pergaminho no Escuro 1), sem o verde do botão principal.
        RadioButton(
            selected = selecionada,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = acentoSecundario())
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = descricao,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
