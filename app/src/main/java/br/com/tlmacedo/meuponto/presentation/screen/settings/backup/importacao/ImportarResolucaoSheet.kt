package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoHora
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.MolduraCampo
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun SecaoTitulo(
    titulo: String,
    descricao: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            descricao,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Folha (ModalBottomSheet) que apenas envolve o [ResolucaoPendenciaConteudo]. */
@Composable
internal fun ResolucaoPendenciaSheet(
    sessao: SessaoImportacaoAssistidaPontoFacil,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    onDismiss: () -> Unit,
    onAplicarDecisao: (DecisaoPendenciaPontoFacil) -> Unit,
) {
    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ResolucaoPendenciaConteudo(
            sessao = sessao,
            pendencia = pendencia,
            onDismiss = onDismiss,
            onAplicarDecisao = onAplicarDecisao,
        )
    }
}

/**
 * Conteúdo da folha de resolução, sem o ModalBottomSheet (testável e capturável). Só apresentação: as regras,
 * validações e a decisão vêm de ImportarResolucaoRegras.kt, intocadas.
 */
@Composable
internal fun ResolucaoPendenciaConteudo(
    sessao: SessaoImportacaoAssistidaPontoFacil,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    onDismiss: () -> Unit,
    onAplicarDecisao: (DecisaoPendenciaPontoFacil) -> Unit,
) {
    val recursos = LocalContext.current.resources
    val dia = remember(sessao.id, pendencia.id) {
        sessao.dias.firstOrNull { it.data == pendencia.data }
    }
    val duracaoInicialMinutos = resolverDuracaoInicial(pendencia)
    val saldoInicialMinutos = resolverSaldoInicial(pendencia)
    var tipoAusencia: TipoAusencia by remember(pendencia.id, pendencia.decisao) {
        mutableStateOf(
            (pendencia.decisao as? DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia)?.tipoAusencia
                ?: TipoAusencia.Declaracao
        )
    }
    var horaInicio by remember(pendencia.id, pendencia.decisao) {
        mutableStateOf(
            when (val decisao = pendencia.decisao) {
                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.horaInicio
                is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto -> decisao.horarioNovoPonto
                else -> null
            }
        )
    }
    var duracaoSelecionadaMinutos by remember(pendencia.id, pendencia.decisao) {
        mutableStateOf(duracaoInicialMinutos)
    }
    var observacao by rememberSaveable(pendencia.id, pendencia.decisao) {
        mutableStateOf(
            when (val decisao = pendencia.decisao) {
                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.observacao
                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> decisao.observacao
                is DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao -> decisao.observacao
                is DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado -> decisao.observacao
                else -> pendencia.descricao
            }
        )
    }
    var saldoMinutos by rememberSaveable(pendencia.id, pendencia.decisao) {
        mutableStateOf(saldoInicialMinutos.toString())
    }
    var abaSelecionada by rememberSaveable(pendencia.id, pendencia.decisao) {
        mutableStateOf(sugerirAbaInicialResolucao(pendencia))
    }
    var confirmacaoPendente by remember { mutableStateOf<ConfirmacaoAcaoImportacao?>(null) }
    val abasDisponiveis = remember(pendencia.tipo) { abasDisponiveis(pendencia.tipo) }
    val ultimaBatida = remember(dia?.batidasArquivo) { dia?.batidasArquivo?.maxOrNull() }
    val validacao = validarResolucao(
        aba = abaSelecionada,
        horaInicio = horaInicio,
        duracaoSelecionadaMinutos = duracaoSelecionadaMinutos,
        saldoMinutos = saldoMinutos,
        ultimaBatida = ultimaBatida,
    )
    val decisaoSelecionada = remember(
        abaSelecionada,
        pendencia,
        tipoAusencia,
        horaInicio,
        duracaoSelecionadaMinutos,
        observacao,
        saldoMinutos,
        ultimaBatida,
    ) {
        construirDecisaoSelecionada(
            aba = abaSelecionada,
            pendencia = pendencia,
            tipoAusencia = tipoAusencia,
            horaInicio = horaInicio,
            duracaoSelecionadaMinutos = duracaoSelecionadaMinutos,
            observacao = observacao,
            saldoMinutos = saldoMinutos,
            ultimaBatida = ultimaBatida,
        )
    }

    if (confirmacaoPendente != null) {
        val confirmacao = confirmacaoPendente
        ThemedAlertDialog(
            onDismissRequest = { confirmacaoPendente = null },
            title = { Text(confirmacao?.titulo.orEmpty()) },
            text = { Text(confirmacao?.descricao.orEmpty()) },
            confirmButton = {
                BotaoTexto(
                    texto = confirmacao?.confirmarLabel.orEmpty(),
                    onClick = {
                        confirmacao?.decisao?.let(onAplicarDecisao)
                        confirmacaoPendente = null
                    },
                )
            },
            dismissButton = {
                BotaoTexto(texto = stringResource(R.string.importar_voltar), onClick = { confirmacaoPendente = null })
            },
        )
    }

    val fonteGrande = LocalDensity.current.fontScale > 1.3f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                pendencia.descricao,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "${pendencia.data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE))} • " +
                    descreverTipoPendencia(pendencia.tipo),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.importar_escolha_como_o_app_deve),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Seletor neutro no lugar das 12 abas roláveis: mostra só as abas disponíveis para o tipo da pendência.
        CampoSelecao(
            valorExibido = stringResource(abaSelecionada.rotulo),
            opcoes = abasDisponiveis,
            rotuloDaOpcao = { recursos.getString(it.rotulo) },
            onSelecionar = { abaSelecionada = it },
            rotulo = stringResource(R.string.importar_como_tratar),
            modifier = Modifier.fillMaxWidth(),
        )

        CartaoFolha {
            Text(
                stringResource(abaSelecionada.titulo),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(abaSelecionada.descricao),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when (abaSelecionada) {
            ResolucaoAba.APROVAR_ANOTACAO,
            ResolucaoAba.ANOTACAO -> {
                CampoObservacao(observacao) { observacao = it }
            }

            ResolucaoAba.AUSENCIA -> {
                SeletorTipoAusencia(
                    valorAtual = tipoAusencia,
                    onSelecionar = { tipoAusencia = it },
                )
                // Vazio = última saída: o CampoHora não limpa, então o botão de texto devolve o valor a nulo.
                CampoHora(
                    hora = horaInicio,
                    onHoraChange = { horaInicio = it },
                    rotulo = stringResource(R.string.importar_hora_inicial_vazio_ultima_saida),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (horaInicio != null) {
                    BotaoTexto(texto = stringResource(R.string.importar_limpar_hora_inicial), onClick = { horaInicio = null })
                }
                CampoDuracao(
                    minutos = duracaoSelecionadaMinutos,
                    onMinutosChange = { duracaoSelecionadaMinutos = it },
                    rotulo = stringResource(R.string.importar_duracao),
                    modifier = Modifier.fillMaxWidth(),
                )
                CampoObservacao(observacao) { observacao = it }
            }

            ResolucaoAba.SALDO -> {
                CampoTexto(
                    valor = saldoMinutos,
                    onValorChange = { saldoMinutos = it },
                    rotulo = stringResource(R.string.importar_minutos),
                    modifier = Modifier.fillMaxWidth(),
                    erro = if (saldoMinutos.isNotBlank() && saldoMinutos.toIntOrNull() == null) {
                        stringResource(R.string.importar_informe_um_numero_inteiro)
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                CampoObservacao(observacao) { observacao = it }
            }

            ResolucaoAba.ADICIONAR_PONTO -> {
                CampoHora(
                    hora = horaInicio ?: LocalTime.of(0, 0),
                    onHoraChange = { horaInicio = it },
                    rotulo = stringResource(R.string.importar_nova_batida),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ResolucaoAba.REMOVER_ULTIMA -> {
                // Somente leitura: moldura padrão sem edição.
                MolduraCampo(rotulo = stringResource(R.string.importar_batida_a_remover), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        ultimaBatida?.toString().orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            ResolucaoAba.MANTER_APP,
            ResolucaoAba.SUBSTITUIR_ARQUIVO,
            ResolucaoAba.IGNORAR_BANCO,
            ResolucaoAba.IGNORAR_AJUSTE,
            ResolucaoAba.IGNORAR_DIA,
            ResolucaoAba.IGNORAR_CONFLITO -> Unit
        }

        CartaoFolha {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    IconesApp.Informacao,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    stringResource(R.string.importar_o_que_acontece_agora),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = descreverImpactoResolucao(
                    aba = abaSelecionada,
                    pendencia = pendencia,
                    horaInicio = horaInicio,
                    duracaoSelecionadaMinutos = duracaoSelecionadaMinutos,
                    saldoMinutos = saldoMinutos,
                    ultimaBatida = ultimaBatida,
                    resources = recursos,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (validacao != null) AvisoFolha(stringResource(validacao))

        val aplicar: () -> Unit = aplicar@{
            val decisao = decisaoSelecionada ?: return@aplicar
            if (requerConfirmacaoAcao(abaSelecionada, dia)) {
                confirmacaoPendente = criarConfirmacaoAcao(
                    aba = abaSelecionada,
                    pendencia = pendencia,
                    decisao = decisao,
                    resources = recursos,
                )
            } else {
                onAplicarDecisao(decisao)
            }
        }
        val podeAplicar = validacao == null && decisaoSelecionada != null
        // Fonte grande: botões empilhados (o principal em cima), para o texto nunca quebrar letra por letra.
        if (fonteGrande) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                BotaoPrincipal(
                    texto = stringResource(abaSelecionada.acaoPrimaria),
                    onClick = aplicar,
                    enabled = podeAplicar,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoTexto(texto = stringResource(R.string.backup_cancelar), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BotaoTexto(texto = stringResource(R.string.backup_cancelar), onClick = onDismiss, modifier = Modifier.weight(1f))
                BotaoPrincipal(
                    texto = stringResource(abaSelecionada.acaoPrimaria),
                    onClick = aplicar,
                    enabled = podeAplicar,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

