package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado

sealed class ChamadoDetailUiState {
    object Loading : ChamadoDetailUiState()
    data class Success(val chamado: Chamado, val historico: List<HistoricoChamado>) :
        ChamadoDetailUiState()
    data class Error(val message: String) : ChamadoDetailUiState()
}

/**
 * Estado da importação de resposta.
 *
 * @param processando          Operação em andamento (parse ou aplicação)
 * @param previa               Dados parseados aguardando confirmação do usuário (exibe dialog)
 * @param sucesso              Importação concluída com sucesso
 * @param erro                 Mensagem de erro a exibir
 * @param avisoDivergenciaNome Aviso (não bloqueante) quando o nome do usuário no manifest
 *                             diverge do nome registrado localmente no dispositivo.
 */
data class ChamadoImportState(
    val processando: Boolean = false,
    val previa: RespostaChamado? = null,
    val sucesso: Boolean = false,
    val erro: String? = null,
    val avisoDivergenciaNome: String? = null
)

/**
 * Estado da exportação de resposta do usuário.
 *
 * @param processando  ZIP sendo gerado
 * @param pacote       ZIP pronto para compartilhar (exibe chooser)
 * @param erro         Mensagem de erro a exibir
 */
data class ChamadoExportState(
    val processando: Boolean = false,
    val pendingSharePackage: ChamadoPackageResult? = null,
    val ultimoPacoteChamado: ChamadoPackageResult? = null,
    val ultimaRespostaUsuario: ChamadoPackageResult? = null,
    val erro: String? = null,
    val mensagem: String? = null
)
