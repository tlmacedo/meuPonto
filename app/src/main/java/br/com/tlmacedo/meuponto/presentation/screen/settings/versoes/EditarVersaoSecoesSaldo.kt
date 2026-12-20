package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
        alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.FECHAMENTO_SALDO)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // O texto digitado fica no estado: enquanto está fora de 1 a 28 (ou vazio) o campo mostra o erro, o valor
            // salvo não muda e o salvar da tela fica bloqueado; descartar também refaz o texto.
            CampoNumero(
                valor = uiState.diaInicioFechamentoTexto,
                onValorChange = { onAction(EditarVersaoAction.AlterarDiaInicioFechamentoTexto(it)) },
                rotulo = "Dia de início do mês RH",
                maxDigitos = 2,
                erro = uiState.erroDiaInicioFechamento,
                valorAnterior = uiState.anterior(CampoVersao.DIA_INICIO_RH),
                modifier = Modifier.fillMaxWidth()
            )

            CampoSelecao(
                valorExibido = uiState.primeiroDiaSemana.descricao,
                opcoes = DiaSemana.entries.toList(),
                rotuloDaOpcao = { it.descricao },
                onSelecionar = { onAction(EditarVersaoAction.AlterarPrimeiroDiaSemana(it)) },
                rotulo = "Primeiro dia da semana",
                valorAnterior = uiState.anterior(CampoVersao.PRIMEIRO_DIA_SEMANA),
                modifier = Modifier.fillMaxWidth()
            )

            LinhaSwitch(
                titulo = "Zerar saldo no fechamento RH",
                checked = uiState.zerarSaldoPeriodoRH,
                valorAnterior = uiState.anterior(CampoVersao.ZERAR_SALDO_RH),
                onCheckedChange = { onAction(EditarVersaoAction.AlterarZerarSaldoPeriodoRH(it)) }
            )

            LinhaSwitch(
                titulo = "Ocultar saldo total na home",
                checked = uiState.ocultarSaldoTotal,
                valorAnterior = uiState.anterior(CampoVersao.OCULTAR_SALDO),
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
        alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.BANCO_HORAS)
    ) {
        LinhaSwitch(
            titulo = "Habilitar Banco de Horas",
            checked = uiState.bancoHorasHabilitado,
            valorAnterior = uiState.anterior(CampoVersao.BANCO_HABILITADO),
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
                    valorAnterior = uiState.anterior(CampoVersao.CICLO_BANCO),
                    modifier = Modifier.fillMaxWidth()
                )

                // Opcional: sem data o ciclo atual fica "não definido"; "Limpar" volta a esse estado.
                CampoData(
                    data = uiState.dataInicioCicloBancoAtual,
                    onDataChange = { onAction(EditarVersaoAction.AlterarDataInicioCicloBancoAtual(it)) },
                    rotulo = "Data Início Ciclo Atual",
                    valorAnterior = uiState.anterior(CampoVersao.INICIO_CICLO),
                    onLimpar = { onAction(EditarVersaoAction.AlterarDataInicioCicloBancoAtual(null)) },
                    modifier = Modifier.fillMaxWidth()
                )

                LinhaSwitch(
                    titulo = "Sugestão de ajuste automático",
                    checked = uiState.habilitarSugestaoAjuste,
                    valorAnterior = uiState.anterior(CampoVersao.SUGESTAO_AJUSTE),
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
            onSelecionar = { onAction(EditarVersaoAction.AlterarSaldoInicialIsCredito(it)) },
            valorAnterior = uiState.anterior(CampoVersao.SALDO_INICIAL_TIPO)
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
            valorAnterior = uiState.anterior(CampoVersao.SALDO_INICIAL_DURACAO),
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
