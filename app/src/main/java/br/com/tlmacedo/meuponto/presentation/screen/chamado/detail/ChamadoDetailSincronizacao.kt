package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.abrirPlayStore

private enum class AcaoSincronizacao(@StringRes val rotuloRes: Int) {
    GERAR_ZIP(R.string.chamado_gerar_zip),
    COMPARTILHAR_ZIP(R.string.chamado_zip_acao_compartilhar_zip),
    COMPARTILHAR_REVISAO(R.string.chamado_zip_acao_compartilhar_revisao),
    REGERAR_ZIP(R.string.chamado_zip_acao_regerar_zip),
    IMPORTAR_RETORNO(R.string.chamado_zip_acao_importar_retorno),
    RESPONDER(R.string.chamado_zip_acao_responder),
    ENVIAR_REABERTURA(R.string.chamado_zip_acao_enviar_reabertura),
    INFORMAR_NAO_RESOLVEU(R.string.chamado_nao_resolveu),
    MARCAR_ENVIADO(R.string.chamado_zip_acao_marcar_enviado),
    ABRIR_PLAY_STORE(R.string.chamado_zip_acao_abrir_play_store);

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
    @StringRes val situacaoAtual: Int,
    @StringRes val proximoPasso: Int,
    val acaoPrimaria: AcaoSincronizacao,
    val acaoSecundaria: AcaoSincronizacao? = null
)

private fun sincronizacaoContexto(status: StatusChamado): ContextoSincronizacaoUi = when (status) {
    StatusChamado.ABERTO -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_aberto,
        proximoPasso = R.string.chamado_zip_passo_aberto,
        acaoPrimaria = AcaoSincronizacao.GERAR_ZIP
    )

    StatusChamado.PACOTE_EXPORTADO -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_exportado,
        proximoPasso = R.string.chamado_zip_passo_exportado,
        acaoPrimaria = AcaoSincronizacao.COMPARTILHAR_ZIP,
        acaoSecundaria = AcaoSincronizacao.MARCAR_ENVIADO
    )

    StatusChamado.ENVIADO_PARA_EQUIPE -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_enviado,
        proximoPasso = R.string.chamado_zip_passo_enviado,
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.REGERAR_ZIP
    )

    StatusChamado.AGUARDANDO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_aguardando_usuario,
        proximoPasso = R.string.chamado_zip_passo_aguardando_usuario,
        acaoPrimaria = AcaoSincronizacao.RESPONDER,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    StatusChamado.RESPONDIDO_PELO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_respondido,
        proximoPasso = R.string.chamado_zip_passo_respondido,
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.COMPARTILHAR_REVISAO
    )

    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_aguardando_versao,
        proximoPasso = R.string.chamado_zip_passo_aguardando_versao,
        acaoPrimaria = AcaoSincronizacao.ABRIR_PLAY_STORE,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_aguardando_validacao,
        proximoPasso = R.string.chamado_zip_passo_aguardando_validacao,
        acaoPrimaria = AcaoSincronizacao.INFORMAR_NAO_RESOLVEU,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    else -> ContextoSincronizacaoUi(
        situacaoAtual = R.string.chamado_zip_situacao_intermediario,
        proximoPasso = R.string.chamado_zip_passo_intermediario,
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.REGERAR_ZIP
    )
}


