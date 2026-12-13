// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/AplicarDataInicial.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.LocalDate

/**
 * Seleciona na Home a data com que ela foi aberta (ex.: toque num dia do Histórico), uma vez só.
 * A marca é salva com a tela: voltar de outra tela não desfaz o "ir para hoje" (C-63).
 */
@Composable
internal fun AplicarDataInicial(dataInicial: String?, onAplicar: (LocalDate) -> Unit) {
    var aplicada by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(dataInicial) {
        if (dataInicial != null && dataInicial != aplicada) {
            aplicada = dataInicial
            onAplicar(LocalDate.parse(dataInicial))
        }
    }
}
