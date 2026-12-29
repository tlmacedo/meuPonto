// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/DocumentosFeriasContent.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** De onde vem o arquivo que o usuário quer adicionar. */
enum class OrigemDocumento { DIGITALIZAR, FOTO, IMPORTAR }

private const val LIMITE_NOME = 60
private val TAMANHO_MINIATURA = 56.dp

/**
 * Conteúdo puro da janela de documentos das férias (sem ViewModel nem Android além de bitmaps),
 * para poder ser capturado em testes de captura. As ações que dependem de Activity (câmera,
 * escaneador, seletor de arquivos) são tratadas por quem hospeda, via [aoEscolherOrigem].
 *
 * @param resolverArquivo devolve o arquivo do documento para a miniatura; `null` mostra só o ícone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentosFeriasContent(
    uiState: DocumentosFeriasUiState,
    resolverArquivo: (DocumentoFerias) -> File? = { null },
    aoEscolherOrigem: (OrigemDocumento) -> Unit,
    aoConfirmarTipo: (TipoDocumentoFerias, String?) -> Unit,
    aoCancelarTipo: () -> Unit,
    aoAbrirDocumento: (DocumentoFerias) -> Unit,
    aoExcluirDocumento: (DocumentoFerias) -> Unit,
    aoConsumirMensagem: () -> Unit,
    modifier: Modifier = Modifier
) {
    var origemAberta by remember { mutableStateOf(false) }
    var excluindo by remember { mutableStateOf<DocumentoFerias?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(uiState.mensagem) {
        uiState.mensagem?.let {
            snackbar.showSnackbar(it)
            aoConsumirMensagem()
        }
    }

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        // Com fonte grande o botão desce para a linha de baixo em vez de espremer o título (que quebrava no meio da palavra).
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(TextosDocumentosFerias.TITULO_JANELA),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 12.dp).align(Alignment.CenterVertically).semantics { heading() }
            )
            FilledTonalButton(
                onClick = { origemAberta = true },
                enabled = !uiState.adicionando,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                if (uiState.adicionando) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(IconesApp.Adicionar, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (uiState.adicionando) R.string.ferias_docs_salvando else R.string.btn_adicionar))
            }
        }

        Spacer(Modifier.size(12.dp))

        when {
            uiState.carregando -> Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            uiState.documentos.isEmpty() -> EstadoVazio()

            // weight(fill = false): a lista cede espaço, para a mensagem de erro (snackbar) sempre aparecer.
            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.documentos, key = { it.id }) { doc ->
                    LinhaDocumento(
                        doc = doc,
                        arquivo = resolverArquivo(doc),
                        aoAbrir = { aoAbrirDocumento(doc) },
                        aoExcluir = { excluindo = doc }
                    )
                }
            }
        }

        SnackbarHost(hostState = snackbar)
        Spacer(Modifier.size(16.dp))
    }

    if (origemAberta) {
        DialogoOrigem(
            aoEscolher = {
                origemAberta = false
                aoEscolherOrigem(it)
            },
            aoCancelar = { origemAberta = false }
        )
    }

    uiState.pendente?.let { pendente ->
        DialogoTipoENome(
            tipoSugerido = pendente.tipoSugerido,
            aoConfirmar = aoConfirmarTipo,
            aoCancelar = aoCancelarTipo
        )
    }

    excluindo?.let { doc ->
        ThemedAlertDialog(
            onDismissRequest = { excluindo = null },
            title = { Text(stringResource(R.string.ferias_docs_excluir_documento)) },
            text = { Text(TextosDocumentosFerias.confirmacaoExcluir(LocalContext.current.resources, doc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        excluindo = null
                        aoExcluirDocumento(doc)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.btn_excluir), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { excluindo = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }
}

@Composable
private fun EstadoVazio() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = IconesApp.Documento,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = stringResource(TextosDocumentosFerias.MENSAGEM_VAZIA),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LinhaDocumento(
    doc: DocumentoFerias,
    arquivo: File?,
    aoAbrir: () -> Unit,
    aoExcluir: () -> Unit
) {
    val res = LocalContext.current.resources
    val descricaoAcessivel = TextosDocumentosFerias.descricaoAcessivel(res, doc)
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // A área de abrir é uma só para o leitor de tela (descrição completa); o excluir é separado.
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 72.dp)
                    .clickable(role = Role.Button, onClick = aoAbrir)
                    .semantics(mergeDescendants = true) {
                        contentDescription = descricaoAcessivel
                    }
                    .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniaturaDocumento(doc, arquivo)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = TextosDocumentosFerias.tituloDocumento(res, doc),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Tipo e formato em texto: não depende só de cor nem só do ícone.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = doc.tipo.icone(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            // Sem limite de linhas: a data (no fim) nunca pode ser cortada com fonte grande.
                            text = TextosDocumentosFerias.detalhesDocumento(res, doc),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(onClick = aoExcluir, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = IconesApp.Lixeira,
                    contentDescription = stringResource(R.string.ferias_docs_excluir_rotulo, TextosDocumentosFerias.tituloDocumento(res, doc)),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun TipoDocumentoFerias.icone(): ImageVector = when (this) {
    TipoDocumentoFerias.AVISO_FERIAS -> IconesApp.Documento
    TipoDocumentoFerias.RECIBO_FERIAS -> IconesApp.Comprovante
    TipoDocumentoFerias.OUTRO -> IconesApp.Anexo
}

/** Miniatura carregada de forma preguiçosa (só quando a linha entra na tela); PDF mostra o ícone. */
@Composable
private fun MiniaturaDocumento(doc: DocumentoFerias, arquivo: File?) {
    val bitmap by produceState<Bitmap?>(initialValue = null, doc.id, arquivo) {
        value = if (doc.ehPdf || arquivo == null) null else {
            withContext(Dispatchers.IO) { decodificarMiniatura(arquivo, 160) }
        }
    }
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(TAMANHO_MINIATURA).clearAndSetSemantics { }
    ) {
        val imagem = bitmap
        if (imagem != null) {
            Image(
                bitmap = imagem.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(TAMANHO_MINIATURA)
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (doc.ehPdf) IconesApp.Pdf else IconesApp.Imagem,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

/** Decodifica já reduzida (inSampleSize) para a lista não gastar memória com fotos grandes. */
internal fun decodificarMiniatura(arquivo: File, ladoPx: Int): Bitmap? = try {
    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(arquivo.absolutePath, limites)
    var amostra = 1
    while (limites.outWidth / (amostra * 2) >= ladoPx && limites.outHeight / (amostra * 2) >= ladoPx) {
        amostra *= 2
    }
    BitmapFactory.decodeFile(
        arquivo.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = amostra }
    )
} catch (e: Exception) {
    null
}

@Composable
private fun DialogoOrigem(aoEscolher: (OrigemDocumento) -> Unit, aoCancelar: () -> Unit) {
    ThemedAlertDialog(
        onDismissRequest = aoCancelar,
        title = { Text(stringResource(R.string.ferias_docs_adicionar)) },
        text = {
            Column {
                OpcaoOrigem(IconesApp.Escanear, stringResource(R.string.ferias_docs_digitalizar)) {
                    aoEscolher(OrigemDocumento.DIGITALIZAR)
                }
                OpcaoOrigem(IconesApp.Camera, stringResource(R.string.ferias_docs_tirar_foto)) { aoEscolher(OrigemDocumento.FOTO) }
                OpcaoOrigem(IconesApp.ImportarArquivo, stringResource(R.string.ferias_docs_importar)) {
                    aoEscolher(OrigemDocumento.IMPORTAR)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = aoCancelar, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.btn_cancelar)) }
        }
    )
}

@Composable
private fun OpcaoOrigem(icone: ImageVector, texto: String, aoClicar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = aoClicar)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun DialogoTipoENome(
    tipoSugerido: TipoDocumentoFerias,
    aoConfirmar: (TipoDocumentoFerias, String?) -> Unit,
    aoCancelar: () -> Unit
) {
    var tipo by remember(tipoSugerido) { mutableStateOf(tipoSugerido) }
    var nome by remember { mutableStateOf("") }

    ThemedAlertDialog(
        onDismissRequest = aoCancelar,
        title = { Text(stringResource(R.string.ferias_docs_que_documento)) },
        text = {
            Column {
                Column(modifier = Modifier.selectableGroup()) {
                    TipoDocumentoFerias.entries.forEach { opcao ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = tipo == opcao,
                                    role = Role.RadioButton,
                                    onClick = { tipo = opcao }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tipo == opcao, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Icon(opcao.icone(), contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(opcao.rotuloRes()), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                Spacer(Modifier.size(8.dp))
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it.take(LIMITE_NOME) },
                    label = { Text(stringResource(R.string.ferias_docs_nome_opcional)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { aoConfirmar(tipo, nome.trim().ifEmpty { null }) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.btn_salvar)) }
        },
        dismissButton = {
            TextButton(onClick = aoCancelar, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.btn_cancelar)) }
        }
    )
}
