// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeAction.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Ações possíveis na tela Home.
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 7.2.0 - Substituídas ações de edição inline por modais
 * @updated 9.0.0 - Adicionadas ações para foto de comprovante
 */
sealed interface HomeAction {

    // ══════════════════════════════════════════════════════════════════════
    // AÇÕES DE REGISTRO DE PONTO
    // ══════════════════════════════════════════════════════════════════════

    data object RegistrarPontoAgora : HomeAction
    data object AbrirTimePickerDialog : HomeAction
    data object FecharTimePickerDialog : HomeAction
    data class RegistrarPontoManual(val hora: LocalTime) : HomeAction

    // ── NOVO MODAL DE REGISTRO (UNIFICADO) ──────────────────────────────────
    /** Abre o modal de registro unificado */
    data class AbrirRegistrarPontoModal(val dataHora: LocalDateTime) : HomeAction

    /** Fecha o modal de registro unificado */
    data object FecharRegistrarPontoModal : HomeAction

    /** Fecha o diálogo de aviso, mantendo o modal que está por baixo. */
    data object FecharAvisoRegistro : HomeAction

    /** Registra no dia lido no comprovante. */
    data object ConfirmarDataComprovante : HomeAction

    /** Conta o comprovante do dia seguinte como saída da jornada da tela. */
    data object ConfirmarSaidaDiaSeguinte : HomeAction

    /** Desiste do comprovante com outra data; o modal de registro continua aberto. */
    data object CancelarDataComprovante : HomeAction

    /** Atualiza o NSR no modal de registro */
    data class AtualizarNsrRegistroModal(val nsr: String) : HomeAction

    /** Atualiza a foto no modal de registro */
    data class AtualizarFotoRegistroModal(
        val uri: Uri?,
        val origem: FotoOrigem = FotoOrigem.NENHUMA
    ) : HomeAction

    /** Atualiza a hora no modal de registro */
    data class AtualizarHoraRegistroModal(val hora: LocalTime) : HomeAction

    /** Ajusta a hora pelos botões do cartão (±1 min, ±5 min, agora) */
    data class AjustarHoraRegistroModal(val ajuste: AjusteHora) : HomeAction

    /** Define se o horário pertence ao dia seguinte dentro do ciclo selecionado */
    data class DefinirDiaSeguinteRegistroModal(val ativo: Boolean) : HomeAction

    /** Abre o seletor de hora no modal de registro */
    data object AbrirTimePickerRegistroModal : HomeAction

    /** Fecha o seletor de hora no modal de registro */
    data object FecharTimePickerRegistroModal : HomeAction

    /** Solicita captura de localização no modal */
    data object CapturarLocalizacaoRegistroModal : HomeAction

    /** Confirma o registro do ponto a partir do modal */
    data object ConfirmarRegistroPontoModal : HomeAction

    /** Atualiza a observação no modal de registro */
    data class AtualizarObservacaoRegistroModal(val observacao: String) : HomeAction

    /** Reprocessa o OCR da foto atual no modal de registro */
    data object ReprocessarOcrRegistroModal : HomeAction

    // ── FOTO DE COMPROVANTE (Ações globais/fluxo antigo) ─────────────────────
    /** Abre o diálogo de seleção de fonte da foto (Câmera/Galeria) */
    data object AbrirFotoSourceDialog : HomeAction

    /** Fecha o diálogo de seleção de fonte da foto */
    data object FecharFotoSourceDialog : HomeAction

    /** Confirma a foto capturada pela câmera */
    data object ConfirmarFotoCamera : HomeAction

    /** Abre a tela de captura personalizada da CameraX */
    data object AbrirCameraCapture : HomeAction

    /** Fecha a tela de captura personalizada */
    data object FecharCameraCapture : HomeAction

    /** Seleciona uma foto da galeria */
    data class SelecionarFotoComprovante(val uri: Uri, val origem: FotoOrigem) : HomeAction

    // ══════════════════════════════════════════════════════════════════════
    // MODAIS DE PONTO (Nova implementação 7.2.0)
    // ══════════════════════════════════════════════════════════════════════

    // ── EDIÇÃO ──────────────────────────────────────────────────────────────
    /** Abre o modal de edição para um ponto */
    data class AbrirEdicaoModal(val ponto: Ponto) : HomeAction

    /** Fecha o modal de edição */
    data object FecharEdicaoModal : HomeAction

