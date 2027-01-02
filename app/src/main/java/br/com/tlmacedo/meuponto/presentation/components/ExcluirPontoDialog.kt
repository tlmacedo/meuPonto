// app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ExcluirPontoDialog.kt

package br.com.tlmacedo.meuponto.presentation.components

import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import java.time.format.DateTimeFormatter

/** Mínimo de letras do motivo, contadas sem os espaços das pontas (mesma conta na validação e no contador). */
private const val MINIMO_MOTIVO = 5

/**
 * Máximo de caracteres do motivo. O texto vai para o estado salvo da tela (C-149), que tem tamanho limitado pelo
 * Android: um texto enorme colado ali derrubaria o app. O excesso é cortado sem aviso.
 */
private const val MAXIMO_MOTIVO = 500

/** Linhas que o campo do motivo mostra vazio: a altura do mockup aprovado (84dp) em linhas do app. */
private const val LINHAS_MOTIVO = 3

/** Acima desta escala de fonte, a hora desce para baixo da data em vez de disputar a linha. */
private const val FONTE_PARA_EMPILHAR = 1.3f

/**
 * Altura de tela, em dp, a partir da qual a janela encolhe com o teclado. Separa os retratos medidos (780dp ou mais)
 * das paisagens medidas (411dp ou menos), onde encolher esconde o campo do motivo.
 */
private const val ALTURA_MINIMA_PARA_ENCOLHER = 480

/**
 * Janela de confirmação para mover um registro de ponto para a Lixeira.
 *
 * Exige um motivo, que fica na auditoria. Durante a exclusão nada fecha a janela.
 *
 * @param ponto Ponto a ser excluído
 * @param tipoDescricao Descrição do tipo (Entrada/Saída) - calculada dinamicamente pelo índice
 * @param onDismiss Callback ao fechar/cancelar
 * @param onConfirmar Callback ao confirmar exclusão (recebe o motivo, sem espaços nas pontas)
 * @param isDeleting Se está processando a exclusão
 *
 * @author Thiago
 * @since 7.2.0
 */
@Composable
fun ExclusaoModal(
    ponto: Ponto,
    tipoDescricao: String,
    onDismiss: () -> Unit,
    onConfirmar: (motivo: String) -> Unit,
    isDeleting: Boolean = false
) {
    // C-149: sobrevive ao giro da tela. A chave por ponto impede que um motivo guardado de outro ponto (processo
    // encerrado com a janela aberta) reapareça aqui e vá para a auditoria errada.
    var motivo by key(ponto.id) { rememberSaveable { mutableStateOf("") } }
    val motivoLimpo = motivo.trim()

    ThemedAlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.comp_mover_para_a_lixeira_pergunta),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            JanelaEncolheComTeclado()
            ExclusaoConteudo(
                ponto = ponto,
                tipoDescricao = tipoDescricao,
                motivo = motivo,
                onMotivoChange = { motivo = limitarMotivo(it) },
                habilitado = !isDeleting
            )
        },
        confirmButton = {
            BotaoPerigo(
                texto = stringResource(R.string.comp_mover),
                onClick = { onConfirmar(motivoLimpo) },
                enabled = motivoLimpo.length >= MINIMO_MOTIVO && !isDeleting
            )
        },
        dismissButton = {
            BotaoTexto(texto = stringResource(R.string.comp_cancelar), onClick = onDismiss, enabled = !isDeleting)
        }
    )
}

