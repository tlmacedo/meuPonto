package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.presentation.components.AusenciaBanner
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoHora
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.FormatoCampos
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.ModoPeriodo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/*
 * Cartões de "Nova/Editar ausência" (C-80, padrão visual). Cada um recebe só o estado e o despacho de ações. O "antes"
 * da C-92 vai no parâmetro `valorAnterior` de cada campo padrão, nunca em linha à parte.
 */

/** Maior duração de declaração/abono aceita pelo formulário (12h), como o campo de duração antigo limitava. */
private const val MAXIMO_MINUTOS_DECLARACAO = 720

/** Cartão do tipo: seleção do tipo, tipo de folga (só Folga) e o aviso de impacto do tipo na jornada. */
@Composable
internal fun CartaoTipo(uiState: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit) {
    CartaoFormulario {
        CampoSelecao(
            valorExibido = uiState.tipo.descricao,
            onClick = { onAction(AusenciaFormAction.AbrirTipoSelector) },
            rotulo = stringResource(R.string.ausencia_tipo),
            valorAnterior = uiState.anterior(CampoAusencia.TIPO),
            modifier = Modifier.fillMaxWidth(),
        )
        if (uiState.mostrarTipoFolga) {
            SeletorNeutro(
                opcoes = TipoFolga.entries,
                selecionada = uiState.tipoFolga,
                rotuloDaOpcao = { it.descricao },
                onSelecionar = { onAction(AusenciaFormAction.SelecionarTipoFolga(it)) },
                valorAnterior = uiState.anterior(CampoAusencia.TIPO_FOLGA),
            )
            AvisoNeutro(icone = IconesApp.Informacao, texto = uiState.tipoFolga.explicacao)
        }
        // Férias explicam o impacto no resumo do ciclo (abaixo); os demais tipos, aqui.
        if (uiState.tipo != TipoAusencia.Ferias) {
            AvisoNeutro(
                icone = IconesApp.Informacao,
                titulo = uiState.tipo.impactoResumido,
                texto = uiState.tipo.explicacaoImpacto,
            )
        }
    }
}

