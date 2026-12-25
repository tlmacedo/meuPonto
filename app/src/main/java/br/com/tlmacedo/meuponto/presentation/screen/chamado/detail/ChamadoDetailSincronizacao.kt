package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.abrirPlayStore

private enum class AcaoSincronizacao(val rotulo: String) {
    GERAR_ZIP("Gerar ZIP"),
    COMPARTILHAR_ZIP("Compartilhar ZIP"),
    COMPARTILHAR_REVISAO("Compartilhar revisão"),
    REGERAR_ZIP("Regerar ZIP"),
    IMPORTAR_RETORNO("Importar retorno"),
    RESPONDER("Responder"),
    ENVIAR_REABERTURA("Enviar reabertura"),
    INFORMAR_NAO_RESOLVEU("Não resolveu"),
    MARCAR_ENVIADO("Marcar enviado"),
    ABRIR_PLAY_STORE("Abrir Play Store");

    fun icone() = when (this) {
        GERAR_ZIP -> IconesApp.Compartilhar
        COMPARTILHAR_ZIP, COMPARTILHAR_REVISAO -> IconesApp.Enviar
        REGERAR_ZIP -> IconesApp.Compartilhar
        IMPORTAR_RETORNO -> IconesApp.ExportarArquivo
        RESPONDER, ENVIAR_REABERTURA, INFORMAR_NAO_RESOLVEU -> IconesApp.Enviar
        MARCAR_ENVIADO -> IconesApp.UsarItem
        ABRIR_PLAY_STORE -> IconesApp.BackupNuvem
    }

    fun ehAcaoDeFluxo(): Boolean = when (this) {
        IMPORTAR_RETORNO,
        RESPONDER,
        ENVIAR_REABERTURA,
        INFORMAR_NAO_RESOLVEU,
        ABRIR_PLAY_STORE -> true

        GERAR_ZIP,
        COMPARTILHAR_ZIP,
        COMPARTILHAR_REVISAO,
        REGERAR_ZIP,
        MARCAR_ENVIADO -> false
    }
}

private data class ContextoSincronizacaoUi(
    val situacaoAtual: String,
    val proximoPasso: String,
    val acaoPrimaria: AcaoSincronizacao,
    val acaoSecundaria: AcaoSincronizacao? = null
)

private fun sincronizacaoContexto(status: StatusChamado): ContextoSincronizacaoUi = when (status) {
    StatusChamado.ABERTO -> ContextoSincronizacaoUi(
        situacaoAtual = "O chamado ainda não tem um pacote offline pronto para envio.",
        proximoPasso = "Gere o ZIP inicial para preparar o compartilhamento com a equipe técnica.",
        acaoPrimaria = AcaoSincronizacao.GERAR_ZIP
    )

    StatusChamado.PACOTE_EXPORTADO -> ContextoSincronizacaoUi(
        situacaoAtual = "O pacote inicial já foi gerado e está pronto para compartilhamento.",
        proximoPasso = "Compartilhe o ZIP com a equipe e depois confirme que o envio foi feito.",
        acaoPrimaria = AcaoSincronizacao.COMPARTILHAR_ZIP,
        acaoSecundaria = AcaoSincronizacao.MARCAR_ENVIADO
    )

    StatusChamado.ENVIADO_PARA_EQUIPE -> ContextoSincronizacaoUi(
        situacaoAtual = "O chamado já foi marcado como enviado para a equipe.",
        proximoPasso = "Aguarde o retorno e importe o pacote recebido quando ele chegar.",
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.REGERAR_ZIP
    )

    StatusChamado.AGUARDANDO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = "A equipe solicitou mais informações para continuar a análise.",
        proximoPasso = "Monte uma resposta com texto, anexos e evidências atualizadas.",
        acaoPrimaria = AcaoSincronizacao.RESPONDER,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    StatusChamado.RESPONDIDO_PELO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = "A revisão do usuário já foi gerada e o chamado está aguardando nova análise.",
        proximoPasso = "Importe o próximo retorno da equipe ou compartilhe novamente a revisão já gerada.",
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.COMPARTILHAR_REVISAO
    )

    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO -> ContextoSincronizacaoUi(
        situacaoAtual = "A solução deste chamado está prevista para uma versão futura.",
        proximoPasso = "Atualize o aplicativo pela Play Store quando a nova versão estiver disponível.",
        acaoPrimaria = AcaoSincronizacao.ABRIR_PLAY_STORE,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = "A versão instalada já contém a correção indicada pela equipe.",
        proximoPasso = "Teste o fluxo corrigido. Se o problema continuar, use a ação “Não resolveu”.",
        acaoPrimaria = AcaoSincronizacao.INFORMAR_NAO_RESOLVEU,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    else -> ContextoSincronizacaoUi(
        situacaoAtual = "O chamado está em um estado intermediário de sincronização.",
        proximoPasso = "Importe atualizações da equipe ou gere um novo ZIP quando precisar compartilhar novamente.",
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.REGERAR_ZIP
    )
}

