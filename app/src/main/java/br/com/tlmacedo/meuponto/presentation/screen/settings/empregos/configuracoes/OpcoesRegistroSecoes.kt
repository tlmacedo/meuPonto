package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import br.com.tlmacedo.meuponto.presentation.components.CamposDoGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.components.ItemDeGrupo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.RECUO_OPCAO_DEPENDENTE
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/*
 * Os cinco grupos das Opções de registro, num só cartão: grupo recolhível com ícone
 * em Pergaminho, resumo "N de M ativas" quando fechado, subitens recuados, interruptores padrão (só a bolinha
 * verde) e marca de "não salvo" por campo (C-92). Nada verde além dos controles e do Salvar.
 */

/** Um grupo, ligado ao estado: aberto/fechado, resumo e contagem de alterações do grupo. */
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
    GrupoRecolhivel(
        titulo = titulo,
        icone = icone,
        expandido = secao in uiState.secoesAbertas,
        onAlternar = { onAction(OpcoesRegistroAction.AlternarSecao(secao)) },
        resumo = uiState.valores.resumo(LocalContext.current.resources, secao),
        alteracoesPendentes = uiState.alteracoesDa(secao),
        modifier = modifier,
    ) {
        CamposDoGrupo(conteudo)
    }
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
    val recursos = LocalContext.current.resources
    GrupoOpcoes(SecaoOpcoes.NSR, stringResource(R.string.config_numero_sequencial_de_registro_nsr), IconesApp.Comprovante, uiState, onAction, modifier) {
        ItemDeChave(
            titulo = stringResource(R.string.config_habilitar_nsr),
            icone = IconesApp.Numero,
            descricao = stringResource(R.string.config_exibir_campo_para_informar_o_nsr_do),
            checked = v.habilitarNsr,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarHabilitarNsr(it)) },
            valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.NSR_HABILITAR),
        )
        Dependentes(v.habilitarNsr) {
            ItemDeChave(
                titulo = stringResource(R.string.config_nsr_obrigatorio),
                icone = IconesApp.Obrigatorio,
                descricao = stringResource(R.string.config_impedir_registro_sem_informar_o_nsr),
                checked = v.nsrObrigatorio,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarNsrObrigatorio(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.NSR_OBRIGATORIO),
            )
        }
        // O seletor ocupa a largura toda (sem o recuo extra): "Alfanumérico" não cabe quebrado em 360dp.
        AnimatedVisibility(visible = v.habilitarNsr) {
            Column {
            Text(
                text = stringResource(R.string.config_tipo_de_nsr),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp),
            )
            SeletorNeutro(
                opcoes = TipoNsr.entries,
                selecionada = v.tipoNsr,
                rotuloDaOpcao = { rotuloTipoNsr(recursos, it) },
                onSelecionar = { onAction(OpcoesRegistroAction.AlterarTipoNsr(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.NSR_TIPO),
            )
            }
        }
    }
}

@Composable
internal fun GrupoLocalizacao(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    val recursos = LocalContext.current.resources
    GrupoOpcoes(SecaoOpcoes.LOCALIZACAO, stringResource(R.string.config_localizacao), IconesApp.Local, uiState, onAction, modifier) {
        ItemDeChave(
            titulo = stringResource(R.string.config_habilitar_localizacao),
            icone = IconesApp.MinhaPosicao,
            descricao = stringResource(R.string.config_vincular_coordenadas_geograficas_ao_registro),
            checked = v.habilitarLocalizacao,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarHabilitarLocalizacao(it)) },
            valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.LOC_HABILITAR),
        )
        Dependentes(v.habilitarLocalizacao) {
            ItemDeChave(
                titulo = stringResource(R.string.config_localizacao_obrigatoria),
                icone = IconesApp.Obrigatorio,
                descricao = stringResource(R.string.config_impedir_registro_sem_coordenadas_geograficas),
                checked = v.localizacaoObrigatoria,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarLocalizacaoObrigatoria(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.LOC_OBRIGATORIA),
            )
            ItemDeChave(
                titulo = stringResource(R.string.config_captura_automatica),
                icone = IconesApp.CapturaAutomatica,
                descricao = stringResource(R.string.config_obter_localizacao_sem_intervencao_do_usuario),
                checked = v.localizacaoAutomatica,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarLocalizacaoAutomatica(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.LOC_AUTOMATICA),
            )
            ItemDeChave(
                titulo = stringResource(R.string.config_exibir_detalhes),
                icone = IconesApp.Informacao,
                descricao = stringResource(R.string.config_mostrar_endereco_aproximado_no_registro),
                checked = v.exibirLocalizacaoDetalhes,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarExibirLocalizacaoDetalhes(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.LOC_DETALHES),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaLocalDeTrabalho(
                resumo = if (uiState.localDefinido) stringResource(
                    R.string.config_raio_m_definido,
                    uiState.raioGeofencing,
                ) else stringResource(R.string.config_nao_definido),
                onClick = { onAction(OpcoesRegistroAction.ConfigurarLocalizacao) },
            )
        }
    }
}