    /** Atualiza a foto no modal de edição */
    data class AtualizarFotoEdicaoModal(
        val uri: Uri?,
        val origem: FotoOrigem = FotoOrigem.NENHUMA
    ) : HomeAction

    /** Remove a foto no modal de edição */
    data object RemoverFotoEdicaoModal : HomeAction

    /** Reprocessa o OCR da foto atual no modal de edição */
    data object ReprocessarOcrEdicaoModal : HomeAction

    /** Salva as alterações do modal de edição */
    data class SalvarEdicaoModal(
        val pontoId: Long,
        val hora: LocalTime,
        val nsr: String?,
        val motivo: MotivoEdicao,
        val detalhes: String?,
        val observacao: String? = null
    ) : HomeAction

    // ── EXCLUSÃO ────────────────────────────────────────────────────────────
    /** Abre o modal de confirmação de exclusão */
    data class AbrirExclusaoModal(val ponto: Ponto) : HomeAction

    /** Fecha o modal de exclusão */
    data object FecharExclusaoModal : HomeAction

    /** Confirma a exclusão do ponto */
    data class ConfirmarExclusaoModal(val pontoId: Long, val motivo: String) : HomeAction

    // ── LOCALIZAÇÃO ─────────────────────────────────────────────────────────
    /** Abre o modal de visualização de localização */
    data class AbrirLocalizacaoModal(val ponto: Ponto) : HomeAction

    /** Fecha o modal de localização */
    data object FecharLocalizacaoModal : HomeAction

    // ── FOTO ────────────────────────────────────────────────────────────────
    /** Abre o modal de visualização de foto */
    data class AbrirFotoModal(val ponto: Ponto) : HomeAction

    /** Fecha o modal de foto */
    data object FecharFotoModal : HomeAction

    /** Salva a foto editada no modal */
    data class SalvarFotoModal(val pontoId: Long, val path: String) : HomeAction

    /** Salva a imagem editada de uma ausência */
    data class SalvarImagemEditadaAusencia(
        val ausenciaId: Long,
        val path: String
    ) : HomeAction


    // ── EVENTOS DE SALDO DO BANCO DE HORAS ────────────────────────────────
    /** Edita um evento de ajuste de saldo exibido na Home */
    data class EditarAjusteSaldo(
        val ajuste: AjusteSaldo,
        val horas: Int,
        val minutos: Int
    ) : HomeAction

    /** Exclui um evento de ajuste de saldo exibido na Home */
    data class ExcluirAjusteSaldo(val ajuste: AjusteSaldo) : HomeAction

    /** Abre o dialog de criação de um novo ajuste de saldo para a data selecionada */
    data object AbrirNovoAjusteSaldo : HomeAction

    /** Fecha o dialog de criação de novo ajuste de saldo */
    data object FecharNovoAjusteSaldo : HomeAction

    /** Alterna Crédito/Débito no formulário de novo ajuste */
    data class AlterarNovoAjusteIsCredito(val isCredito: Boolean) : HomeAction

    /** Atualiza as horas no formulário de novo ajuste */
    data class AlterarNovoAjusteHoras(val horas: Int) : HomeAction

    /** Atualiza os minutos no formulário de novo ajuste */
    data class AlterarNovoAjusteMinutos(val minutos: Int) : HomeAction

    /** Atualiza a justificativa no formulário de novo ajuste */
    data class AlterarNovoAjusteJustificativa(val justificativa: String) : HomeAction

    /** Confirma a criação do novo ajuste de saldo */
    data object SalvarNovoAjusteSaldo : HomeAction

    // ══════════════════════════════════════════════════════════════════════
    // AÇÕES DE NAVEGAÇÃO POR DATA
    // ══════════════════════════════════════════════════════════════════════

    data object DiaAnterior : HomeAction
    data object ProximoDia : HomeAction
    data object IrParaHoje : HomeAction
    data class SelecionarData(val data: LocalDate) : HomeAction

    /** Navega para a data e, assim que os pontos do dia carregarem, abre a edição do ponto indicado. */
    /**
     * Navega para a data do resultado de busca e, assim que os dados do dia
     * carregarem, destaca visualmente o item correspondente na lista (sem abrir modal).
     * Se [pontoId] for informado, o item-alvo (turno do ponto) só é conhecido após
     * carregar os intervalos do dia; caso contrário [itemKey] já é o alvo definitivo.
     */
    data class SelecionarDataEDestacarItem(
        val data: LocalDate,
        val itemKey: String? = null,
        val pontoId: Long? = null
    ) : HomeAction