@Composable
fun SincronizacaoZipCard(
    chamado: Chamado,
    importState: ChamadoImportState,
    exportState: ChamadoExportState,
    onImportarResposta: () -> Unit,
    onExportarResposta: () -> Unit,
    onGerarPacoteAtual: () -> Unit,
    onCompartilharPacoteAtual: () -> Unit,
    onCompartilharUltimaResposta: () -> Unit,
    onMarcarComoEnviadoParaEquipe: () -> Unit,
    onImportacaoMensagemLida: () -> Unit,
    onExportacaoMensagemLida: () -> Unit
) {
    val context = LocalContext.current
    val contexto = remember(chamado.status) { sincronizacaoContexto(chamado.status) }

    // Toasts de feedback
    LaunchedEffect(importState.sucesso, importState.erro) {
        if (importState.sucesso) {
            android.widget.Toast.makeText(
                context,
                "Resposta importada com sucesso!",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            onImportacaoMensagemLida()
        } else if (importState.erro != null) {
            android.widget.Toast.makeText(
                context,
                importState.erro,
                android.widget.Toast.LENGTH_LONG
            ).show()
            onImportacaoMensagemLida()
        }
    }

    LaunchedEffect(exportState.erro, exportState.mensagem) {
        if (exportState.erro != null) {
            android.widget.Toast.makeText(
                context,
                exportState.erro,
                android.widget.Toast.LENGTH_LONG
            ).show()
            onExportacaoMensagemLida()
        } else if (exportState.mensagem != null) {
            android.widget.Toast.makeText(
                context,
                exportState.mensagem,
                android.widget.Toast.LENGTH_SHORT
            ).show()
            onExportacaoMensagemLida()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = IconesApp.BackupNuvem,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Pacote do chamado",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = contexto.situacaoAtual,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Próximo passo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = contexto.proximoPasso,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isProcessing = importState.processando || exportState.processando
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        when (contexto.acaoPrimaria) {
                            AcaoSincronizacao.GERAR_ZIP -> onGerarPacoteAtual()
                            AcaoSincronizacao.COMPARTILHAR_ZIP -> onCompartilharPacoteAtual()
                            AcaoSincronizacao.COMPARTILHAR_REVISAO -> onCompartilharUltimaResposta()
                            AcaoSincronizacao.REGERAR_ZIP -> onGerarPacoteAtual()
                            AcaoSincronizacao.IMPORTAR_RETORNO -> onImportarResposta()
                            AcaoSincronizacao.RESPONDER,
                            AcaoSincronizacao.ENVIAR_REABERTURA,
                            AcaoSincronizacao.INFORMAR_NAO_RESOLVEU -> onExportarResposta()

                            AcaoSincronizacao.MARCAR_ENVIADO -> onMarcarComoEnviadoParaEquipe()
                            AcaoSincronizacao.ABRIR_PLAY_STORE -> {
                                abrirPlayStore(context)
                            }
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = if (contexto.acaoPrimaria.ehAcaoDeFluxo()) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(contexto.acaoPrimaria.icone(), null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            contexto.acaoPrimaria.rotulo,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                contexto.acaoSecundaria?.let { acaoSecundaria ->
                    OutlinedButton(
                        onClick = {
                            when (acaoSecundaria) {
                                AcaoSincronizacao.GERAR_ZIP -> onGerarPacoteAtual()
                                AcaoSincronizacao.COMPARTILHAR_ZIP -> onCompartilharPacoteAtual()
                                AcaoSincronizacao.COMPARTILHAR_REVISAO -> onCompartilharUltimaResposta()
                                AcaoSincronizacao.REGERAR_ZIP -> onGerarPacoteAtual()
                                AcaoSincronizacao.IMPORTAR_RETORNO -> onImportarResposta()
                                AcaoSincronizacao.RESPONDER,
                                AcaoSincronizacao.ENVIAR_REABERTURA,
                                AcaoSincronizacao.INFORMAR_NAO_RESOLVEU -> onExportarResposta()

                                AcaoSincronizacao.MARCAR_ENVIADO -> onMarcarComoEnviadoParaEquipe()
                                AcaoSincronizacao.ABRIR_PLAY_STORE -> {
                                    abrirPlayStore(context)
                                }
                            }
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(acaoSecundaria.icone(), null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(acaoSecundaria.rotulo, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
