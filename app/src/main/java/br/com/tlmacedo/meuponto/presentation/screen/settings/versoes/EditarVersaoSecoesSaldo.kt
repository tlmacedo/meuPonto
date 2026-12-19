package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.OPCOES_CICLO_BANCO
import br.com.tlmacedo.meuponto.presentation.components.SecaoFormulario
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.rotuloDoCicloBanco
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor

/** Seção "Fechamento e Saldo": dia de início do mês RH (campo numérico) e primeiro dia da semana (seleção). */
@Composable
internal fun SecaoFechamentoSaldo(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    SecaoFormulario(
        titulo = "Fechamento e Saldo",
        icone = IconesApp.EventosSaldo,
        subtitulo = "RH: Dia ${uiState.diaInicioFechamentoRH} | ${uiState.primeiroDiaSemana.descricaoCurta}",
        expandida = uiState.secaoExpandida == SecaoVersao.FECHAMENTO_SALDO,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.FECHAMENTO_SALDO)) },
        mostrarSalvar = uiState.temMudancasFechamento,
        onSalvar = { onAction(EditarVersaoAction.SalvarFechamento) },
        salvando = uiState.isSaving
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // O texto digitado fica aqui: enquanto está fora de 1 a 30 (ou vazio) mostra o erro e não altera o
            // estado; ao ficar válido, a ação grava e o texto é refeito a partir do valor salvo.
            var texto by remember(uiState.diaInicioFechamentoRH) { mutableStateOf(uiState.diaInicioFechamentoRH.toString()) }
            val dia = texto.toIntOrNull()
            CampoNumero(
                valor = texto,
                onValorChange = {
                    texto = it
                    // O ViewModel só aceita de 1 a 28 (todo mês tem esses dias); o campo valida a mesma faixa.
                    it.toIntOrNull()?.takeIf { d -> d in 1..28 }
                        ?.let { d -> onAction(EditarVersaoAction.AlterarDiaInicioFechamentoRH(d)) }
                },
                rotulo = "Dia de início do mês RH",
                maxDigitos = 2,
                erro = if (dia == null || dia !in 1..28) "Use um dia de 1 a 28" else null,
                modifier = Modifier.fillMaxWidth()
            )

            CampoSelecao(
                valorExibido = uiState.primeiroDiaSemana.descricao,
                opcoes = DiaSemana.entries.toList(),
                rotuloDaOpcao = { it.descricao },
                onSelecionar = { onAction(EditarVersaoAction.AlterarPrimeiroDiaSemana(it)) },
                rotulo = "Primeiro dia da semana",
                modifier = Modifier.fillMaxWidth()
            )

            LinhaSwitch(
                titulo = "Zerar saldo no fechamento RH",
                checked = uiState.zerarSaldoPeriodoRH,
                onCheckedChange = { onAction(EditarVersaoAction.AlterarZerarSaldoPeriodoRH(it)) }
            )

            LinhaSwitch(
                titulo = "Ocultar saldo total na home",
                checked = uiState.ocultarSaldoTotal,
                onCheckedChange = { onAction(EditarVersaoAction.AlterarOcultarSaldoTotal(it)) }
            )
        }
    }
}