/** Resumo do ciclo de férias (cálculo em tempo real), mostrado só em férias com os metadados calculados. */
@Composable
internal fun ResumoDoCicloDeFerias(uiState: AusenciaFormUiState, viewModel: AusenciaFormViewModel) {
    if (uiState.tipo != TipoAusencia.Ferias || uiState.metadataFerias == null) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloDeSecao(IconesApp.Ferias, "Resumo do ciclo de férias")
        AusenciaBanner(
            ausencia = uiState.toAusencia(),
            metadataFerias = uiState.metadataFerias,
            verificarDiaEspecialUseCase = viewModel.verificarDiaEspecialUseCase,
            ausenciaRepository = viewModel.ausenciaRepository,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Cartão do período (tipos com período). Modo "Data fim": um campo de período no calendário padrão, que marca início e
 * fim no mesmo componente. Modo "Qtd. dias": Início (data) e Quantidade (número).
 */
@Composable
internal fun CartaoPeriodo(uiState: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit) {
    val rotuloDataFim = stringResource(R.string.ausencia_data_fim_curto)
    val rotuloQtdDias = stringResource(R.string.ausencia_qtd_dias_curto)
    CartaoFormulario {
        TituloDeSecao(IconesApp.Calendario, stringResource(R.string.ausencia_periodo))
        SeletorNeutro(
            opcoes = ModoPeriodo.entries,
            selecionada = uiState.modoPeriodo,
            rotuloDaOpcao = { if (it == ModoPeriodo.DATA_FINAL) rotuloDataFim else rotuloQtdDias },
            onSelecionar = { onAction(AusenciaFormAction.SelecionarModoPeriodo(it)) },
        )
        if (uiState.modoPeriodo == ModoPeriodo.DATA_FINAL) {
            CampoPeriodo(
                inicio = uiState.dataInicio,
                fim = uiState.dataFim,
                onPeriodoChange = { inicio, fim -> onAction(AusenciaFormAction.SelecionarPeriodo(inicio, fim)) },
                rotulo = stringResource(R.string.ausencia_periodo),
                valorAnterior = uiState.anterior(CampoAusencia.PERIODO),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            CamposEmpilhados(
                primeiro = { modificador ->
                    CampoData(
                        data = uiState.dataInicio,
                        onDataChange = { onAction(AusenciaFormAction.SelecionarDataInicio(it)) },
                        rotulo = stringResource(R.string.ausencia_data_inicio),
                        valorAnterior = uiState.anterior(CampoAusencia.DATA_INICIO),
                        modifier = modificador,
                    )
                },
                segundo = { modificador ->
                    CampoQuantidadeDias(
                        quantidade = uiState.quantidadeDias,
                        onQuantidadeChange = { onAction(AusenciaFormAction.AtualizarQuantidadeDias(it)) },
                        rotulo = stringResource(R.string.ausencia_quantidade_dias),
                        valorAnterior = uiState.anterior(CampoAusencia.QUANTIDADE_DIAS),
                        modifier = modificador,
                    )
                },
            )
        }
        DivisorDeSecao()
        val dias = uiState.totalDias
        LinhaDeResumo(
            rotulo = stringResource(R.string.ausencia_total).removeSuffix(":"),
            valor = "$dias ${if (dias == 1) "dia" else "dias"}",
        )
    }
}

/**
 * Cartão da declaração/abono por horas: data e hora de início, tempo declarado, tempo abonado e o resumo do
 * intervalo. Os limites antigos (declaração 1 a 12h, abono 0 até a declaração) seguem valendo: o campo de duração só
 * limita as horas, então o mínimo e o teto de minutos são aplicados aqui e a regra do abono continua no ViewModel.
 */
@Composable
internal fun CartaoDeclaracao(uiState: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit) {
    val declaracaoMin = uiState.duracaoDeclaracaoTotalMinutos
    val abonoMin = uiState.duracaoAbonoTotalMinutos
    CartaoFormulario {
        TituloDeSecao(IconesApp.Calendario, stringResource(R.string.ausencia_data_horario))
        CamposEmpilhados(
            primeiro = { modificador ->
                CampoData(
                    data = uiState.dataInicio,
                    onDataChange = { onAction(AusenciaFormAction.SelecionarDataInicio(it)) },
                    rotulo = stringResource(R.string.ausencia_data_label).removeSuffix(":"),
                    valorAnterior = uiState.anterior(CampoAusencia.DATA_INICIO),
                    modifier = modificador,
                )
            },
            segundo = { modificador ->
                CampoHora(
                    hora = uiState.horaInicio,
                    onHoraChange = { onAction(AusenciaFormAction.SelecionarHoraInicio(it)) },
                    rotulo = stringResource(R.string.ausencia_hora_inicio_label).removeSuffix(":"),
                    valorAnterior = uiState.anterior(CampoAusencia.HORA_INICIO),
                    modifier = modificador,
                )
            },
        )
        DivisorDeSecao()
        TituloDeSecao(IconesApp.BancoHoras, "Tempo")
        CamposEmpilhados(
            primeiro = { modificador ->
                CampoDuracao(
                    minutos = declaracaoMin.toLong(),
                    onMinutosChange = { total ->
                        val limitado = total.toInt().coerceIn(1, MAXIMO_MINUTOS_DECLARACAO)
                        onAction(AusenciaFormAction.AtualizarDuracaoDeclaracao(limitado / 60, limitado % 60))
                    },
                    rotulo = if (uiState.tipo == TipoAusencia.Abono) "Tempo do abono" else "Declarado",
                    erro = if (declaracaoMin <= 0) "Informe a duração" else null,
                    ajuda = "Até 12h",
                    maxHoras = MAXIMO_MINUTOS_DECLARACAO / 60,
                    valorAnterior = uiState.anterior(CampoAusencia.DURACAO),
                    modifier = modificador,
                )
            },
            segundo = { modificador ->
                CampoDuracao(
                    minutos = abonoMin.toLong(),
                    onMinutosChange = { total ->
                        val limitado = total.toInt().coerceIn(0, MAXIMO_MINUTOS_DECLARACAO)
                        onAction(AusenciaFormAction.AtualizarDuracaoAbono(limitado / 60, limitado % 60))
                    },
                    rotulo = "Abonado",
                    habilitado = !uiState.abonoAutoCompletar,
                    erro = if (abonoMin > declaracaoMin) "Maior que o declarado" else null,
                    maxHoras = MAXIMO_MINUTOS_DECLARACAO / 60,
                    valorAnterior = uiState.anterior(CampoAusencia.ABONO),
                    modifier = modificador,
                )
            },
        )
        if (uiState.abonoAutoDisponivel) {
            val restante = (uiState.jornadaPrevistaMinutos - uiState.horasTrabalhadasMinutos).coerceAtLeast(0)
            LinhaSwitch(
                titulo = "Completar carga horária do dia",
                subtitulo = if (restante > 0) "Faltam ${FormatoCampos.formatarDuracao(restante.toLong())} para zerar o saldo"
                else "Saldo já zerado para este dia",
                checked = uiState.abonoAutoCompletar,
                onCheckedChange = { onAction(AusenciaFormAction.ToggleAbonoAutoCompletar) },
            )
        }
        DivisorDeSecao()
        LinhaDeResumo(
            rotulo = "${uiState.horaInicioFormatada} – ${uiState.horaFimFormatada}",
            valor = "abono ${uiState.duracaoAbonoFormatada}",
        )
    }
}

/** Cartão das férias: o ciclo (período aquisitivo) e o contador de dias na Home. */
@Composable
internal fun CartaoCicloFerias(uiState: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit) {
    CartaoFormulario {
        TituloDeSecao(IconesApp.Ferias, "Ciclo de férias")
        CicloFeriasFormSection(uiState = uiState, onAction = onAction)
        DivisorDeSecao()
        LinhaSwitch(
            titulo = "Mostrar contador de dias",
            subtitulo = uiState.contadorFeriasDescricao,
            checked = uiState.exibirContadorFerias && uiState.contadorFeriasDisponivel,
            onCheckedChange = { onAction(AusenciaFormAction.ToggleContadorFerias(it)) },
            enabled = uiState.contadorFeriasDisponivel,
            valorAnterior = uiState.anterior(CampoAusencia.CONTADOR),
        )
    }
}
