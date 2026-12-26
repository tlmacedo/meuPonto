// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AuthRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.data.remote.firebase.FirebaseAuthBridge
import br.com.tlmacedo.meuponto.data.service.LimpezaDadosUsuario
import br.com.tlmacedo.meuponto.di.IoDispatcher
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.util.security.SenhaHasher
import br.com.tlmacedo.meuponto.worker.AgendadorTarefasApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val usuarioDao: UsuarioDao,
    private val firebaseAuthBridge: FirebaseAuthBridge,
    private val database: MeuPontoDatabase,
    private val limpezaDados: LimpezaDadosUsuario,
    private val agendadorTarefas: AgendadorTarefasApp,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AuthRepository {

    private val _usuarioLogado = MutableStateFlow<Usuario?>(null)

    override suspend fun login(email: String, senha: String): Result<Usuario> {
        return try {
            val entity = usuarioDao.buscarPorEmail(email)
                ?: return Result.failure(Exception("Usuário não encontrado."))

            val senhaValidaLocal = if (entity.senhaSalt.isEmpty()) {
                // Usuário legado (sem salt): comparação direta e migração automática
                entity.senhaHash == senha
            } else {
                SenhaHasher.verificarSenha(senha, entity.senhaSalt, entity.senhaHash)
            }

            val entityAutenticada = when {
                senhaValidaLocal && entity.senhaSalt.isEmpty() -> {
                    // Migrar usuário legado para hash com salt na primeira autenticação bem-sucedida
                    val novoSalt = SenhaHasher.gerarSalt()
                    val novoHash = SenhaHasher.hashSenha(senha, novoSalt)
                    val atualizada = entity.copy(senhaHash = novoHash, senhaSalt = novoSalt)
                    usuarioDao.inserir(atualizada)
                    atualizada
                }

                senhaValidaLocal -> entity

                firebaseAuthBridge.autenticar(email, senha).isSuccess -> {
                    // A senha não bate com o hash local, mas o Firebase confirma: o usuário
                    // definiu essa senha através do link de recuperação por e-mail. Ressincroniza
                    // o hash local para que o login volte a funcionar (inclusive offline).
                    val novoSalt = SenhaHasher.gerarSalt()
                    val novoHash = SenhaHasher.hashSenha(senha, novoSalt)
                    val atualizada = entity.copy(senhaHash = novoHash, senhaSalt = novoSalt)
                    usuarioDao.inserir(atualizada)
                    atualizada
                }

                else -> return Result.failure(Exception("Senha incorreta."))
            }

            val usuario = Usuario(
                id = entityAutenticada.id,
                nome = entityAutenticada.nome,
                email = entityAutenticada.email,
                apelido = entityAutenticada.apelido,
                biometriaHabilitada = entityAutenticada.biometriaHabilitada
            )
            _usuarioLogado.value = usuario
            Result.success(usuario)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun loginPorEmail(email: String): Result<Usuario> {
        return try {
            val entity = usuarioDao.buscarPorEmail(email)
                ?: return Result.failure(Exception("Usuário não encontrado."))

            val usuario = Usuario(
                id = entity.id,
                nome = entity.nome,
                email = entity.email,
                apelido = entity.apelido,
                biometriaHabilitada = entity.biometriaHabilitada
            )
            _usuarioLogado.value = usuario
            Result.success(usuario)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun register(
        nome: String,
        email: String,
        senha: String,
        apelido: String?
    ): Result<Usuario> {
        return try {
            val existente = usuarioDao.buscarPorEmail(email)
            if (existente != null) {
                return Result.failure(Exception("E-mail já cadastrado."))
            }

            val novoId = UUID.randomUUID().toString()
            val salt = SenhaHasher.gerarSalt()
            val entity = UsuarioEntity(
                id = novoId,
                nome = nome,
                email = email,
                apelido = apelido,
                senhaHash = SenhaHasher.hashSenha(senha, salt),
                senhaSalt = salt,
                biometriaHabilitada = false
            )
            usuarioDao.inserir(entity)

            // Espelha a conta no Firebase Auth (best-effort) para viabilizar a recuperação
            // de senha por e-mail mais tarde. Se falhar (offline, etc.), o registro local
            // segue válido; recuperarSenha() tenta criar a conta Firebase novamente na hora.
            firebaseAuthBridge.registrar(email, senha)

            val usuario = Usuario(
                id = novoId,
                nome = nome,
                email = email,
                apelido = apelido,
                biometriaHabilitada = false
            )
            _usuarioLogado.value = usuario
            Result.success(usuario)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recuperarSenha(email: String): Result<Unit> {
        usuarioDao.buscarPorEmail(email)
            ?: return Result.failure(Exception("Não encontramos uma conta com este e-mail."))

        // Cobre contas locais criadas antes desta funcionalidade existir.
        firebaseAuthBridge.garantirUsuarioExiste(email)

        return firebaseAuthBridge.enviarEmailRecuperacaoSenha(email).fold(
            onSuccess = { Result.success(Unit) },
            onFailure = {
                Result.failure(Exception("Não foi possível enviar o e-mail de recuperação. Tente novamente mais tarde."))
            }
        )
    }

    /*
     * Chamado da thread principal pela tela: o Room recusa clearAllTables() nela.
     * NonCancellable: fechar a tela não pode deixar o banco apagado e o resto intacto.
     */
    override suspend fun excluirConta(): Result<Unit> = withContext(NonCancellable + ioDispatcher) {
        // Define o que pode voltar a ser agendado no fim (backup e sync exigem os dados).
        var dadosPreservados = true
        try {
            // Sem cancelar as tarefas, um backup automático poderia enviar o banco já vazio.
            val falhasTarefas = limpezaDados.cancelarAgendamentos()
            if (falhasTarefas.isNotEmpty()) throw exclusaoIncompleta(falhasTarefas)

            // Se o banco não for apagado, aborta antes de remover o que ele referencia.
            try {
                database.clearAllTables()
                dadosPreservados = false
            } catch (e: Exception) {
                // clearAllTables() pode falhar depois do commit: confere se os dados continuam lá.
                dadosPreservados = runCatching { usuarioDao.buscarPrimeiro() != null }.getOrDefault(false)
                throw e
            }

            // Com o banco apagado, a etapa remota e o logout acontecem mesmo com falhas locais.
            val falhas = limpezaDados.apagarDados()
            excluirContaRemota()
            logout()
            // Repetir a exclusão é seguro: todos os passos aceitam dados já apagados.
            if (falhas.isNotEmpty()) throw exclusaoIncompleta(falhas)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao excluir conta")
            Result.failure(e)
        } finally {
            // O app segue sem reiniciar o processo: repõe o que foi cancelado.
            agendadorTarefas.agendar(dadosPreservados = dadosPreservados)
        }
    }

    private fun exclusaoIncompleta(passos: List<String>) =
        IOException(passos.joinToString(prefix = "exclusao_incompleta:"))

    /** Best-effort: falha remota (ex.: exige login recente) não bloqueia a exclusão local. */
    private suspend fun excluirContaRemota() {
        try {
            // Limite de tempo: sob NonCancellable, uma chamada sem resposta prenderia a tela.
            val resultado = withTimeoutOrNull(LIMITE_REMOTO_MS) {
                firebaseAuthBridge.excluirUsuarioAtual()
            } ?: Result.failure(IOException("Tempo esgotado ao falar com o Firebase"))
            resultado.onFailure {
                Timber.w(it, "Exclusão de conta: a conta no Firebase NÃO foi excluída. Motivo: %s", it.message)
            }
        } catch (e: Exception) {
            Timber.w(e, "Exclusão de conta: a conta no Firebase NÃO foi excluída")
        }
        // A sessão do Firebase guarda o e-mail no aparelho, mesmo quando a exclusão remota falha.
        try {
            firebaseAuthBridge.sair()
        } catch (e: Exception) {
            Timber.e(e, "Exclusão de conta: falha ao encerrar a sessão do Firebase")
        }
    }

    override suspend fun logout() {
        _usuarioLogado.value = null
    }

    override fun observarUsuarioLogado(): Flow<Usuario?> = _usuarioLogado.asStateFlow()

    override suspend fun isUsuarioLogado(): Boolean = _usuarioLogado.value != null

    override suspend fun atualizarApelido(apelido: String): Result<Unit> {
        return try {
            val usuario =
                _usuarioLogado.value ?: return Result.failure(Exception("Nenhum usuário logado."))
            usuarioDao.atualizarApelido(usuario.id, apelido)
            _usuarioLogado.value = usuario.copy(apelido = apelido)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun obterApelidoUltimoUsuario(): String? {
        val loggedInApelido = _usuarioLogado.value?.apelido
        if (loggedInApelido != null) return loggedInApelido

        return usuarioDao.buscarPrimeiro()?.apelido
    }

    private companion object {
        const val LIMITE_REMOTO_MS = 15_000L
    }
}