/**
 * O teclado não pode cobrir Cancelar e Mover: com ele aberto, a janela encolhe e só o meio rola.
 *
 * Sem este pedido vale o do tema de janelas do Android, `ADJUST_PAN`, que desloca a janela sem diminuí-la. A 360dp com
 * fonte 2,0× ela ocupa a tela toda: o título saía pelo topo e os botões ficavam atrás do teclado.
 *
 * Em tela baixa (paisagem) fica o deslocamento, porque encolher esconde o campo: medido no aparelho em 2027-01-02, a
 * 411dp de altura sobravam só o título e os botões, e a pessoa digitava sem ver. Girar recria a tela e a janela; se a
 * janela sobreviver a uma mudança de configuração, o modo que ela tinha é devolvido.
 *
 * Chame de dentro da janela, porque fora dela a `View` é a da tela.
 *
 * Por que `ADJUST_RESIZE`, obsoleto, ainda vale aqui (fontes do Android 16): com `targetSdk` 36 no Android 15 ou mais
 * novo, `PhoneWindow.generateLayout` força `decorFitsSystemWindows = false` também nesta janela, então não é ele que a
 * redimensiona. Quem age é `ViewRootImpl.adjustLayoutParamsForCompatibility`: a janela flutuante ainda ajusta as barras
 * do sistema e, com `ADJUST_RESIZE`, o teclado é somado aos `fitInsetsTypes` dela.
 *
 * Prevenção de regressão: não troque por `imePadding` no conteúdo. Aqui dentro ele mede só o pedaço da janela que o
 * teclado cobre, e esse pedaço muda quando a janela muda de tamanho.
 */
@Composable
private fun JanelaEncolheComTeclado() {
    val janela = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    // Lido uma vez por janela, antes do primeiro pedido: depois dele, o valor lido já seria o nosso.
    val ajusteOriginal = remember(janela) {
        janela.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
    }
    val encolhe = LocalConfiguration.current.screenHeightDp >= ALTURA_MINIMA_PARA_ENCOLHER
    SideEffect {
        val atual = janela.attributes.softInputMode
        @Suppress("DEPRECATION")
        val ajuste = if (encolhe) WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE else ajusteOriginal
        val desejado = (atual and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or ajuste
        if (atual != desejado) janela.setSoftInputMode(desejado)
    }
}

/**
 * Corta em [MAXIMO_MOTIVO] sem partir um par substituto (o caractere que ocupa duas posições do texto, como um emoji
 * simples). Só isso: emoji composto com ZWJ, bandeira ou letra com acento combinante ainda podem ficar pela metade.
 */
private fun limitarMotivo(texto: String): String {
    val cortado = texto.take(MAXIMO_MOTIVO)
    return if (cortado.lastOrNull()?.isHighSurrogate() == true) cortado.dropLast(1) else cortado
}

/** Meio da janela: rola quando não cabe (fonte grande, teclado aberto), e os botões continuam à vista. */
@Composable
internal fun ExclusaoConteudo(
    ponto: Ponto,
    tipoDescricao: String,
    motivo: String,
    onMotivoChange: (String) -> Unit,
    habilitado: Boolean
) {
    val letras = motivo.trim().length
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CartaoPontoExcluido(ponto, tipoDescricao)

        Text(
            text = stringResource(R.string.comp_voce_pode_restaurar_este_registro_pela),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CampoTexto(
            valor = motivo,
            onValorChange = onMotivoChange,
            rotulo = stringResource(R.string.comp_motivo_da_exclusao),
            ajuda = stringResource(R.string.comp_motivo_exclusao_ajuda),
            erro = if (motivo.isNotEmpty() && letras < MINIMO_MOTIVO) {
                stringResource(R.string.comp_minimo_de_5_caracteres_5, letras)
            } else {
                null
            },
            habilitado = habilitado,
            maxLinhas = 4,
            linhasMinimas = LINHAS_MOTIVO,
            // Campo de várias linhas: o Enter quebra a linha, como na observação do registro.
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Default
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Tipo, data e hora do ponto, sem vermelho: o perigo fica só no botão Mover. */
@Composable
private fun CartaoPontoExcluido(ponto: Ponto, tipoDescricao: String) {
    val formatoHora = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formatoData = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val empilhar = LocalDensity.current.fontScale > FONTE_PARA_EMPILHAR
    val hora: @Composable () -> Unit = {
        Text(
            text = ponto.hora.format(formatoHora),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    CartaoNeutro {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
        ) {
            Text(
                text = tipoDescricao,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = ponto.dataHora.format(formatoData),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (empilhar) hora()
        }
        if (!empilhar) {
            Column(modifier = Modifier.padding(end = 16.dp)) { hora() }
        }
    }
}
