// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/editar/EditarEmpregoAction.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import java.time.LocalDate

/**
 * Ações disponíveis na tela de edição de emprego.
 */
sealed class EditarEmpregoAction {
    // Dados básicos
    data class AlterarNome(val nome: String) : EditarEmpregoAction()
    data class AlterarApelido(val apelido: String) : EditarEmpregoAction()
    data class AlterarEndereco(val endereco: String) : EditarEmpregoAction()
    data class AlterarDescricao(val descricao: String) : EditarEmpregoAction()
    data class AlterarDataInicioTrabalho(val data: LocalDate?) : EditarEmpregoAction()
    data class AlterarDataTerminoTrabalho(val data: LocalDate?) : EditarEmpregoAction()
    data class AlterarLogo(val uri: String?) : EditarEmpregoAction()

    // Cargo Inicial (para criação)
    data class AlterarFuncaoInicial(val funcao: String) : EditarEmpregoAction()
    data class AlterarSalarioInicial(val valor: Double?) : EditarEmpregoAction()

    // UI
    data class ToggleSecao(val secao: SecaoFormulario) : EditarEmpregoAction()
    /** Salvar da tela: na criação cria o emprego; na edição grava os dados da empresa e fica na tela. */
    data object Salvar : EditarEmpregoAction()

    /** "Salvar e sair" do aviso ao sair: grava e só volta se o salvamento der certo. */
    data object SalvarESair : EditarEmpregoAction()

    /** Descartar: volta todos os campos ao valor salvo. */
    data object Descartar : EditarEmpregoAction()
    data object Cancelar : EditarEmpregoAction()
    data object LimparErro : EditarEmpregoAction()
}
