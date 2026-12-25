package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter

/**
 * Cartão do chamado no fluxo online: o envio ao suporte é automático (outbox + WorkManager).
 * O usuário só acompanha o estado e pode forçar um ciclo de sync manualmente.
 *
 * Padrão visual (D3): cartão neutro com linhas finas (rótulo/valor), "Sincronizar agora" secundário
 * e, quando [conteudoZip] é informado, a seção recolhível "Opções avançadas (pacote ZIP)" no mesmo cartão.
 * O estado do envio é dito por ícone + texto; só o erro usa a cor de aviso (nunca verde).
 */
@Composable
fun EnvioAutomaticoCard(
    chamado: Chamado,
    sincronizando: Boolean = false,
    pendenciasSync: Int = 0,
    onSincronizarAgora: () -> Unit,
    conteudoZip: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = IconesApp.Enviar,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Envio automático",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            val estado = estadoDoEnvio(chamado)
            if (estado != null) {
                LinhaEstadoEnvio(estado)
            }

            Text(
                text = when (chamado.syncStatus) {
                    "PENDING" -> "Seu chamado foi salvo neste aparelho e será enviado à equipe assim que houver conexão com o servidor. Você não precisa fazer nada."
                    "ERROR" -> "O último envio falhou, mas o aplicativo continuará tentando automaticamente. Você também pode tentar agora."
                    "CONFLICT" -> "O aplicativo está reconfirmando automaticamente o vínculo deste chamado com o backend."
                    else -> "Este chamado é acompanhado automaticamente: mudanças de status e respostas da equipe aparecem aqui sem necessidade de trocar arquivos."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (
                chamado.syncStatus == "SYNCED" &&
                chamado.estadoVerificacaoIntegridade == "DIVERGENTE"
            ) {
                Text(
                    text = "O suporte já recebeu o chamado. O aplicativo está reconferindo diagnóstico e anexos automaticamente.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Linhas finas rótulo/valor (só as que existem).
            val linhas = buildList {
                if (pendenciasSync > 0) {
                    add(
                        "Pendências" to if (pendenciasSync == 1) {
                            "1 operação aguardando envio"
                        } else {
                            "$pendenciasSync operações aguardando envio"
                        }
                    )
                }
                chamado.codigoPublico?.takeIf { it != chamado.identificador }?.let {
                    add("Código no suporte" to it)
                }
                chamado.recebidoEmRemoto?.let {
                    add("Recebido pelo suporte" to formatarDataRemota(it))
                }
                chamado.atualizadoEmRemoto?.let {
                    add("Última atualização no suporte" to formatarDataRemota(it))
                }
            }
            if (linhas.isNotEmpty()) {
                Column {
                    linhas.forEachIndexed { indice, (rotulo, valor) ->
                        if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LinhaRotuloValor(rotulo, valor)
                    }
                }
            }

            BotaoSecundario(
                texto = if (sincronizando) "Sincronizando..." else "Sincronizar agora",
                onClick = onSincronizarAgora,
                enabled = !sincronizando,
                icone = IconesApp.Reiniciar,
                modifier = Modifier.fillMaxWidth()
            )

            if (conteudoZip != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SecaoOpcoesZip(conteudoZip)
            }
        }
    }
}

/** Estado do envio já decidido para exibição: ícone + texto + cor (neutra; aviso só no erro). */
private data class EstadoEnvioUi(val texto: String, val icone: ImageVector, val aviso: Boolean)

/** Mesmas regras de texto do rótulo de sincronização da lista, sem cor de status (null = só local). */
private fun estadoDoEnvio(chamado: Chamado): EstadoEnvioUi? = when {
    chamado.syncStatus == "CONFLICT" ->
        EstadoEnvioUi("Reconfirmando vínculo do chamado automaticamente", IconesApp.Reiniciar, false)

    chamado.syncStatus == "PENDING" && chamado.estadoVerificacaoIntegridade == "DIVERGENTE" ->
        EstadoEnvioUi("Reconfirmando conteúdo e anexos automaticamente", IconesApp.Reiniciar, false)

    chamado.syncStatus == "PENDING" ->
        EstadoEnvioUi("Aguardando envio automático", IconesApp.Pausar, false)

    chamado.syncStatus == "SYNCED" ->
        EstadoEnvioUi("Enviado — com a equipe de suporte", IconesApp.NuvemSincronizada, false)

    chamado.syncStatus == "ERROR" ->
        EstadoEnvioUi("Falha no envio — nova tentativa automática", IconesApp.Alerta, true)

    else -> null
}

@Composable
private fun LinhaEstadoEnvio(estado: EstadoEnvioUi) {
    val cor = if (estado.aviso) warningColor() else MaterialTheme.colorScheme.onSurface
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = estado.icone,
            contentDescription = null,
            tint = if (estado.aviso) cor else acentoSecundario(),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = estado.texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = cor,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Linha fina: rótulo à esquerda e valor à direita; com fonte grande (>1,3×) empilha em coluna. */
@Composable
private fun LinhaRotuloValor(rotulo: String, valor: String) {
    val empilhar = LocalDensity.current.fontScale > 1.3f
    if (empilhar) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                rotulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                valor,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Cabeçalho recolhível da seção do pacote ZIP (fica fechado por padrão no fluxo online). */
@Composable
private fun SecaoOpcoesZip(conteudo: @Composable () -> Unit) {
    var expandido by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(role = Role.Button) { expandido = !expandido },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (expandido) "Ocultar opções avançadas (pacote ZIP)" else "Opções avançadas (pacote ZIP)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expandido) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        if (expandido) conteudo()
    }
}

/** Formata datas do backend (Instant ISO com zona ou LocalDateTime cru) no fuso do aparelho. */
private fun formatarDataRemota(valor: String): String =
    UserDateTimeFormatter.formatRemote(valor)

/**
 * Expansor autônomo (mantido por compatibilidade): esconde o fluxo manual de ZIP quando o envio é
 * automático. Prefira passar o conteúdo em `EnvioAutomaticoCard(conteudoZip = …)` para ficar no mesmo cartão.
 */
@Composable
fun OpcoesAvancadasZip(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SecaoOpcoesZip(content)
        }
    }
}