/**
 * Cartão "Pacote do chamado" (fluxo ZIP).
 *
 * Padrão visual (D3): cartão neutro; no chamado só local ([embutido] = false) a ação principal é o
 * ÚNICO verde. Dentro do cartão do envio automático ([embutido] = true) o cartão não se repete
 * e a ação principal fica secundária (o verde da fase é outro). "Não resolveu" nunca é verde.
 * A fonte grande (>1,3×) empilha os dois botões.
 */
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
    onExportacaoMensagemLida: () -> Unit,
    embutido: Boolean = false
) {
    val context = LocalContext.current
    val contexto = remember(chamado.status) { sincronizacaoContexto(chamado.status) }

    // Toasts de feedback
    LaunchedEffect(importState.sucesso, importState.erro) {
        if (importState.sucesso) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.chamado_zip_importado),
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

    val isProcessing = importState.processando || exportState.processando

    // Mesma tabela de ações para a primária e a secundária (regras inalteradas).
    fun executar(acao: AcaoSincronizacao) {
        when (acao) {
            AcaoSincronizacao.GERAR_ZIP -> onGerarPacoteAtual()
            AcaoSincronizacao.COMPARTILHAR_ZIP -> onCompartilharPacoteAtual()
            AcaoSincronizacao.COMPARTILHAR_REVISAO -> onCompartilharUltimaResposta()
            AcaoSincronizacao.REGERAR_ZIP -> onGerarPacoteAtual()
            AcaoSincronizacao.IMPORTAR_RETORNO -> onImportarResposta()
            AcaoSincronizacao.RESPONDER,
            AcaoSincronizacao.ENVIAR_REABERTURA,
            AcaoSincronizacao.INFORMAR_NAO_RESOLVEU -> onExportarResposta()

            AcaoSincronizacao.MARCAR_ENVIADO -> onMarcarComoEnviadoParaEquipe()
            AcaoSincronizacao.ABRIR_PLAY_STORE -> abrirPlayStore(context)
        }
    }

    val corpo: @Composable () -> Unit = {
        CorpoPacoteChamado(
            situacaoAtual = contexto.situacaoAtual,
            proximoPasso = contexto.proximoPasso,
            primaria = contexto.acaoPrimaria,
            secundaria = contexto.acaoSecundaria,
            processando = isProcessing,
            // Verde só no chamado local e só em ação de fluxo que não seja "Não resolveu".
            primariaVerde = !embutido && contexto.acaoPrimaria.ehAcaoDeFluxo() &&
                contexto.acaoPrimaria != AcaoSincronizacao.INFORMAR_NAO_RESOLVEU,
            onAcao = ::executar
        )
    }

    if (embutido) {
        corpo()
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) { corpo() }
        }
    }
}

/** Conteúdo do pacote (sem Hilt/Toast): título, situação, próximo passo e as ações. Capturável. */
@Composable
private fun CorpoPacoteChamado(
    @StringRes situacaoAtual: Int,
    @StringRes proximoPasso: Int,
    primaria: AcaoSincronizacao,
    secundaria: AcaoSincronizacao?,
    processando: Boolean,
    primariaVerde: Boolean,
    onAcao: (AcaoSincronizacao) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = IconesApp.BackupNuvem,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.chamado_zip_titulo),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = stringResource(situacaoAtual),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.chamado_zip_proximo_passo),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(proximoPasso),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val empilhar = LocalDensity.current.fontScale > 1.3f
        val rotuloPrimaria = stringResource(if (processando) R.string.chamado_zip_processando else primaria.rotuloRes)
        val botaoPrimario: @Composable (Modifier) -> Unit = { m ->
            if (primariaVerde) {
                BotaoPrincipal(
                    texto = rotuloPrimaria,
                    onClick = { onAcao(primaria) },
                    enabled = !processando,
                    icone = primaria.icone(),
                    modifier = m
                )
            } else {
                BotaoSecundario(
                    texto = rotuloPrimaria,
                    onClick = { onAcao(primaria) },
                    enabled = !processando,
                    icone = primaria.icone(),
                    modifier = m
                )
            }
        }
        val botaoSecundario: @Composable (Modifier) -> Unit = { m ->
            secundaria?.let {
                BotaoSecundario(
                    texto = stringResource(it.rotuloRes),
                    onClick = { onAcao(it) },
                    enabled = !processando,
                    icone = it.icone(),
                    modifier = m
                )
            }
        }

        if (empilhar) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                botaoPrimario(Modifier.fillMaxWidth())
                botaoSecundario(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                botaoPrimario(Modifier.weight(1f))
                if (secundaria != null) botaoSecundario(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Corpo do pacote para captura de tela (Roborazzi) sem Hilt/Toast: mesmo visual do cartão.
 */
@Composable
internal fun PacoteChamadoCaptura(status: StatusChamado, embutido: Boolean, processando: Boolean = false) {
    val contexto = sincronizacaoContexto(status)
    val corpo: @Composable () -> Unit = {
        CorpoPacoteChamado(
            situacaoAtual = contexto.situacaoAtual,
            proximoPasso = contexto.proximoPasso,
            primaria = contexto.acaoPrimaria,
            secundaria = contexto.acaoSecundaria,
            processando = processando,
            primariaVerde = !embutido && contexto.acaoPrimaria.ehAcaoDeFluxo() &&
                contexto.acaoPrimaria != AcaoSincronizacao.INFORMAR_NAO_RESOLVEU,
            onAcao = {}
        )
    }
    if (embutido) corpo() else Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { Column(modifier = Modifier.padding(16.dp)) { corpo() } }
}
