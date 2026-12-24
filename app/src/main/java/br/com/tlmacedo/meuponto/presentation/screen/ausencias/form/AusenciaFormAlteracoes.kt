package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraCriar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import br.com.tlmacedo.meuponto.presentation.components.campos.FormatoCampos
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.ModoPeriodo
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Alterações não salvas de "Editar ausência" (padrão de salvar, C-92). O "salvo" é a ausência gravada
 * ([AusenciaFormUiState.salvo]) já passada por [AusenciaFormUiState.fromAusencia]: os padrões aplicados ao abrir
 * (duração nula = 60 min, hora nula = 08:00) valem dos dois lados e não contam como alteração. Só entram os campos que
 * o usuário edita e que estão visíveis para o tipo atual; ciclos, metadados, jornada do dia e validação são derivados
 * e ficam de fora. Na criação não há o que comparar (usa-se a barra "Criar").
 */

/** Campos da ausência; cada um conta UMA alteração. */
enum class CampoAusencia {
    TIPO, TIPO_FOLGA, DATA_INICIO, PERIODO, QUANTIDADE_DIAS, HORA_INICIO, DURACAO, ABONO, PERIODO_AQUISITIVO, CONTADOR,
    OBSERVACAO, ANEXO
}

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

private fun AusenciaFormUiState.base(): AusenciaFormUiState? = salvo?.let { AusenciaFormUiState.fromAusencia(it) }

/** Verdadeiro se o [campo] está visível para o tipo atual e difere do gravado. */
fun AusenciaFormUiState.alterado(campo: CampoAusencia): Boolean {
    val s = base() ?: return false
    return when (campo) {
        CampoAusencia.TIPO -> tipo != s.tipo
        CampoAusencia.TIPO_FOLGA -> mostrarTipoFolga && tipoFolga != s.tipoFolga
        // Cada campo desenhado conta UMA alteração. Modo "Data final": Início e Fim são um campo só (PERIODO). Modo
        // "Qtd. de dias": Início (DATA_INICIO) e Quantidade (QUANTIDADE_DIAS) são campos separados. Declaração e
        // abono têm só a data (DATA_INICIO).
        CampoAusencia.DATA_INICIO -> (usaIntervaloHoras || (usaPeriodo && modoPeriodo == ModoPeriodo.QUANTIDADE_DIAS)) &&
            dataInicio != s.dataInicio
        CampoAusencia.PERIODO -> usaPeriodo && modoPeriodo == ModoPeriodo.DATA_FINAL &&
            (dataInicio != s.dataInicio || dataFimCalculada != s.dataFimCalculada)
        CampoAusencia.QUANTIDADE_DIAS -> usaPeriodo && modoPeriodo == ModoPeriodo.QUANTIDADE_DIAS &&
            totalDias != s.totalDias
        CampoAusencia.HORA_INICIO -> usaIntervaloHoras && horaInicio != s.horaInicio
        CampoAusencia.DURACAO -> usaIntervaloHoras && duracaoDeclaracaoTotalMinutos != s.duracaoDeclaracaoTotalMinutos
        // O abono automático já grava o valor calculado em duracaoAbono*; vale o efetivo.
        CampoAusencia.ABONO -> usaIntervaloHoras && duracaoAbonoTotalMinutos != s.duracaoAbonoTotalMinutos
        CampoAusencia.PERIODO_AQUISITIVO -> tipo == TipoAusencia.Ferias &&
            (dataInicioPeriodoAquisitivo != s.dataInicioPeriodoAquisitivo || dataFimPeriodoAquisitivo != s.dataFimPeriodoAquisitivo)
        CampoAusencia.CONTADOR -> tipo == TipoAusencia.Ferias && exibirContadorFerias != s.exibirContadorFerias
        CampoAusencia.OBSERVACAO -> observacao.trim() != s.observacao.trim()
        CampoAusencia.ANEXO -> permiteAnexo && imagemUri != s.imagemUri
    }
}

/** Total de alterações não salvas (só na edição). */
val AusenciaFormUiState.totalAlteracoes: Int
    get() = if (!isEdicao) 0 else CampoAusencia.entries.count { alterado(it) }

