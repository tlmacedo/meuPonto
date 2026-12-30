package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloCurtoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.components.CamposDoGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources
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
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.OPCOES_CICLO_BANCO
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.rotuloDoCicloBanco
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.presentation.components.ItemDeGrupo

/** Seção "Fechamento e Saldo": dia de início do mês RH (campo numérico) e primeiro dia da semana (seleção). */
@Composable
internal fun SecaoFechamentoSaldo(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    val recursos = LocalContext.current.resources
    GrupoRecolhivel(
        titulo = stringResource(R.string.config_fechamento_e_saldo),
        icone = IconesApp.EventosSaldo,
        resumo = stringResource(
            R.string.config_rh_dia,
            uiState.diaInicioFechamentoRH,
            stringResource(uiState.primeiroDiaSemana.rotuloCurtoRes()),
        ),
        expandido = uiState.secaoExpandida == SecaoVersao.FECHAMENTO_SALDO,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.FECHAMENTO_SALDO)) },
        alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.FECHAMENTO_SALDO)
    ) {
        CamposDoGrupo {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // O texto digitado fica no estado: enquanto está fora de 1 a 28 (ou vazio) o campo mostra o erro, o valor
                // salvo não muda e o salvar da tela fica bloqueado; descartar também refaz o texto.
                CampoNumero(
                    valor = uiState.diaInicioFechamentoTexto,
                    onValorChange = { onAction(EditarVersaoAction.AlterarDiaInicioFechamentoTexto(it)) },
                    rotulo = stringResource(R.string.config_dia_de_inicio_do_mes_rh),
                    maxDigitos = 2,
                    erro = uiState.erroDiaInicioFechamento?.let { stringResource(it) },
                    valorAnterior = uiState.anterior(CampoVersao.DIA_INICIO_RH),
                    modifier = Modifier.fillMaxWidth()
                )

                CampoSelecao(
                    valorExibido = stringResource(uiState.primeiroDiaSemana.rotuloRes()),
                    opcoes = DiaSemana.entries.toList(),
                    rotuloDaOpcao = { recursos.getString(it.rotuloRes()) },
                    onSelecionar = { onAction(EditarVersaoAction.AlterarPrimeiroDiaSemana(it)) },
                    rotulo = stringResource(R.string.config_primeiro_dia_da_semana),
                    valorAnterior = uiState.anterior(CampoVersao.PRIMEIRO_DIA_SEMANA),
                    modifier = Modifier.fillMaxWidth()
                )

                ItemDeChave(
                    titulo = stringResource(R.string.config_zerar_saldo_no_fechamento_rh),
                    icone = IconesApp.Reiniciar,
                    checked = uiState.zerarSaldoPeriodoRH,
                    valorAnterior = uiState.anterior(CampoVersao.ZERAR_SALDO_RH),
                    onCheckedChange = { onAction(EditarVersaoAction.AlterarZerarSaldoPeriodoRH(it)) }
                )

                ItemDeChave(
                    titulo = stringResource(R.string.config_ocultar_saldo_total_na_home),
                    icone = IconesApp.Ocultar,
                    checked = uiState.ocultarSaldoTotal,
                    valorAnterior = uiState.anterior(CampoVersao.OCULTAR_SALDO),
                    onCheckedChange = { onAction(EditarVersaoAction.AlterarOcultarSaldoTotal(it)) }
                )
            }
        }
    }
}

