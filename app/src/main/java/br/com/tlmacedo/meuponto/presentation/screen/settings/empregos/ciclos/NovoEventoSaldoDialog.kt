package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import androidx.compose.foundation.layout.size
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import java.time.LocalDate

/**
 * Diálogo "Novo evento de saldo". Os campos de data, saldo (duração) e justificativa são da família padrão (C-87):
 * o seletor de data e o de duração abrem de dentro do próprio campo, por isso este diálogo não guarda mais flags
 * de "mostrar seletor". O estado do formulário continua aqui (rememberSaveable) e os campos ficam em
 * [NovoEventoSaldoCampos], sem estado, para poderem ser capturados e testados sozinhos.
 */
@Composable
internal fun NovoEventoSaldoDialog(
    onDismiss: () -> Unit,
    onConfirm: (TipoAjusteSaldo, LocalDate, Int, String) -> Unit
) {
    var tipoSelecionadoName by rememberSaveable { mutableStateOf(TipoAjusteSaldo.MANUAL.name) }
    var dataSelecionada by rememberSaveable { mutableStateOf(LocalDate.now()) }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Novo evento de saldo",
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
        confirmButton = {
            TextButton(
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
            ) {
                Text("Criar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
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
    var tipoMenuAberto by rememberSaveable { mutableStateOf(false) }
    val exigeValor = tipo != TipoAjusteSaldo.ZERAR_BANCO_MANUAL

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "O evento será registrado no banco de horas e entrará na auditoria.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box {
            OutlinedButton(
                onClick = { tipoMenuAberto = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${tipo.emoji} ${tipo.descricao}",
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = IconesApp.Expandir,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = tipoMenuAberto,
                onDismissRequest = { tipoMenuAberto = false }
            ) {
                TipoAjusteSaldo.disponiveisParaUsuario.forEach { opcao ->
                    DropdownMenuItem(
                        text = { Text("${opcao.emoji} ${opcao.descricao}") },
                        onClick = {
                            tipoMenuAberto = false
                            onTipoChange(opcao)
                        }
                    )
                }
            }
        }

        CampoData(
            data = data,
            onDataChange = onDataChange,
            rotulo = "Data de início",
            modifier = Modifier.fillMaxWidth()
        )

        if (exigeValor) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = isCredito,
                    onClick = { onCreditoChange(true) },
                    label = { Text("Crédito") },
                    enabled = tipo != TipoAjusteSaldo.DESCONTO
                )

                FilterChip(
                    selected = !isCredito,
                    onClick = { onCreditoChange(false) },
                    label = { Text("Débito") },
                    enabled = tipo != TipoAjusteSaldo.ABONO
                )
            }

            // Mesmo limite do seletor antigo (até 999 horas).
            CampoDuracao(
                minutos = horas * 60L + minutos,
                onMinutosChange = { onDuracaoChange(it.toInt()) },
                rotulo = "Saldo inicial",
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
                    text = "Zerar Banco Manual é um marcador de reinício. Ele não soma nem subtrai minutos.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        CampoTexto(
            valor = justificativa,
            onValorChange = onJustificativaChange,
            rotulo = "Justificativa (obrigatória)",
            // Várias linhas, como o campo antigo: justificativas costumam ser frases.
            maxLinhas = 4,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
