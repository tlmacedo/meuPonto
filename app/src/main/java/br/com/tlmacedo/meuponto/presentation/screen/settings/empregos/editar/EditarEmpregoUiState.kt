// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/editar/EditarEmpregoUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import java.time.LocalDate

/**
 * Estado da tela de edição/criação de emprego.
 */
data class EditarEmpregoUiState(
    val empregoId: Long? = null,
    val isNovoEmprego: Boolean = true,
    val nome: String = "",
    val nomeErro: String? = null,
    val apelido: String = "",
    val endereco: String = "",
    val descricao: String = "",
    val dataInicioTrabalho: LocalDate? = null,
    val dataTerminoTrabalho: LocalDate? = null,
    val logo: String? = null,

    // DADOS ORIGINAIS (para comparação e salvamento granular)
    val originalNome: String = "",
    val originalApelido: String = "",
    val originalEndereco: String = "",
    val originalDescricao: String = "",
    val originalDataInicioTrabalho: LocalDate? = null,
    val originalDataTerminoTrabalho: LocalDate? = null,
    val originalLogo: String? = null,

    // OPÇÕES DE REGISTRO ORIGINAIS: a tela não edita mais estas opções (vivem em "Opções de registro" do emprego),
    // mas o salvar dos dados da empresa as devolve intactas ao caso de uso de atualização.
    val originalHabilitarNsr: Boolean = false,
    val originalTipoNsr: TipoNsr = TipoNsr.NUMERICO,
    val originalHabilitarLocalizacao: Boolean = false,
    val originalLocalizacaoAutomatica: Boolean = false,
    val originalExibirLocalizacaoDetalhes: Boolean = true,
    val originalLatitude: Double? = null,
    val originalLongitude: Double? = null,
    val originalRaioGeofencing: Int = 200,
    val originalFotoHabilitada: Boolean = false,
    val originalFotoObrigatoria: Boolean = false,
    val originalFotoValidarComprovante: Boolean = false,
    val originalComentarioHabilitado: Boolean = true,
    val originalComentarioObrigatorioHoraExtra: Boolean = false,
    val originalExibirDuracaoTurno: Boolean = true,
    val originalExibirDuracaoIntervalo: Boolean = true,

    // CARGO INICIAL (apenas para novos empregos: o cadastro exige função e salário iniciais)
    val funcaoInicial: String = "",
    val salarioInicial: Double? = null,

    // ESTADOS DE UI
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val erro: String? = null,
    val secaoExpandida: SecaoFormulario? = SecaoFormulario.DADOS_BASICOS
) {
    val tituloTela: String = if (isNovoEmprego) "Novo Emprego" else "Dados da empresa"
    val textoBotaoSalvar: String = if (isNovoEmprego) "Criar Emprego" else "Salvar Alterações"

    val temMudancasDadosBasicos: Boolean = !isNovoEmprego && (
            nome != originalNome ||
                    apelido != originalApelido ||
                    endereco != originalEndereco ||
                    descricao != originalDescricao ||
                    dataInicioTrabalho != originalDataInicioTrabalho ||
                    dataTerminoTrabalho != originalDataTerminoTrabalho ||
                    logo != originalLogo
            )

    val temMudancas: Boolean = temMudancasDadosBasicos

    val formularioValido: Boolean = nome.isNotBlank() &&
            nomeErro == null &&
            (!isNovoEmprego || (funcaoInicial.isNotBlank() && (salarioInicial ?: 0.0) > 0.0))
}

/**
 * Seções do formulário. Opções de registro, jornadas e cargos têm telas próprias (hub do emprego).
 */
enum class SecaoFormulario {
    DADOS_BASICOS,

    /** Só na criação: função e salário iniciais (obrigatórios para criar). */
    CARGO_INICIAL
}
