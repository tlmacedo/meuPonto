package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.RECUO_OPCAO_DEPENDENTE
import br.com.tlmacedo.meuponto.presentation.components.SecaoFormulario
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/*
 * Os cinco grupos (cartões) das Opções de registro, no padrão de formulário do app: cartão recolhível com ícone
 * em Pergaminho, resumo "N de M ativas" quando fechado, subitens recuados, interruptores padrão (só a bolinha
 * verde) e marca de "não salvo" por campo (C-92). Nada verde além dos controles e do Salvar.
 */

/** Cartão de um grupo, ligado ao estado: aberto/fechado, resumo e contagem de alterações do grupo. */
@Composable
private fun GrupoOpcoes(
    secao: SecaoOpcoes,
    titulo: String,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    uiState: OpcoesRegistroUiState,
    onAction: (OpcoesRegistroAction) -> Unit,
    modifier: Modifier = Modifier,
    conteudo: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    SecaoFormulario(
        titulo = titulo,
        icone = icone,
        expandida = secao in uiState.secoesAbertas,
        onAlternar = { onAction(OpcoesRegistroAction.AlternarSecao(secao)) },
        subtitulo = uiState.valores.resumo(secao),
        alteracoesPendentes = uiState.alteracoesDa(secao),
        modifier = modifier,
        conteudo = conteudo,
    )
}

/** Opções que dependem do interruptor-mãe: aparecem recuadas um degrau, só com a mãe ligada. */
@Composable
private fun Dependentes(visivel: Boolean, conteudo: @Composable () -> Unit) {
    AnimatedVisibility(visible = visivel) {
        Column(modifier = Modifier.padding(start = RECUO_OPCAO_DEPENDENTE)) { conteudo() }
    }
}

@Composable
internal fun GrupoNsr(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    GrupoOpcoes(SecaoOpcoes.NSR, "Número Sequencial de Registro (NSR)", IconesApp.Comprovante, uiState, onAction, modifier) {
        LinhaSwitch(
            titulo = "Habilitar NSR",
            subtitulo = "Exibir campo para informar o NSR do comprovante",
            checked = v.habilitarNsr,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarHabilitarNsr(it)) },
            valorAnterior = uiState.valorAnterior(CampoOpcao.NSR_HABILITAR),
        )
        Dependentes(v.habilitarNsr) {
            LinhaSwitch(
                titulo = "NSR obrigatório",
                subtitulo = "Impedir registro sem informar o NSR",
                checked = v.nsrObrigatorio,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarNsrObrigatorio(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.NSR_OBRIGATORIO),
            )
        }
        // O seletor ocupa a largura toda (sem o recuo extra): "Alfanumérico" não cabe quebrado em 360dp.
        AnimatedVisibility(visible = v.habilitarNsr) {
            Column {
            Text(
                text = "Tipo de NSR",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp),
            )
            SeletorNeutro(
                opcoes = TipoNsr.entries,
                selecionada = v.tipoNsr,
                rotuloDaOpcao = ::rotuloTipoNsr,
                onSelecionar = { onAction(OpcoesRegistroAction.AlterarTipoNsr(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.NSR_TIPO),
            )
            }
        }
    }
}

@Composable
internal fun GrupoLocalizacao(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    GrupoOpcoes(SecaoOpcoes.LOCALIZACAO, "Localização", IconesApp.Local, uiState, onAction, modifier) {
        LinhaSwitch(
            titulo = "Habilitar localização",
            subtitulo = "Vincular coordenadas geográficas ao registro",
            checked = v.habilitarLocalizacao,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarHabilitarLocalizacao(it)) },
            valorAnterior = uiState.valorAnterior(CampoOpcao.LOC_HABILITAR),
        )
        Dependentes(v.habilitarLocalizacao) {
            LinhaSwitch(
                titulo = "Localização obrigatória",
                subtitulo = "Impedir registro sem coordenadas geográficas",
                checked = v.localizacaoObrigatoria,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarLocalizacaoObrigatoria(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.LOC_OBRIGATORIA),
            )
            LinhaSwitch(
                titulo = "Captura automática",
                subtitulo = "Obter localização sem intervenção do usuário",
                checked = v.localizacaoAutomatica,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarLocalizacaoAutomatica(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.LOC_AUTOMATICA),
            )
            LinhaSwitch(
                titulo = "Exibir detalhes",
                subtitulo = "Mostrar endereço aproximado no registro",
                checked = v.exibirLocalizacaoDetalhes,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarExibirLocalizacaoDetalhes(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.LOC_DETALHES),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaLocalDeTrabalho(
                resumo = if (uiState.localDefinido) "Raio ${uiState.raioGeofencing} m · definido" else "não definido",
                onClick = { onAction(OpcoesRegistroAction.ConfigurarLocalizacao) },
            )
        }
    }
}

