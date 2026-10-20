// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/DocumentoPdfPreview.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.presentation.components.theme.safeDialogBounds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val LARGURA_MAXIMA_PX = 1600

/**
 * Pré-visualização simples de um PDF: páginas renderizadas sob demanda (só as visíveis, com
 * cache pequeno) e o `PdfRenderer` é fechado ao sair. Oferece compartilhar e abrir no leitor.
 */
@Composable
fun DocumentoPdfPreview(
    titulo: String,
    subtitulo: String?,
    arquivo: File,
    aoCompartilhar: () -> Unit,
    aoAbrirNoLeitor: () -> Unit,
    aoFechar: () -> Unit,
    // Ponto de injeção das capturas JVM (o PdfRenderer real não roda no Robolectric).
    abrirFonte: (File) -> FontePaginasPdf<Bitmap>? = { PdfRendererFonte.abrir(it) }
) {
    // Fonte aberta fora da thread principal; null com `falhou` = PDF que não abre.
    var cache by remember(arquivo) { mutableStateOf<CachePaginasPdf<Bitmap>?>(null) }
    var falhou by remember(arquivo) { mutableStateOf(false) }

    // Abre e fecha a fonte no mesmo efeito: se a prévia sair enquanto o PDF ainda abre, a abertura
    // termina (não cancelável) e o finally fecha a fonte, sem vazar o PdfRenderer.
    LaunchedEffect(arquivo) {
        var aberta: CachePaginasPdf<Bitmap>? = null
        try {
            val fonte = withContext(Dispatchers.IO + NonCancellable) { abrirFonte(arquivo) }
            if (fonte == null) {
                falhou = true
            } else {
                aberta = CachePaginasPdf(fonte, capacidade = 4)
                cache = aberta
            }
            awaitCancellation()
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { aberta?.fechar() }
        }
    }

    Dialog(
        onDismissRequest = aoFechar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
                .safeDialogBounds(horizontal = 12.dp, vertical = 12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titulo,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (!subtitulo.isNullOrBlank()) {
                            Text(
                                text = subtitulo,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = aoFechar, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar")
                    }
                }
                HorizontalDivider()

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val paginas = cache
                    when {
                        falhou -> Text(
                            text = "Não foi possível exibir este PDF. Tente abri-lo no leitor.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )

                        paginas == null -> CircularProgressIndicator()

                        else -> ListaDePaginas(paginas)
                    }
                }

                HorizontalDivider()
                // Empilhados: lado a lado "Compartilhar" quebrava no meio da palavra em telas de 360dp.
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = aoCompartilhar,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Compartilhar")
                    }
                    Button(
                        onClick = aoAbrirNoLeitor,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir no leitor")
                    }
                }
            }
        }
    }
}

@Composable
private fun ListaDePaginas(cache: CachePaginasPdf<Bitmap>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(List(cache.quantidade) { it }) { indice, _ ->
            PaginaPdf(cache, indice)
        }
    }
}

@Composable
private fun PaginaPdf(cache: CachePaginasPdf<Bitmap>, indice: Int) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val larguraPx = with(LocalDensity.current) { maxWidth.roundToPx() }
            .coerceIn(1, LARGURA_MAXIMA_PX)
        // Só roda quando a página entra na tela (item da LazyColumn); sai da composição ao rolar.
        val resultado by produceState<ResultadoPagina<Bitmap>?>(initialValue = null, cache, indice, larguraPx) {
            value = withContext(Dispatchers.IO) { cache.carregar(indice, larguraPx) }
        }
        val pagina = (resultado as? ResultadoPagina.Ok)?.valor
        val descricao = "Página ${indice + 1} de ${cache.quantidade}"
        if (resultado is ResultadoPagina.Erro) {
            // Erro da página (ex.: sem memória): mensagem no lugar do indicador eterno.
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (resultado as ResultadoPagina.Erro).mensagem,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        } else if (pagina != null) {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    bitmap = pagina.asImageBitmap(),
                    contentDescription = descricao,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(0.707f),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
        }
    }
}