/** Linha navegável (resumo e seta) que abre a tela do mapa; o local grava na própria tela, não na barra de salvar. */
@Composable
private fun LinhaLocalDeTrabalho(resumo: String, onClick: () -> Unit) {
    ItemDeGrupo(
        titulo = stringResource(R.string.config_local_de_trabalho_2),
        descricao = resumo,
        icone = IconesApp.Mapa,
        onClick = onClick,
    ) {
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
    val recursos = LocalContext.current.resources
    GrupoOpcoes(SecaoOpcoes.FOTO, stringResource(R.string.config_foto_e_comprovante_2), IconesApp.Camera, uiState, onAction, modifier) {
        ItemDeChave(
            titulo = stringResource(R.string.config_habilitar_foto),
            icone = IconesApp.AdicionarFoto,
            descricao = stringResource(R.string.config_permitir_anexar_foto_ao_registro),
            checked = v.fotoHabilitada,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarFotoHabilitada(it)) },
            valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.FOTO_HABILITAR),
        )
        Dependentes(v.fotoHabilitada) {
            ItemDeChave(
                titulo = stringResource(R.string.config_foto_obrigatoria),
                icone = IconesApp.Obrigatorio,
                descricao = stringResource(R.string.config_impedir_registro_sem_foto),
                checked = v.fotoObrigatoria,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarFotoObrigatoria(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.FOTO_OBRIGATORIA),
            )
            ItemDeChave(
                titulo = stringResource(R.string.config_validar_comprovante),
                icone = IconesApp.Escanear,
                descricao = stringResource(R.string.config_usar_ocr_para_validar_dados_do_comprovante),
                checked = v.fotoValidarComprovante,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarFotoValidarComprovante(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.FOTO_VALIDAR),
            )
        }
    }
}

@Composable
internal fun GrupoComentarios(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    val recursos = LocalContext.current.resources
    GrupoOpcoes(SecaoOpcoes.COMENTARIOS, stringResource(R.string.config_comentarios), IconesApp.Editar, uiState, onAction, modifier) {
        ItemDeChave(
            titulo = stringResource(R.string.config_habilitar_comentarios),
            icone = IconesApp.Observacao,
            descricao = stringResource(R.string.config_permitir_adicionar_notas_aos_registros),
            checked = v.comentarioHabilitado,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarComentarioHabilitado(it)) },
            valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.COM_HABILITAR),
        )
        Dependentes(v.comentarioHabilitado) {
            ItemDeChave(
                titulo = stringResource(R.string.config_obrigatorio_em_hora_extra),
                icone = IconesApp.Obrigatorio,
                descricao = stringResource(R.string.config_exigir_justificativa_quando_houver_hora_extra_acima),
                checked = v.comentarioObrigatorioHoraExtra,
                onCheckedChange = { onAction(OpcoesRegistroAction.AlterarComentarioObrigatorioHoraExtra(it)) },
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.COM_OBRIGATORIO_HORA_EXTRA),
            )
        }
        Dependentes(v.comentarioHabilitado && v.comentarioObrigatorioHoraExtra) {
            // Campo vazio vale 0 min (sem tolerância); o ViewModel limita o valor a 0..120.
            CampoNumero(
                valor = if (v.limiteHoraExtraSemComentario == 0) "" else v.limiteHoraExtraSemComentario.toString(),
                onValorChange = { onAction(OpcoesRegistroAction.AlterarLimiteHoraExtraSemComentario(it.toIntOrNull() ?: 0)) },
                rotulo = stringResource(R.string.config_tempo_permitido_de_hora_extra_sem_justificativa),
                maxDigitos = 3,
                dica = "0",
                ajuda = stringResource(R.string.config_o_comentario_sera_obrigatorio_se_a_hora),
                valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.COM_TOLERANCIA),
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
internal fun GrupoExibicao(uiState: OpcoesRegistroUiState, onAction: (OpcoesRegistroAction) -> Unit, modifier: Modifier) {
    val v = uiState.valores
    val recursos = LocalContext.current.resources
    GrupoOpcoes(SecaoOpcoes.EXIBICAO, stringResource(R.string.config_opcoes_de_exibicao_2), IconesApp.Aparencia, uiState, onAction, modifier) {
        ItemDeChave(
            titulo = stringResource(R.string.config_duracao_do_turno),
            icone = IconesApp.HorasExtras,
            descricao = stringResource(R.string.config_exibir_tempo_decorrido_no_turno_atual),
            checked = v.exibirDuracaoTurno,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarExibirDuracaoTurno(it)) },
            valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.EXIB_TURNO),
        )
        ItemDeChave(
            titulo = stringResource(R.string.config_duracao_do_intervalo),
            icone = IconesApp.Cafe,
            descricao = stringResource(R.string.config_exibir_tempo_decorrido_no_intervalo_atual),
            checked = v.exibirDuracaoIntervalo,
            onCheckedChange = { onAction(OpcoesRegistroAction.AlterarExibirDuracaoIntervalo(it)) },
            valorAnterior = uiState.valorAnterior(recursos, CampoOpcao.EXIB_INTERVALO),
        )
    }
}
