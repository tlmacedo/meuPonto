package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import java.time.LocalDate
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Diálogo "Novo evento de saldo". Os campos de data, saldo (duração) e justificativa são da família padrão (C-87):
 * o seletor de data e o de duração abrem de dentro do próprio campo, por isso este diálogo não guarda mais flags
 * de "mostrar seletor". O estado do formulário continua aqui (rememberSaveable) e os campos ficam em
 * [NovoEventoSaldoCampos], sem estado, para poderem ser capturados e testados sozinhos.
 */
@Composable
internal fun NovoEventoSaldoDialog(
    onDismiss: () -> Unit,
    onConfirm: (TipoAjusteSaldo, LocalDate, Int, String) -> Unit,
    hoje: LocalDate = LocalDate.now() // parâmetro só para o teste e a captura fixarem a data
) {
    var tipoSelecionadoName by rememberSaveable { mutableStateOf(TipoAjusteSaldo.MANUAL.name) }
    var dataSelecionada by rememberSaveable { mutableStateOf(hoje) }
    var justificativa by rememberSaveable { mutableStateOf("") }
    var horas by rememberSaveable { mutableStateOf(0) }
    var minutos by rememberSaveable { mutableStateOf(0) }
    var isCredito by rememberSaveable { mutableStateOf(true) }

    val tipoSelecionado = TipoAjusteSaldo.fromName(tipoSelecionadoName)
    val isZeramentoManual = tipoSelecionado == TipoAjusteSaldo.ZERAR_BANCO_MANUAL
    val exigeValor = !isZeramentoManual
    val valorAbsolutoMinutos = horas * 60 + minutos
    val minutosComSinal = when {
        tipoSelecionado == TipoAjusteSaldo.ZERAR_BANCO_MANUAL -> 0
        tipoSelecionado == TipoAjusteSaldo.ABONO -> valorAbsolutoMinutos
        tipoSelecionado == TipoAjusteSaldo.DESCONTO -> -valorAbsolutoMinutos
        isCredito -> valorAbsolutoMinutos
        else -> -valorAbsolutoMinutos
    }

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.config_novo_evento_de_saldo),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            NovoEventoSaldoCampos(
                tipo = tipoSelecionado,
                onTipoChange = { tipo ->
                    tipoSelecionadoName = tipo.name
                    if (tipo == TipoAjusteSaldo.ABONO) isCredito = true
                    if (tipo == TipoAjusteSaldo.DESCONTO) isCredito = false
                },
                data = dataSelecionada,
                onDataChange = { dataSelecionada = it },
                isCredito = isCredito,
                onCreditoChange = { isCredito = it },
                horas = horas,
                minutos = minutos,
                // O campo de duração devolve o total em minutos; o estado do diálogo segue em horas e minutos.
                onDuracaoChange = { total ->
                    horas = total / 60
                    minutos = total % 60
                },
                justificativa = justificativa,
                onJustificativaChange = { justificativa = it },
            )
        },
        // Padrão de botões: criação = "Cancelar" (texto) + "Criar evento" (principal verde).
        confirmButton = {
            BotaoPrincipal(
                texto = stringResource(R.string.config_criar_evento),
                onClick = {
                    onConfirm(
                        tipoSelecionado,
                        dataSelecionada,
                        minutosComSinal,
                        justificativa
                    )
                },
                enabled = justificativa.isNotBlank() &&
                        (!exigeValor || valorAbsolutoMinutos > 0)
            )
        },
        dismissButton = {
            BotaoTexto(texto = stringResource(R.string.config_cancelar), onClick = onDismiss)
        }
    )
}

/** Campos do diálogo de novo evento de saldo (sem estado próprio de formulário). */
@Composable
internal fun NovoEventoSaldoCampos(
    tipo: TipoAjusteSaldo,
    onTipoChange: (TipoAjusteSaldo) -> Unit,
    data: LocalDate,
    onDataChange: (LocalDate) -> Unit,
    isCredito: Boolean,
    onCreditoChange: (Boolean) -> Unit,
    horas: Int,
    minutos: Int,
    onDuracaoChange: (Int) -> Unit,
    justificativa: String,
    onJustificativaChange: (String) -> Unit,
) {
    val exigeValor = tipo != TipoAjusteSaldo.ZERAR_BANCO_MANUAL

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.config_o_evento_sera_registrado_no_banco_de),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Tipo do evento: campo de seleção da família padrão (o menu abre de dentro do próprio campo).
        // Os rótulos são lidos aqui: rotuloDaOpcao não é função de composição.
        val rotulosDosTipos = TipoAjusteSaldo.disponiveisParaUsuario.associateWith { stringResource(it.rotuloRes()) }
        CampoSelecao(
            valorExibido = "${tipo.emoji} ${stringResource(tipo.rotuloRes())}",
            opcoes = TipoAjusteSaldo.disponiveisParaUsuario,
            rotuloDaOpcao = { "${it.emoji} ${rotulosDosTipos.getValue(it)}" },
            onSelecionar = onTipoChange,
            rotulo = stringResource(R.string.config_tipo),
            modifier = Modifier.fillMaxWidth()
        )

        CampoData(
            data = data,
            onDataChange = onDataChange,
            rotulo = stringResource(R.string.config_data_de_inicio_2),
            modifier = Modifier.fillMaxWidth()
        )

        if (exigeValor) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = isCredito,
                    onClick = { onCreditoChange(true) },
                    label = { Text(stringResource(R.string.config_credito_2)) },
                    enabled = tipo != TipoAjusteSaldo.DESCONTO
                )

                FilterChip(
                    selected = !isCredito,
                    onClick = { onCreditoChange(false) },
                    label = { Text(stringResource(R.string.config_debito_2)) },
                    enabled = tipo != TipoAjusteSaldo.ABONO
                )
            }

            // Mesmo limite do seletor antigo (até 999 horas).
            CampoDuracao(
                minutos = horas * 60L + minutos,
                onMinutosChange = { onDuracaoChange(it.toInt()) },
                rotulo = stringResource(R.string.config_saldo_inicial),
                maxHoras = 999,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.config_zerar_banco_manual_e_um_marcador_de),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        CampoTexto(
            valor = justificativa,
            onValorChange = onJustificativaChange,
            rotulo = stringResource(R.string.config_justificativa_obrigatoria),
            // Várias linhas, como o campo antigo: justificativas costumam ser frases.
            maxLinhas = 4,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