/** Duração no mesmo formato que o campo de duração exibe ("2h 00min"), para o "antes" bater com o campo. */
private fun minutosComoTexto(total: Int): String = FormatoCampos.formatarDuracao(total.toLong())

/** Valor GRAVADO do [campo] como o campo o exibe ("antes X"); nulo se não foi alterado. */
fun AusenciaFormUiState.valorAnterior(campo: CampoAusencia, locale: Locale = PT_BR): String? {
    if (!alterado(campo)) return null
    val s = base() ?: return null
    fun data(d: java.time.LocalDate?) = d?.let { FormatoCampos.formatarData(it, locale) } ?: "não definida"
    return when (campo) {
        CampoAusencia.TIPO -> s.tipo.descricao
        CampoAusencia.TIPO_FOLGA -> s.tipoFolga.descricao
        CampoAusencia.DATA_INICIO -> data(s.dataInicio)
        CampoAusencia.PERIODO -> "${data(s.dataInicio)} – ${data(s.dataFimCalculada)}"
        CampoAusencia.QUANTIDADE_DIAS -> "${s.totalDias} ${if (s.totalDias == 1) "dia" else "dias"}"
        CampoAusencia.HORA_INICIO -> FormatoCampos.formatarHora(s.horaInicio, locale)
        CampoAusencia.DURACAO -> minutosComoTexto(s.duracaoDeclaracaoTotalMinutos)
        CampoAusencia.ABONO -> minutosComoTexto(s.duracaoAbonoTotalMinutos)
        CampoAusencia.PERIODO_AQUISITIVO -> "${data(s.dataInicioPeriodoAquisitivo)} a ${data(s.dataFimPeriodoAquisitivo)}"
        CampoAusencia.CONTADOR -> if (s.exibirContadorFerias) "ligado" else "desligado"
        CampoAusencia.OBSERVACAO -> s.observacao.ifBlank { "vazio" }
        CampoAusencia.ANEXO -> if (s.imagemUri.isNullOrBlank()) "sem anexo" else "com anexo"
    }
}

/**
 * Linha "• antes X" sob um campo alterado. Os campos padrão (data, hora, duração, texto, seletor, switch) já mostram o
 * "antes" sozinhos pelo parâmetro `valorAnterior`; esta linha serve só ao que não é campo padrão (o comprovante).
 */
@Composable
internal fun MarcaAnterior(estado: AusenciaFormUiState, campo: CampoAusencia, modifier: Modifier = Modifier) {
    val anterior = estado.valorAnterior(campo, localeDosCampos()) ?: return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(top = 4.dp)) {
        PontoDeNaoSalvo()
        Text(
            text = "antes $anterior",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Barra do rodapé: "Criar" na criação, barra de salvar (só com alterações) na edição. */
@Composable
internal fun BarraDaAusencia(estado: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit) {
    if (estado.isEdicao) {
        BarraSalvar(
            quantidade = estado.totalAlteracoes,
            salvando = estado.isSalvando,
            // A regra que impede salvar aparece como mensagem ao tocar; a barra não fica cinza sem motivo.
            podeSalvar = true,
            onDescartar = { onAction(AusenciaFormAction.Descartar) },
            onSalvar = { onAction(AusenciaFormAction.Salvar) },
        )
    } else {
        BarraCriar(
            texto = if (estado.tipo == TipoAusencia.Ferias) "Criar férias" else "Criar ${estado.tipo.descricao.lowercase()}",
            habilitado = estado.isFormValido,
            salvando = estado.isSalvando,
            onClick = { onAction(AusenciaFormAction.Salvar) },
        )
    }
}

/** Aviso ao sair com alterações não salvas (voltar do topo e do sistema). */
@Composable
internal fun AvisoSairAusencia(estado: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit, onFechar: () -> Unit) {
    DialogoSairSemSalvar(
        quantidade = estado.totalAlteracoes,
        onSalvarESair = {
            onFechar()
            onAction(AusenciaFormAction.SalvarESair)
        },
        onContinuar = onFechar,
        onDescartar = {
            onFechar()
            onAction(AusenciaFormAction.Descartar)
            onAction(AusenciaFormAction.Cancelar)
        },
    )
}
