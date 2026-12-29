// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AuthRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.data.remote.firebase.FirebaseAuthBridge
import br.com.tlmacedo.meuponto.data.service.EstadoExclusaoConta
import br.com.tlmacedo.meuponto.data.service.LimpezaDadosUsuario
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.di.IoDispatcher
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.auth.TextoAuth
import br.com.tlmacedo.meuponto.util.security.SenhaHasher
import br.com.tlmacedo.meuponto.worker.AgendadorTarefasApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    private val marcadorExclusao: MarcadorExclusaoConta,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AuthRepository {

    private val _usuarioLogado = MutableStateFlow<Usuario?>(null)

    override suspend fun login(email: String, senha: String): Result<Usuario> {
        return try {
            val entity = usuarioDao.buscarPorEmail(email)
                ?: return TextoAuth.USUARIO_NAO_ENCONTRADO.texto().comoFalha()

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

                else -> return TextoAuth.SENHA_INCORRETA.texto().comoFalha()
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
                ?: return TextoAuth.USUARIO_NAO_ENCONTRADO.texto().comoFalha()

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
                return TextoAuth.EMAIL_JA_CADASTRADO.texto().comoFalha()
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
            ?: return TextoAuth.CONTA_NAO_ENCONTRADA_PARA_EMAIL.texto().comoFalha()

        // Cobre contas locais criadas antes desta funcionalidade existir.
        firebaseAuthBridge.garantirUsuarioExiste(email)

        return firebaseAuthBridge.enviarEmailRecuperacaoSenha(email).fold(
            onSuccess = { Result.success(Unit) },
            onFailure = {
                TextoAuth.EMAIL_RECUPERACAO_FALHOU.texto().comoFalha()
            }
        )
    }

    /* Com marcador na partida, a navegação já nasce segura, até a retomada decidir o destino. */
    private val _exclusaoSegurandoNavegacao = MutableStateFlow(marcadorExclusao.existe())
    override val exclusaoSegurandoNavegacao: StateFlow<Boolean> =
        _exclusaoSegurandoNavegacao.asStateFlow()

    private val _avisoExclusao = MutableStateFlow<ResultadoExclusaoConta?>(null)
    override val avisoExclusao: StateFlow<ResultadoExclusaoConta?> = _avisoExclusao.asStateFlow()

    private val _idaAoInicioPendente = MutableStateFlow(false)
    override val idaAoInicioPendente: StateFlow<Boolean> = _idaAoInicioPendente.asStateFlow()

    /** Exclusão e retomada nunca rodam juntas. */
    private val travaExclusao = Mutex()

    override fun confirmarAvisoExclusao() {
        if (_avisoExclusao.value == null) return
        irAoInicio()
        _avisoExclusao.value = null
    }

    override fun consumirIdaAoInicio() {
        _idaAoInicioPendente.value = false
    }

    private fun irAoInicio() {
        marcadorExclusao.limpar()
        _idaAoInicioPendente.value = true
        _exclusaoSegurandoNavegacao.value = false
    }

    /** Com aviso, a ida ao início (e o fim do marcador) espera o "Entendi". */
    private fun encerrarExclusao(resultado: ResultadoExclusaoConta?) {
        when {
            resultado == null -> _exclusaoSegurandoNavegacao.value = false
            resultado.temAviso -> _avisoExclusao.value = resultado
            else -> irAoInicio()
        }
    }

    /*
     * Chamado da thread principal pela tela: o Room recusa clearAllTables() nela.
     * NonCancellable: fechar a tela não pode deixar o banco apagado e o resto intacto.
     * As esperas por rede e serviços têm limite de tempo; se o processo morrer no meio, o marcador
     * permite retomar na próxima partida (ver retomarExclusaoPendente).
     */
    override suspend fun excluirConta(): Result<ResultadoExclusaoConta> =
        withContext(NonCancellable + ioDispatcher) {
            travaExclusao.withLock { executarExclusao() }
        }

    private suspend fun executarExclusao(): Result<ResultadoExclusaoConta> {
        _exclusaoSegurandoNavegacao.value = true
        // Define o que pode voltar a ser agendado no fim (backup e sync exigem os dados).
        var dadosPreservados = true
        var bancoIncerto = false
        var agendamentosCancelados = false
        var marcadorGravado = false
        var concluido: ResultadoExclusaoConta? = null
        return try {
            // Sem cancelar as tarefas, um backup automático poderia enviar o banco já vazio.
            val falhasAgendamento = limpezaDados.cancelarAgendamentos()
            if (LimpezaDadosUsuario.PASSO_TAREFAS in falhasAgendamento) {
                throw IOException(falhasAgendamento.joinToString(prefix = "exclusao_incompleta:"))
            }
            agendamentosCancelados = true
            var limpezaIncompleta = falhasAgendamento.isNotEmpty()

            // Antes de apagar: sem o marcador gravado, a exclusão não começa.
            marcadorExclusao.marcarInicio()
            marcadorGravado = true

            // Se o banco não for apagado, aborta antes de remover o que ele referencia.
            try {
                database.clearAllTables()
                dadosPreservados = false
            } catch (e: Exception) {
                // clearAllTables() pode falhar depois do commit: confere se os dados continuam lá.
                val restaramDados = conferirDadosNoBanco() ?: conferirDadosNoBanco()
                dadosPreservados = restaramDados == true
                bancoIncerto = restaramDados == null
                // Sem certeza de que o banco está vazio, não apaga mais nada.
                if (restaramDados != false) throw e
                Timber.e(e, "Exclusão de conta: banco apagado, mas com erro")
                limpezaIncompleta = true
            }
            gravarNoMarcador { registrarBancoApagado() }

            // Com o banco apagado não há volta: falhas daqui em diante viram aviso, não erro.
            if (apagarForaDoBanco()) limpezaIncompleta = true
            val contaExcluida = excluirContaRemota()

            val resultado = ResultadoExclusaoConta(
                contaOnlinePendente = !contaExcluida,
                limpezaIncompleta = limpezaIncompleta
            )
            gravarNoMarcador { registrarResultado(resultado) }
            logout()
            concluido = resultado
            Result.success(resultado)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao excluir conta")
            // Na dúvida sobre o banco, o marcador fica: a próxima partida confere de novo.
            if (dadosPreservados && marcadorGravado) marcadorExclusao.limpar()
            Result.failure(e)
        } finally {
            // O app segue sem reiniciar o processo: repõe o geofence e as tarefas canceladas.
            if ((dadosPreservados || bancoIncerto) && agendamentosCancelados) limpezaDados.reporGeofence()
            reagendar(dadosPreservados)
            encerrarExclusao(concluido)
        }
    }

    override suspend fun retomarExclusaoPendente() {
        withContext(NonCancellable + ioDispatcher) {
            travaExclusao.withLock {
                // Aviso já na tela: nada a repetir.
                if (_avisoExclusao.value != null) return@withLock
                val estado = marcadorExclusao.ler() ?: return@withLock
                _exclusaoSegurandoNavegacao.value = true
                var dadosPreservados = false
                var concluido: ResultadoExclusaoConta? = null
                try {
                    /*
                     * Confere o banco em qualquer fase. Antes de o banco ser apagado, dados
                     * significam que a exclusão não aconteceu. Depois, significam dados novos (um
                     * backup restaurado, ou um marcador que não pôde ser removido): nos dois casos
                     * nada é apagado.
                     */
                    val restaramDados = conferirDadosNoBanco()
                    if (restaramDados == false) {
                        concluido = concluirExclusao(estado)
                    } else {
                        Timber.w("Exclusão de conta: retomada sem apagar, banco=%s", restaramDados)
                        if (restaramDados == true) {
                            dadosPreservados = true
                            marcadorExclusao.limpar()
                        }
                        limpezaDados.reporGeofence()
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Exclusão de conta: falha ao retomar")
                } finally {
                    reagendar(dadosPreservados)
                    encerrarExclusao(concluido)
                }
            }
        }
    }

    /**
     * Repete a limpeza (idempotente) com o banco sem usuário nem emprego. Sem resultado registrado,
     * a conta online não tem confirmação de exclusão e conta como pendente. A limpeza incompleta
     * vale só pela tentativa de agora: o aviso some quando a repetição dá certo.
     */
    private suspend fun concluirExclusao(estado: EstadoExclusaoConta): ResultadoExclusaoConta {
        val anterior = estado.resultado
        val falhasAgendamento = limpezaDados.cancelarAgendamentos()
        /*
         * A conferência só olha usuário e emprego: as outras tabelas podem não ter sido apagadas.
         * Apaga de novo em qualquer fase (é idempotente) e só registra o banco como apagado se der
         * certo, para a próxima partida tentar outra vez.
         */
        val falhouBanco = try {
            database.clearAllTables()
            false
        } catch (e: Exception) {
            Timber.e(e, "Exclusão de conta: falha ao apagar o banco na retomada")
            true
        }
        gravarNoMarcador { if (anterior == null && !falhouBanco) registrarBancoApagado() }
        val falhouLimpeza = apagarForaDoBanco()
        encerrarSessaoRemota()
        logout()
        val resultado = ResultadoExclusaoConta(
            contaOnlinePendente = anterior?.contaOnlinePendente ?: true,
            limpezaIncompleta = falhouBanco || falhouLimpeza || falhasAgendamento.isNotEmpty()
        )
        gravarNoMarcador { registrarResultado(resultado) }
        return resultado
    }

    /** `null` quando não foi possível conferir. */
    private suspend fun conferirDadosNoBanco(): Boolean? = try {
        usuarioDao.buscarPrimeiro() != null || database.empregoDao().contarTodos() > 0
    } catch (e: Exception) {
        Timber.e(e, "Exclusão de conta: falha ao conferir o banco")
        null
    }

    /** Devolve se algo essencial ficou para trás. */
    private suspend fun apagarForaDoBanco(): Boolean {
        val falhas = try {
            limpezaDados.apagarDados()
        } catch (e: Exception) {
            Timber.e(e, "Exclusão de conta: falha na limpeza local")
            listOf("limpeza")
        }
        if (falhas.isNotEmpty()) Timber.w("Exclusão de conta: limpeza incompleta em %s", falhas)
        return falhas.isNotEmpty()
    }

    /** Depois de o banco apagado, uma falha ao atualizar o marcador não interrompe a exclusão. */
    private inline fun gravarNoMarcador(gravacao: MarcadorExclusaoConta.() -> Unit) {
        try {
            marcadorExclusao.gravacao()
        } catch (e: Exception) {
            Timber.e(e, "Exclusão de conta: falha ao atualizar o marcador")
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
        encerrarSessaoRemota()
        return excluida
    }

    /** A sessão do Firebase guarda o e-mail no aparelho, mesmo quando a exclusão remota falha. */
    private fun encerrarSessaoRemota() {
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
                _usuarioLogado.value ?: return TextoAuth.NENHUM_USUARIO_LOGADO.texto().comoFalha()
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
