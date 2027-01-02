// app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/LocalizacaoModal.kt

package br.com.tlmacedo.meuponto.presentation.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.theme.FolhaInferiorContainer
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Acima desta escala de fonte, rótulo e valor ficam um sobre o outro. */
private const val FONTE_PARA_EMPILHAR = 1.3f

/**
 * Folha com a localização de um registro de ponto: endereço (só quando gravado), coordenadas e o atalho para o
 * mapa. Somente leitura. Sai pelo X, deslizando, tocando fora ou pelo voltar (decisão 11 do lote 1: sem "Fechar").
 *
 * @param ponto Ponto com localização a ser exibida
 * @param tipoPonto Entrada ou saída, calculado pela posição do ponto no dia
 * @param onDismiss Callback ao fechar a folha
 *
 * @author Thiago
 * @since 7.2.0
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalizacaoModal(
    ponto: Ponto,
    tipoPonto: TipoPonto,
    onDismiss: () -> Unit
) {
    ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        LocalizacaoConteudo(ponto = ponto, tipoPonto = tipoPonto, onDismiss = onDismiss)
    }
}

/** Conteúdo da folha, fora da janela, para os testes. */
@Composable
internal fun LocalizacaoConteudo(
    ponto: Ponto,
    tipoPonto: TipoPonto,
    onDismiss: () -> Unit
) {
    val contexto = LocalContext.current
    val latitude = ponto.latitude
    val longitude = ponto.longitude
    val rotuloNoMapa = stringResource(R.string.comp_rotulo_no_mapa)

    FolhaInferiorContainer(
        header = { CabecalhoLocalizacao(ponto, tipoPonto, onDismiss) },
        footer = {
            if (latitude != null && longitude != null) {
                BotaoPrincipal(
                    texto = stringResource(R.string.comp_abrir_no_google_maps),
                    onClick = { abrirNoMapa(contexto, latitude, longitude, rotuloNoMapa) },
                    icone = IconesApp.Mapa,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                )
            }
        }
    ) {
        if (latitude != null && longitude != null) {
            CartaoCoordenadas(ponto.endereco, latitude, longitude)
        } else {
            SemLocalizacao()
        }
    }
}

/** Ícone, título, data e X. Com fonte muito grande o título desce para a largura toda, sem disputar com o X. */
@Composable
private fun CabecalhoLocalizacao(ponto: Ponto, tipoPonto: TipoPonto, onDismiss: () -> Unit) {
    if (LocalAdaptiveInfo.current.isVeryLargeFont) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconeEmCirculo(icone = IconesApp.Local)
                BotaoFecharLocalizacao(onDismiss)
            }
            TitulosLocalizacao(ponto, tipoPonto)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconeEmCirculo(icone = IconesApp.Local)
            TitulosLocalizacao(ponto, tipoPonto, Modifier.weight(1f))
            BotaoFecharLocalizacao(onDismiss)
        }
    }
}

@Composable
private fun TitulosLocalizacao(ponto: Ponto, tipoPonto: TipoPonto, modifier: Modifier = Modifier) {
    val formatoHora = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formatoData = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    Column(modifier = modifier) {
        Text(
            text = stringResource(tituloLocalizacaoRes(tipoPonto)),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${ponto.hora.format(formatoHora)} • ${ponto.dataHora.format(formatoData)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BotaoFecharLocalizacao(onDismiss: () -> Unit) {
    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = IconesApp.Fechar,
            contentDescription = stringResource(R.string.comp_fechar),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CartaoCoordenadas(endereco: String?, latitude: Double, longitude: Double) {
    val empilhar = LocalDensity.current.fontScale > FONTE_PARA_EMPILHAR
    CartaoNeutro {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Decisão 12: o endereço só aparece quando foi gravado. É texto longo, por isso fica sempre empilhado.
            if (!endereco.isNullOrBlank()) {
                LinhaLocalizacao(stringResource(R.string.comp_endereco), endereco, empilhar = true)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            LinhaLocalizacao(stringResource(R.string.comp_rotulo_latitude), formatarCoordenada(latitude), empilhar)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaLocalizacao(stringResource(R.string.comp_rotulo_longitude), formatarCoordenada(longitude), empilhar)
        }
    }
}

/** Rótulo e valor, lidos juntos pelo leitor de tela. */
@Composable
private fun LinhaLocalizacao(rotulo: String, valor: String, empilhar: Boolean) {
    val textoRotulo: @Composable () -> Unit = {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    val textoValor: @Composable () -> Unit = {
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    val juntos = Modifier
        .fillMaxWidth()
        .semantics(mergeDescendants = true) {}
    if (empilhar) {
        Column(modifier = juntos) {
            textoRotulo()
            textoValor()
        }
    } else {
        Row(
            modifier = juntos,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            textoRotulo()
            textoValor()
        }
    }
}

/** Ponto sem coordenadas. A Home não abre a folha nesse caso; o estado fica como proteção. */
@Composable
private fun SemLocalizacao() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = IconesApp.LocalDesligado,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = stringResource(R.string.comp_localizacao_nao_disponivel),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.comp_este_registro_nao_possui_dados_de),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Uma frase inteira por tipo: montar "da " + tipo não funciona em outros idiomas (C-88). */
@StringRes
private fun tituloLocalizacaoRes(tipoPonto: TipoPonto): Int = when (tipoPonto) {
    TipoPonto.ENTRADA -> R.string.comp_localizacao_da_entrada
    TipoPonto.SAIDA -> R.string.comp_localizacao_da_saida
}

/** Coordenada com 6 casas e ponto decimal, seja qual for o idioma: é o formato que os mapas aceitam colado. */
internal fun formatarCoordenada(valor: Double): String = "%.6f".format(Locale.ROOT, valor)

/**
 * Endereço `geo:` com o marcador nomeado. O rótulo é codificado porque pode ter espaço ou acento; os parênteses são
 * trocados à parte, já que [Uri.encode] não mexe neles e aqui eles delimitam o rótulo.
 */
internal fun uriDoMapa(latitude: Double, longitude: Double, rotulo: String): Uri {
    val lat = formatarCoordenada(latitude)
    val lon = formatarCoordenada(longitude)
    val nome = Uri.encode(rotulo).replace("(", "%28").replace(")", "%29")
    return Uri.parse(textoTecnico("geo:$lat,$lon?q=$lat,$lon($nome)"))
}

/** O mesmo lugar no site do Google Maps, para aparelho sem o aplicativo. */
internal fun uriDoNavegador(latitude: Double, longitude: Double): Uri =
    Uri.parse("https://www.google.com/maps?q=${formatarCoordenada(latitude)},${formatarCoordenada(longitude)}")

/** Abre no Google Maps; sem o app instalado, abre o mapa no navegador. */
private fun abrirNoMapa(contexto: Context, latitude: Double, longitude: Double, rotulo: String) {
    val noApp = Intent(Intent.ACTION_VIEW, uriDoMapa(latitude, longitude, rotulo))
        .setPackage("com.google.android.apps.maps")
    if (noApp.resolveActivity(contexto.packageManager) != null) {
        contexto.startActivity(noApp)
    } else {
        contexto.startActivity(Intent(Intent.ACTION_VIEW, uriDoNavegador(latitude, longitude)))
    }
}
