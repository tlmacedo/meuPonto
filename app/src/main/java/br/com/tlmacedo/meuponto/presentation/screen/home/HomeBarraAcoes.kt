// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeBarraAcoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.presentation.components.BotaoRegistroBarra
import br.com.tlmacedo.meuponto.presentation.components.ads.AdBannerHost
import br.com.tlmacedo.meuponto.presentation.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext

private val diaMes = DateTimeFormatter.ofPattern("dd/MM")
private val diaMesAno = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val horaCompleta = DateTimeFormatter.ofPattern("HH:mm:ss")

/** Em dia passado o registro é manual: o botão diz o dia no lugar do relógio. */
internal fun textoNoDia(res: Resources, data: LocalDate, hoje: LocalDate): String? = when {
    !data.isBefore(hoje) -> null
    data.year == hoje.year -> res.getString(R.string.home_no_dia, data.format(diaMes))
    else -> res.getString(R.string.home_no_dia, data.format(diaMesAno))
}

/**
 * Pé fixo da Home: anúncio (quando houver) e, 8dp abaixo, "+" e botão de ponto, com o respiro da tela
 * (um pouco mais largo que os cartões, para o rótulo e o relógio caberem em 360dp). Em dois painéis ocupa
 * só o painel esquerdo.
 */
@Composable
internal fun HomeBarraAcoes(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    menuAberto: Boolean,
    onAlternarMenu: () -> Unit,
) {
    val adaptive = LocalAdaptiveInfo.current
    val doisPaineis = modoPainelHome(adaptive) == ModoPainelHome.DoisPaineis
    val margem = adaptive.screenHorizontalPadding

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        // O AdBannerHost pede o ViewModel antes de olhar a flag: só monta com propaganda ligada.
        if (BuildConfig.PROPAGANDA_HABILITADA) AdBannerHost()
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxWidth().padding(horizontal = margem, vertical = 8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(adaptive.cardSpacing),
                modifier = Modifier
                    .widthIn(max = adaptive.contentMaxWidth(TipoConteudo.Painel))
                    .fillMaxWidth()
            ) {
                Acoes(
                    uiState, onAction, menuAberto, onAlternarMenu,
                    Modifier.weight(if (doisPaineis) PESO_PAINEL_ESQUERDO else 1f)
                )
                if (doisPaineis) Spacer(Modifier.weight(1f - PESO_PAINEL_ESQUERDO))
            }
        }
    }
}

@Composable
private fun Acoes(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    menuAberto: Boolean,
    onAlternarMenu: () -> Unit,
    modifier: Modifier,
) {
    val hora = rememberHoraAtualSegundoASegundo()
    val noDia = textoNoDia(LocalContext.current.resources, uiState.dataSelecionada, LocalDate.now())
    val indisponivel = stringResource(R.string.home_indisponivel)
    // IntrinsicSize: o "+" acompanha a altura do botão quando o texto quebra.
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.height(IntrinsicSize.Min)
    ) {
        Surface(
            onClick = onAlternarMenu,
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
            modifier = Modifier.width(56.dp).fillMaxHeight()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (menuAberto) IconesApp.Fechar else IconesApp.Adicionar,
                    contentDescription = if (menuAberto) stringResource(R.string.home_fechar_menu) else stringResource(R.string.home_adicionar)
                )
            }
        }
        BotaoRegistroBarra(
            proximo = uiState.proximoTipo,
            valor = {
                when {
                    !uiState.podeRegistrarPonto -> indisponivel
                    else -> noDia ?: hora.value.format(horaCompleta)
                }
            },
            onClick = { onAction(HomeAction.RegistrarPontoAgora) },
            habilitado = uiState.podeRegistrarPonto,
            modifier = Modifier.weight(1f)
        )
    }
}
