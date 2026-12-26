// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AuthRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.data.remote.firebase.FirebaseAuthBridge
import br.com.tlmacedo.meuponto.data.service.LimpezaDadosUsuario
import br.com.tlmacedo.meuponto.di.IoDispatcher
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.util.security.SenhaHasher
import br.com.tlmacedo.meuponto.worker.AgendadorTarefasApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

    private val _exclusaoSegurandoNavegacao = MutableStateFlow(false)
    override val exclusaoSegurandoNavegacao: StateFlow<Boolean> =
        _exclusaoSegurandoNavegacao.asStateFlow()

    override fun liberarNavegacaoAposExclusao() {
        _exclusaoSegurandoNavegacao.value = false
    }

    /*
     * Chamado da thread principal pela tela: o Room recusa clearAllTables() nela.
     * NonCancellable: fechar a tela não pode deixar o banco apagado e o resto intacto.
     * Por isso, tudo o que pode ficar sem resposta aqui tem limite de tempo.
     */
    override suspend fun excluirConta(): Result<ResultadoExclusaoConta> =
        withContext(NonCancellable + ioDispatcher) {
            _exclusaoSegurandoNavegacao.value = true
            // Define o que pode voltar a ser agendado no fim (backup e sync exigem os dados).
            var dadosPreservados = true
            var agendamentosCancelados = false
            var temAviso = false
            try {
                // Sem cancelar as tarefas, um backup automático poderia enviar o banco já vazio.
                val falhasAgendamento = limpezaDados.cancelarAgendamentos()
                if (LimpezaDadosUsuario.PASSO_TAREFAS in falhasAgendamento) {
                    throw IOException(falhasAgendamento.joinToString(prefix = "exclusao_incompleta:"))
                }
                agendamentosCancelados = true
                var limpezaIncompleta = falhasAgendamento.isNotEmpty()

                // Se o banco não for apagado, aborta antes de remover o que ele referencia.
                try {
                    database.clearAllTables()
                    dadosPreservados = false
                } catch (e: Exception) {
                    // clearAllTables() pode falhar depois do commit: confere se os dados continuam lá.
                    val restaramDados = runCatching {
                        usuarioDao.buscarPrimeiro() != null || database.empregoDao().contarTodos() > 0
                    }.getOrNull()
                    dadosPreservados = restaramDados == true
                    // Sem certeza de que o banco está vazio, não apaga mais nada.
                    if (restaramDados != false) throw e
                    Timber.e(e, "Exclusão de conta: banco apagado, mas com erro")
                    limpezaIncompleta = true
                }

                // Com o banco apagado não há volta: falhas daqui em diante viram aviso, não erro.
                val falhas = try {
                    limpezaDados.apagarDados()
                } catch (e: Exception) {
                    Timber.e(e, "Exclusão de conta: falha na limpeza local")
                    listOf("limpeza")
                }
                if (falhas.isNotEmpty()) {
                    Timber.w("Exclusão de conta: limpeza incompleta em %s", falhas)
                    limpezaIncompleta = true
                }
                val contaExcluida = excluirContaRemota()
                logout()

                val resultado = ResultadoExclusaoConta(
                    contaOnlinePendente = !contaExcluida,
                    limpezaIncompleta = limpezaIncompleta
                )
                temAviso = resultado.temAviso
                Result.success(resultado)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao excluir conta")
                Result.failure(e)
            } finally {
                // O app segue sem reiniciar o processo: repõe o geofence e as tarefas canceladas.
                if (dadosPreservados && agendamentosCancelados) limpezaDados.reporGeofence()
                reagendar(dadosPreservados)
                // `update`: se a tela já liberou (foi descartada), não volta a segurar.
                _exclusaoSegurandoNavegacao.update { it && temAviso }
            }
        }

    /** Não lança: um erro aqui não pode trocar o resultado da exclusão. */
    private suspend fun reagendar(dadosPreservados: Boolean) {
        try {
            withTimeoutOrNull(LIMITE_REAGENDAMENTO_MS) {
                agendadorTarefas.agendar(dadosPreservados = dadosPreservados)
            } ?: Timber.w("Exclusão de conta: tempo esgotado ao reagendar as tarefas")
        } catch (e: Exception) {
            Timber.e(e, "Exclusão de conta: falha ao reagendar as tarefas")
        }
    }

    /**
     * Best-effort: falha remota (ex.: exige login recente) não bloqueia a exclusão local.
     * Devolve se a conta online foi mesmo excluída.
     */
    private suspend fun excluirContaRemota(): Boolean {
        val excluida = try {
            val resultado = withTimeoutOrNull(LIMITE_REMOTO_MS) {
                firebaseAuthBridge.excluirUsuarioAtual()
            } ?: Result.failure(IOException("tempo_esgotado_firebase"))
            resultado.onFailure {
                Timber.w(it, "Exclusão de conta: a conta no Firebase NÃO foi excluída. Motivo: %s", it.message)
            }.isSuccess
        } catch (e: Exception) {
            Timber.w(e, "Exclusão de conta: a conta no Firebase NÃO foi excluída")
            false
        }
        // A sessão do Firebase guarda o e-mail no aparelho, mesmo quando a exclusão remota falha.
        try {
            firebaseAuthBridge.sair()
        } catch (e: Exception) {
            Timber.e(e, "Exclusão de conta: falha ao encerrar a sessão do Firebase")
        }
        return excluida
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
        const val LIMITE_REAGENDAMENTO_MS = 30_000L
    }
}