/** Seção "Banco de Horas": ciclo (seleção), início do ciclo, sugestão de ajuste e saldo inicial. */
@Composable
internal fun SecaoBancoHoras(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    GrupoRecolhivel(
        titulo = stringResource(R.string.config_banco_de_horas),
        icone = IconesApp.BancoHoras,
        resumo = if (uiState.bancoHorasHabilitado) stringResource(R.string.config_ativo) else stringResource(R.string.config_desativado),
        expandido = uiState.secaoExpandida == SecaoVersao.BANCO_HORAS,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.BANCO_HORAS)) },
        alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.BANCO_HORAS)
    ) {
        CamposDoGrupo {
            ItemDeChave(
                titulo = stringResource(R.string.config_habilitar_banco_de_horas),
                icone = IconesApp.Cofrinho,
                checked = uiState.bancoHorasHabilitado,
                valorAnterior = uiState.anterior(CampoVersao.BANCO_HABILITADO),
                onCheckedChange = { onAction(EditarVersaoAction.AlterarBancoHorasHabilitado(it)) }
            )

            AnimatedVisibility(visible = uiState.bancoHorasHabilitado) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Mesmas 21 opções do antigo slider (1 a 6 dias, 1 a 3 semanas, 1 a 11 meses, 1 ano).
                    val recursos = LocalContext.current.resources
                    CampoSelecao(
                        valorExibido = uiState.labelCicloBanco(LocalContext.current.resources),
                        opcoes = OPCOES_CICLO_BANCO,
                        rotuloDaOpcao = { rotuloDoCicloBanco(recursos, it) },
                        onSelecionar = { onAction(EditarVersaoAction.AlterarProgressoCicloBanco(it.toFloat())) },
                        rotulo = stringResource(R.string.config_ciclo_do_banco),
                        valorAnterior = uiState.anterior(CampoVersao.CICLO_BANCO),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Opcional: sem data o ciclo atual fica "não definido"; "Limpar" volta a esse estado.
                    CampoData(
                        data = uiState.dataInicioCicloBancoAtual,
                        onDataChange = { onAction(EditarVersaoAction.AlterarDataInicioCicloBancoAtual(it)) },
                        rotulo = stringResource(R.string.config_data_inicio_ciclo_atual),
                        valorAnterior = uiState.anterior(CampoVersao.INICIO_CICLO),
                        onLimpar = { onAction(EditarVersaoAction.AlterarDataInicioCicloBancoAtual(null)) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    ItemDeChave(
                        titulo = stringResource(R.string.config_sugestao_de_ajuste_automatico),
                        icone = IconesApp.Sugestao,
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
}

@Composable
private fun SaldoInicial(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ItemDeGrupo(
            titulo = stringResource(R.string.config_saldo_inicial_opcional),
            descricao = stringResource(R.string.config_informe_o_saldo_que_voce_ja_possuia),
            icone = IconesApp.SaldoInicial,
        )

        val rotuloCredito = stringResource(R.string.config_credito_2)
        val rotuloDebito = stringResource(R.string.config_debito_2)
        SeletorNeutro(
            opcoes = listOf(true, false),
            selecionada = uiState.saldoInicialIsCredito,
            rotuloDaOpcao = { if (it) rotuloCredito else rotuloDebito },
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
            rotulo = stringResource(R.string.config_horas_e_minutos),
            valorAnterior = uiState.anterior(CampoVersao.SALDO_INICIAL_DURACAO),
            maxHoras = 999,
            modifier = Modifier.fillMaxWidth()
        )

        val totalMinutos = uiState.saldoInicialHoras * 60 + uiState.saldoInicialMinutos
        Text(
            text = textoSaldoInicial(LocalContext.current.resources, uiState),
            style = MaterialTheme.typography.bodySmall,
            // diferente de zero usa o token semântico de saldo (nunca o primário); zero fica neutro
            color = if (totalMinutos == 0) MaterialTheme.colorScheme.onSurfaceVariant
            else saldoColor(totalMinutos * if (uiState.saldoInicialIsCredito) 1 else -1),
            fontWeight = FontWeight.Medium
        )
    }
}

/** Texto do saldo inicial, ex.: "Saldo inicial: +12h 40min" (minutos sempre com 2 dígitos). */
internal fun textoSaldoInicial(resources: Resources, uiState: EditarVersaoUiState): String =
    resources.getString(
        R.string.config_saldo_inicial_completo,
        if (uiState.saldoInicialIsCredito) "+" else "-",
        uiState.saldoInicialHoras.toString(),
        "%02d".format(uiState.saldoInicialMinutos),
    )
