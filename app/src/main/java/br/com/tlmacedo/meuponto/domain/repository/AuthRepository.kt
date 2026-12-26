package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    suspend fun login(email: String, senha: String): Result<Usuario>
    suspend fun loginPorEmail(email: String): Result<Usuario>
    suspend fun register(
        nome: String,
        email: String,
        senha: String,
        apelido: String? = null
    ): Result<Usuario>
    suspend fun recuperarSenha(email: String): Result<Unit>
    /** Falha só quando nada foi apagado; depois disso, o que ficou pendente vem no resultado. */
    suspend fun excluirConta(): Result<ResultadoExclusaoConta>

    /**
     * `true` enquanto a exclusão roda e, havendo aviso, até a tela liberar. A navegação não pode
     * reagir ao app esvaziado nesse intervalo, ou o aviso se perde.
     */
    val exclusaoSegurandoNavegacao: StateFlow<Boolean>
    fun liberarNavegacaoAposExclusao()
    suspend fun logout()
    fun observarUsuarioLogado(): Flow<Usuario?>
    suspend fun isUsuarioLogado(): Boolean
    suspend fun atualizarApelido(apelido: String): Result<Unit>
    suspend fun obterApelidoUltimoUsuario(): String?
}