    /** Limpa o item destacado pela busca, ex.: após o destaque expirar. */
    data object LimparItemDestacado : HomeAction
    data object AbrirDatePicker : HomeAction
    data object FecharDatePicker : HomeAction

    // ══════════════════════════════════════════════════════════════════════
    // AÇÕES DE EMPREGO
    // ══════════════════════════════════════════════════════════════════════

    data object AbrirSeletorEmprego : HomeAction
    data object FecharSeletorEmprego : HomeAction
    data class SelecionarEmprego(val emprego: Emprego) : HomeAction
    data object NavegarParaNovoEmprego : HomeAction
    data object NavegarParaEditarEmprego : HomeAction
    data object AbrirMenuEmprego : HomeAction
    data object FecharMenuEmprego : HomeAction
    data object RecarregarConfiguracaoEmprego : HomeAction

    /** Home voltou a ficar visível; [instanteSaidaMs] é o momento em que o app saiu de vista (null = não saiu). */
    data class RetornouAoPrimeiroPlano(val instanteSaidaMs: Long?) : HomeAction

    // ══════════════════════════════════════════════════════════════════════
    // AÇÕES DE NAVEGAÇÃO
    // ══════════════════════════════════════════════════════════════════════

    data class EditarPonto(val pontoId: Long) : HomeAction
    data object NavegarParaHistorico : HomeAction
    data object NavegarParaConfiguracoes : HomeAction
    data object NavegarParaBackup : HomeAction
    data object NavegarParaEditarJornada : HomeAction

    // ══════════════════════════════════════════════════════════════════════
    // AÇÕES INTERNAS
    // ══════════════════════════════════════════════════════════════════════

    data object AtualizarHora : HomeAction
    data object LimparErro : HomeAction
    data class SetErroInline(val mensagem: String?) : HomeAction
    data object RecarregarDados : HomeAction
    data class MostrarMensagem(val mensagem: String) : HomeAction
    data class DefinirEstiloResumoDia(val estilo: EstiloResumoDia) : HomeAction

    /** Envia o dia selecionado (texto + fotos opcionais) pelo seletor do Android. */
    data class CompartilharDia(
        val opcoes: br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
    ) : HomeAction
    data class DefinirResumoBotaoRegistroFixos(val fixo: Boolean) : HomeAction

    // ══════════════════════════════════════════════════════════════════════
    // AÇÕES DE CICLO DE BANCO DE HORAS
    // ══════════════════════════════════════════════════════════════════════

    data object AbrirDialogFechamentoCiclo : HomeAction
    data object FecharDialogFechamentoCiclo : HomeAction
    data class ConfirmarFechamentoCiclo(val saldoAnterior: Long, val motivo: String) : HomeAction
    data object NavegarParaHistoricoCiclos : HomeAction
    data object NavegarParaGraficosDoCiclo : HomeAction

    // ══════════════════════════════════════════════════════════════════════
    // AÇÕES DE AUSÊNCIA
    // ══════════════════════════════════════════════════════════════════════

    data object AdicionarAusencia : HomeAction
    data object AdicionarFeriado : HomeAction
    data class EditarFeriado(val feriado: Feriado) : HomeAction
    data class ExcluirFeriado(val feriado: Feriado) : HomeAction

    data object FecharVisualizacaoAnexoAusencia : HomeAction

    data class SolicitarRemocaoImagemAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data object CancelarRemocaoImagemAusencia : HomeAction

    data class ConfirmarRemocaoImagemAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    /** Abre o hub de férias do emprego ativo. */
    data object AbrirFerias : HomeAction

    data class EditarAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data class SolicitarExcluirAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data object CancelarExcluirAusencia : HomeAction

    data class ConfirmarExcluirAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data class AdicionarImagemAusenciaCamera(
        val ausencia: Ausencia
    ) : HomeAction

    data class AdicionarImagemAusenciaGaleria(
        val ausencia: Ausencia
    ) : HomeAction

    data class RemoverImagemAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data class VerAnexoAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data class EditarImagemAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data class AdicionarAnexoAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    data class ExcluirAusencia(
        val ausencia: Ausencia
    ) : HomeAction

    /** Abre a janela de documentos (aviso, recibo...) da férias. */
    data class AbrirDocumentosFerias(
        val ausencia: Ausencia
    ) : HomeAction

    data object FecharDocumentosFerias : HomeAction
}