/** Seção "Banco de Horas": ciclo (seleção), início do ciclo, sugestão de ajuste e saldo inicial. */
@Composable
internal fun SecaoBancoHoras(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    SecaoFormulario(
        titulo = "Banco de Horas",
        icone = IconesApp.BancoHoras,
        subtitulo = if (uiState.bancoHorasHabilitado) "Ativo" else "Desativado",
        expandida = uiState.secaoExpandida == SecaoVersao.BANCO_HORAS,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.BANCO_HORAS)) },
        mostrarSalvar = uiState.temMudancasBancoHoras,
        onSalvar = { onAction(EditarVersaoAction.SalvarBancoHoras) },
        salvando = uiState.isSaving
    ) {
        LinhaSwitch(
            titulo = "Habilitar Banco de Horas",
            checked = uiState.bancoHorasHabilitado,
            onCheckedChange = { onAction(EditarVersaoAction.AlterarBancoHorasHabilitado(it)) }
        )

        AnimatedVisibility(visible = uiState.bancoHorasHabilitado) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Mesmas 21 opções do antigo slider (1 a 6 dias, 1 a 3 semanas, 1 a 11 meses, 1 ano).
                CampoSelecao(
                    valorExibido = uiState.labelCicloBanco,
                    opcoes = OPCOES_CICLO_BANCO,
                    rotuloDaOpcao = ::rotuloDoCicloBanco,
                    onSelecionar = { onAction(EditarVersaoAction.AlterarProgressoCicloBanco(it.toFloat())) },
                    rotulo = "Ciclo do banco",
                    modifier = Modifier.fillMaxWidth()
                )

                // Opcional: sem data o ciclo atual fica "não definido"; "Limpar" volta a esse estado.
                CampoData(
                    data = uiState.dataInicioCicloBancoAtual,
                    onDataChange = { onAction(EditarVersaoAction.AlterarDataInicioCicloBancoAtual(it)) },
                    rotulo = "Data Início Ciclo Atual",
                    onLimpar = { onAction(EditarVersaoAction.AlterarDataInicioCicloBancoAtual(null)) },
                    modifier = Modifier.fillMaxWidth()
                )

                LinhaSwitch(
                    titulo = "Sugestão de ajuste automático",
                    checked = uiState.habilitarSugestaoAjuste,
                    onCheckedChange = { onAction(EditarVersaoAction.AlterarHabilitarSugestaoAjuste(it)) }
                )

                HorizontalDivider()

                SaldoInicial(uiState, onAction)
            }
        }
    }
}

@Composable
private fun SaldoInicial(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LegendaDeGrupo("Saldo inicial (opcional)")
        Text(
            text = "Informe o saldo que você já possuía antes de começar a usar o app. Isso garante que o banco de horas reflita seu histórico real.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SeletorNeutro(
            opcoes = listOf(true, false),
            selecionada = uiState.saldoInicialIsCredito,
            rotuloDaOpcao = { if (it) "Crédito" else "Débito" },
            onSelecionar = { onAction(EditarVersaoAction.AlterarSaldoInicialIsCredito(it)) }
        )

        // O estado guarda horas e minutos separados; o campo trabalha com o total em minutos (limite
        // de 999 horas, o mesmo do seletor antigo). A conversão fica aqui, na borda.
        CampoDuracao(
            minutos = uiState.saldoInicialHoras * 60L + uiState.saldoInicialMinutos,
            onMinutosChange = { total ->
                onAction(EditarVersaoAction.AlterarSaldoInicialHoras((total / 60).toInt()))
                onAction(EditarVersaoAction.AlterarSaldoInicialMinutos((total % 60).toInt()))
            },
            rotulo = "Horas e minutos",
            maxHoras = 999,
            modifier = Modifier.fillMaxWidth()
        )

        val totalMinutos = uiState.saldoInicialHoras * 60 + uiState.saldoInicialMinutos
        Text(
            text = textoSaldoInicial(uiState),
            style = MaterialTheme.typography.bodySmall,
            // diferente de zero usa o token semântico de saldo (nunca o primário); zero fica neutro
            color = if (totalMinutos == 0) MaterialTheme.colorScheme.onSurfaceVariant
            else saldoColor(totalMinutos * if (uiState.saldoInicialIsCredito) 1 else -1),
            fontWeight = FontWeight.Medium
        )
    }
}

/** Texto do saldo inicial, ex.: "Saldo inicial: +12h 40min" (minutos sempre com 2 dígitos). */
internal fun textoSaldoInicial(uiState: EditarVersaoUiState): String =
    "Saldo inicial: ${if (uiState.saldoInicialIsCredito) "+" else "-"}${uiState.saldoInicialHoras}h " +
        "%02dmin".format(uiState.saldoInicialMinutos)
