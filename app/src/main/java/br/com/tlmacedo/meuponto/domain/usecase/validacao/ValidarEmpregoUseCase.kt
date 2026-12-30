package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import javax.inject.Inject

/**
 * Caso de uso para validar um emprego antes de persistir.
 */
class ValidarEmpregoUseCase @Inject constructor(
    private val empregoRepository: EmpregoRepository
) {
    sealed class ResultadoValidacao {
        data object Valido : ResultadoValidacao()
        data class Invalido(val erros: List<ErroValidacao>) : ResultadoValidacao() {
            /** Um texto por erro, na ordem em que foram achados; quem mostra resolve cada um (C-88). */
            val textos: List<TextoDominio> get() = erros.map { it.texto }
        }

        val isValido: Boolean get() = this is Valido
    }

    sealed class ErroValidacao(val texto: TextoDominio, val codigo: String) {
        data object NomeVazio : ErroValidacao(TextoValidacao.EMPREGO_NOME_OBRIGATORIO.texto(), "NOME_VAZIO")
        data object NomeMuitoCurto : ErroValidacao(TextoValidacao.EMPREGO_NOME_CURTO.texto(), "NOME_CURTO")
        data object NomeMuitoLongo : ErroValidacao(TextoValidacao.EMPREGO_NOME_LONGO.texto(), "NOME_LONGO")
        data class NomeDuplicado(val nome: String) :
            ErroValidacao(TextoValidacao.EMPREGO_NOME_DUPLICADO.texto(nome), "NOME_DUPLICADO")
    }

    suspend operator fun invoke(emprego: Emprego): ResultadoValidacao {
        val erros = mutableListOf<ErroValidacao>()

        // Validação do nome
        when {
            emprego.nome.isBlank() -> erros.add(ErroValidacao.NomeVazio)
            emprego.nome.length < 2 -> erros.add(ErroValidacao.NomeMuitoCurto)
            emprego.nome.length > 100 -> erros.add(ErroValidacao.NomeMuitoLongo)
        }

        // Verifica duplicidade (exceto para o próprio emprego em edição)
        if (emprego.nome.isNotBlank()) {
            val existentes = empregoRepository.buscarAtivos()
            val duplicado = existentes.find {
                it.nome.equals(emprego.nome, ignoreCase = true) && it.id != emprego.id
            }
            if (duplicado != null) {
                erros.add(ErroValidacao.NomeDuplicado(emprego.nome))
            }
        }

        return if (erros.isEmpty()) {
            ResultadoValidacao.Valido
        } else {
            ResultadoValidacao.Invalido(erros)
        }
    }
}
