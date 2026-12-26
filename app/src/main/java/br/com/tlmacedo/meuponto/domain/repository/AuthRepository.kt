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
    /**
     * Falha quando nada foi apagado ou quando, depois de um erro ao apagar o banco, não foi possível
     * conferir se os dados continuam lá (nada mais é apagado, e a próxima partida confere de novo).
     * Com o banco apagado, é sucesso, e o que ficou pendente vem no resultado.
     */
    suspend fun excluirConta(): Result<ResultadoExclusaoConta>

    /** Na partida do app: conclui uma exclusão que a morte do processo deixou pela metade. */
    suspend fun retomarExclusaoPendente()

    /**
     * `true` enquanto a exclusão (ou a retomada) roda e, havendo aviso, até o "Entendi". A
     * navegação não pode reagir ao app esvaziado nesse intervalo.
     */
    val exclusaoSegurandoNavegacao: StateFlow<Boolean>

    /** Pendências a mostrar antes de ir ao início; quem controla a raiz exibe. */
    val avisoExclusao: StateFlow<ResultadoExclusaoConta?>
    fun confirmarAvisoExclusao()

    /** `true` quando a raiz deve levar a pessoa ao onboarding. */
    val idaAoInicioPendente: StateFlow<Boolean>
    fun consumirIdaAoInicio()

    suspend fun logout()
    fun observarUsuarioLogado(): Flow<Usuario?>
    suspend fun isUsuarioLogado(): Boolean
    suspend fun atualizarApelido(apelido: String): Result<Unit>
    suspend fun obterApelidoUltimoUsuario(): String?
}