/** Linha navegável (resumo e seta) que abre a tela do mapa; o local grava na própria tela, não na barra de salvar. */
@Composable
private fun LinhaLocalDeTrabalho(resumo: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = "Local de trabalho", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                text = resumo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = IconesApp.Avancar,
            contentDescription = null,
            tint = acentoSecundario(),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun GrupoFoto(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    GrupoOpcoes(SecaoOpcoes.FOTO, "Foto e comprovante", IconesApp.Camera, uiState, onAction, modifier) {
        LinhaSwitch(
            titulo = "Habilitar foto",
            subtitulo = "Permitir anexar foto ao registro",
            checked = v.fotoHabilitada,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarFotoHabilitada(it)) },
            valorAnterior = uiState.valorAnterior(CampoOpcao.FOTO_HABILITAR),
        )
        Dependentes(v.fotoHabilitada) {
            LinhaSwitch(
                titulo = "Foto obrigatória",
                subtitulo = "Impedir registro sem foto",
                checked = v.fotoObrigatoria,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarFotoObrigatoria(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.FOTO_OBRIGATORIA),
            )
            LinhaSwitch(
                titulo = "Validar comprovante",
                subtitulo = "Usar OCR para validar dados do comprovante",
                checked = v.fotoValidarComprovante,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarFotoValidarComprovante(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.FOTO_VALIDAR),
            )
        }
    }
}

@Composable
internal fun GrupoComentarios(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    GrupoOpcoes(SecaoOpcoes.COMENTARIOS, "Comentários", IconesApp.Editar, uiState, onAction, modifier) {
        LinhaSwitch(
            titulo = "Habilitar comentários",
            subtitulo = "Permitir adicionar notas aos registros",
            checked = v.comentarioHabilitado,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarComentarioHabilitado(it)) },
            valorAnterior = uiState.valorAnterior(CampoOpcao.COM_HABILITAR),
        )
        Dependentes(v.comentarioHabilitado) {
            LinhaSwitch(
                titulo = "Obrigatório em hora extra",
                subtitulo = "Exigir justificativa quando houver hora extra acima da tolerância",
                checked = v.comentarioObrigatorioHoraExtra,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarComentarioObrigatorioHoraExtra(it)) },
                valorAnterior = uiState.valorAnterior(CampoOpcao.COM_OBRIGATORIO_HORA_EXTRA),
            )
        }
        Dependentes(v.comentarioHabilitado && v.comentarioObrigatorioHoraExtra) {
            // Campo vazio vale 0 min (sem tolerância); o ViewModel limita o valor a 0..120.
            CampoNumero(
                valor = if (v.limiteHoraExtraSemComentario == 0) "" else v.limiteHoraExtraSemComentario.toString(),
                onValorChange = { onAction(OpcoesRegistroAction.AlterarLimiteHoraExtraSemComentario(it.toIntOrNull() ?: 0)) },
                rotulo = "Tempo permitido de hora extra sem justificativa (min)",
                maxDigitos = 3,
                dica = "0",
                ajuda = "O comentário será obrigatório se a hora extra do dia passar deste valor (0 a 120 min). " +
                    "Um débito de saldo acima de 3x esse valor, ao final do dia, gera uma pendência informativa de " +
                    "\"Débito de horas\", sem bloquear o registro.",
                valorAnterior = uiState.valorAnterior(CampoOpcao.COM_TOLERANCIA),
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
internal fun GrupoExibicao(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    GrupoOpcoes(SecaoOpcoes.EXIBICAO, "Opções de exibição", IconesApp.Aparencia, uiState, onAction, modifier) {
        LinhaSwitch(
            titulo = "Duração do turno",
            subtitulo = "Exibir tempo decorrido no turno atual",
            checked = v.exibirDuracaoTurno,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarExibirDuracaoTurno(it)) },
            valorAnterior = uiState.valorAnterior(CampoOpcao.EXIB_TURNO),
        )
        LinhaSwitch(
            titulo = "Duração do intervalo",
            subtitulo = "Exibir tempo decorrido no intervalo atual",
            checked = v.exibirDuracaoIntervalo,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarExibirDuracaoIntervalo(it)) },
            valorAnterior = uiState.valorAnterior(CampoOpcao.EXIB_INTERVALO),
        )
    }
}
