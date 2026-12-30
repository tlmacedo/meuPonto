package br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.tipoPontoRotuloRes
import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.criarIntentCompartilhamento
import br.com.tlmacedo.meuponto.presentation.util.prepararArquivoParaCompartilhar
import br.com.tlmacedo.meuponto.util.foto.ExifDataWriter
import br.com.tlmacedo.meuponto.util.foto.FotoExifMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Metadados EXIF gravados no arquivo ao compartilhar um comprovante. */
internal fun metadataDoComprovante(
    foto: FotoComprovante,
    nomeFuncionario: String?,
    nomeEmpresa: String?
): FotoExifMetadata {
    // Texto gravado no arquivo (EXIF): fica em português fixo, com `tipoPontoDescricao` (C-88).
    val descricao = "Comprovante de ponto - ${foto.tipoPontoDescricao} - " +
            "${foto.dataFormatada} ${foto.horaFormatada}" +
            (nomeEmpresa?.let { " - $it" } ?: "")

    return FotoExifMetadata(
        userComment = "ponto:${foto.pontoId};emprego:${foto.empregoId}",
        description = descricao,
        artist = nomeFuncionario,
        copyright = nomeEmpresa
    )
}

/**
 * Detalhe do comprovante como diálogo (folha de 28dp) sobre a lista: foto, linhas finas de chave/valor e ações
 * (compartilhar, excluir em vermelho, Fechar).
 */
@Composable
internal fun ComprovanteDetalhe(
    foto: FotoComprovante,
    nomeFuncionario: String?,
    nomeEmpresa: String?,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val assuntoCompartilhamento = stringResource(R.string.config_comprovante_de_ponto)
    val tituloCompartilhamento = stringResource(R.string.config_compartilhar_comprovante)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                Text(
                    text = stringResource(R.string.config_comprovante_data_hora, foto.dataFormatada, foto.horaFormatada),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            IconesApp.Imagem, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LocalImage(
                            imagePath = File(File(context.filesDir, "comprovantes"), foto.fotoPath).absolutePath,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Só as linhas, com rolagem se a fonte grande não couber.
                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    LinhaDoDetalhe(stringResource(R.string.config_hora), foto.horaFormatada, primeira = true)
                    LinhaDoDetalhe(stringResource(R.string.config_tipo), stringResource(foto.tipoPontoRotuloRes()))
                    if (foto.temObservacao) LinhaDoDetalhe(stringResource(R.string.config_obs), foto.observacao ?: "")
                    foto.nsr?.let { LinhaDoDetalhe("NSR", it) }
                    LinhaDoDetalhe(stringResource(R.string.config_tamanho), foto.fotoTamanhoFormatado)
                    if (foto.temLocalizacao) {
                        LinhaDoDetalhe(stringResource(R.string.config_local), foto.enderecoFormatado ?: foto.coordenadasFormatadas ?: "")
                    }
                    LinhaDoDetalhe(
                        stringResource(R.string.config_status),
                        stringResource(if (foto.sincronizadoNuvem) R.string.config_sincronizado else R.string.config_local_apenas)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val original = File(File(context.filesDir, "comprovantes"), foto.fotoPath)
                                val arquivo = withContext(Dispatchers.IO) {
                                    prepararArquivoParaCompartilhar(
                                        context, original, ExifDataWriter(),
                                        metadataDoComprovante(foto, nomeFuncionario, nomeEmpresa)
                                    )
                                }
                                val intent = criarIntentCompartilhamento(context, arquivo, assuntoCompartilhamento)
                                context.startActivity(Intent.createChooser(intent, tituloCompartilhamento))
                            }
                        }
                    ) {
                        Icon(IconesApp.Compartilhar, contentDescription = stringResource(R.string.config_compartilhar), tint = acentoSecundario())
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            IconesApp.Lixeira, contentDescription = stringResource(R.string.config_excluir),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    BotaoTexto(texto = stringResource(R.string.config_fechar), onClick = onDismiss)
                }
            }
        }
    }
}

/** Linha fina: rótulo à esquerda, valor à direita, separada da anterior por linha fina. */
@Composable
private fun LinhaDoDetalhe(rotulo: String, valor: String, primeira: Boolean = false) {
    if (!primeira) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
