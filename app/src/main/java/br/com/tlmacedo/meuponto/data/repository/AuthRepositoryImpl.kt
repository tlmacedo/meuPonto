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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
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

    // Chamado da thread principal pela tela: o Room recusa clearAllTables() nela.
    override suspend fun excluirConta(): Result<Unit> = withContext(ioDispatcher) {
        try {
            // Agendamentos primeiro: um backup automático não pode enviar o banco já vazio.
            val falhas = limpezaDados.cancelarAgendamentos().toMutableList()
            // Se o banco não for apagado, aborta antes de remover o que ele referencia.
            database.clearAllTables()
            falhas += limpezaDados.apagarDados()
            if (falhas.isNotEmpty()) {
                // Repetir a exclusão é seguro: todos os passos aceitam dados já apagados.
                throw IOException(falhas.joinToString(prefix = "exclusao_incompleta:"))
            }
            excluirContaRemota()
            logout()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Erro ao excluir conta")
            Result.failure(e)
        }
    }

    /** Best-effort: falha remota (ex.: exige login recente) não bloqueia a exclusão local. */
    private suspend fun excluirContaRemota() {
        firebaseAuthBridge.excluirUsuarioAtual().onFailure {
            Timber.w(it, "Exclusão de conta: a conta no Firebase NÃO foi excluída. Motivo: %s", it.message)
        }
        // A sessão do Firebase guarda o e-mail no aparelho, mesmo quando a exclusão remota falha.
        firebaseAuthBridge.sair()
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
}
