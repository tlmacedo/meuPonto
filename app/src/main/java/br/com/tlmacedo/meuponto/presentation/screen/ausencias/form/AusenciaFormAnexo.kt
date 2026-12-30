package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.dicaObservacaoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloObservacaoRes
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File

/**
 * Modelo que o Coil carrega para o comprovante: URI de conteúdo ou arquivo, caminho absoluto, ou nome de arquivo
 * guardado em `filesDir/comprovantes`. Uma regra só, usada no cartão e na tela cheia.
 */
internal fun modeloDoComprovante(context: Context, uri: String): Any = when {
    uri.startsWith("content://") || uri.startsWith("file://") -> uri
    uri.startsWith("/") -> File(uri)
    else -> File(context.filesDir, "comprovantes/$uri")
}

/**
 * Cartão do motivo/observação (campo de texto padrão) e, nos tipos que aceitam anexo, do comprovante: miniatura com
 * ver, trocar e remover, ou os botões Câmera e Galeria. O "antes" do anexo usa a linha própria ([MarcaAnterior]),
 * porque o comprovante não é um campo padrão.
 */
@Composable
internal fun CartaoObservacaoEComprovante(uiState: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit) {
    val context = LocalContext.current
    CartaoFormulario {
        CampoTexto(
            valor = uiState.observacao,
            onValorChange = { onAction(AusenciaFormAction.AtualizarObservacao(it)) },
            rotulo = stringResource(uiState.tipo.rotuloObservacaoRes()),
            dica = stringResource(uiState.tipo.dicaObservacaoRes()),
            maxLinhas = 4,
            valorAnterior = uiState.anterior(CampoAusencia.OBSERVACAO),
            modifier = Modifier.fillMaxWidth(),
        )
        if (uiState.permiteAnexo) {
            DivisorDeSecao()
            TituloDeSecao(IconesApp.Anexo, stringResource(R.string.ausencia_anexo_opcional))
            MarcaAnterior(uiState, CampoAusencia.ANEXO)
            val imagem = remember(uiState.imagemUri) { uiState.imagemUri?.let { modeloDoComprovante(context, it) } }
            if (imagem != null) {
                MiniaturaDoComprovante(imagem, onAction)
            } else {
                BotoesDeCaptura(onAction)
            }
        }
    }
}

/** Miniatura do comprovante com os três botões sobre ela (ver em tela cheia, trocar e remover). */
@Composable
private fun MiniaturaDoComprovante(imagem: Any, onAction: (AusenciaFormAction) -> Unit) {
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxWidth()) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(imagem).crossfade(true).build(),
            contentDescription = stringResource(R.string.ausencia_anexo),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { onAction(AusenciaFormAction.AbrirImagemFullScreen) },
            contentScale = ContentScale.Crop,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        ) {
            BotaoSobreImagem(IconesApp.VerImagem, stringResource(R.string.ausencia_ver_tela_cheia)) {
                onAction(AusenciaFormAction.AbrirImagemFullScreen)
            }
            BotaoSobreImagem(IconesApp.Editar, stringResource(R.string.btn_editar)) {
                onAction(AusenciaFormAction.AbrirImagePicker)
            }
            BotaoSobreImagem(IconesApp.Lixeira, stringResource(R.string.foto_excluir), erro = true) {
                onAction(AusenciaFormAction.AbrirDeleteImagemDialog)
            }
        }
    }
}

/** Botão redondo sobre a imagem, com fundo da superfície translúcido para ler em qualquer foto. */
@Composable
private fun BotaoSobreImagem(
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    descricao: String,
    erro: Boolean = false,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), CircleShape),
    ) {
        Icon(
            icone,
            contentDescription = descricao,
            tint = if (erro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Câmera e Galeria lado a lado; com fonte grande (acima de 1.3×) um embaixo do outro, para o rótulo não quebrar no
 * meio da palavra ("Câm|era", visto na captura a 2.0×).
 */
@Composable
private fun BotoesDeCaptura(onAction: (AusenciaFormAction) -> Unit) {
    val camera: @Composable (Modifier) -> Unit = { modificador ->
        BotaoSecundario(
            texto = stringResource(R.string.ausencia_camera),
            onClick = { onAction(AusenciaFormAction.AbrirCamera) },
            icone = IconesApp.Camera,
            modifier = modificador,
        )
    }
    val galeria: @Composable (Modifier) -> Unit = { modificador ->
        BotaoSecundario(
            texto = stringResource(R.string.ausencia_galeria),
            onClick = { onAction(AusenciaFormAction.AbrirGaleria) },
            icone = IconesApp.Imagem,
            modifier = modificador,
        )
    }
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            camera(Modifier.fillMaxWidth())
            galeria(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            camera(Modifier.weight(1f))
            galeria(Modifier.weight(1f))
        }
    }
}
