package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.data.remote.firebase.FirebaseAuthBridge
import br.com.tlmacedo.meuponto.data.service.EstadoExclusaoConta
import br.com.tlmacedo.meuponto.data.service.LimpezaDadosUsuario
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.auth.TextoAuth
import br.com.tlmacedo.meuponto.util.security.SenhaHasher
import br.com.tlmacedo.meuponto.worker.AgendadorTarefasApp
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class AuthRepositoryImplTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var marcador: MarcadorExclusaoConta

    private lateinit var usuarioDao: UsuarioDao
    private lateinit var firebaseAuthBridge: FirebaseAuthBridge
    private lateinit var database: MeuPontoDatabase
    private lateinit var limpezaDados: LimpezaDadosUsuario
    private lateinit var agendador: AgendadorTarefasApp
    private lateinit var authRepository: AuthRepositoryImpl

    @Before
    fun setup() {
        usuarioDao = mockk(relaxed = true)
        database = mockk(relaxed = true)
        limpezaDados = mockk()
        coEvery { limpezaDados.cancelarAgendamentos() } returns emptyList()
        coEvery { limpezaDados.apagarDados() } returns emptyList()
        coEvery { limpezaDados.reporGeofence() } returns Unit
        agendador = mockk(relaxUnitFun = true)

        firebaseAuthBridge = mockk(relaxUnitFun = true)
        coEvery { firebaseAuthBridge.registrar(any(), any()) } returns Result.success(Unit)
        coEvery { firebaseAuthBridge.autenticar(any(), any()) } returns
            Result.failure(Exception("Credenciais inválidas"))
        coEvery { firebaseAuthBridge.garantirUsuarioExiste(any()) } returns Result.success(Unit)
        coEvery { firebaseAuthBridge.enviarEmailRecuperacaoSenha(any()) } returns Result.success(Unit)
        coEvery { firebaseAuthBridge.excluirUsuarioAtual() } returns Result.success(Unit)

        marcador = MarcadorExclusaoConta(mockk { every { noBackupFilesDir } returns pasta.root })
        authRepository = comDispatcher(Dispatchers.Unconfined)
    }

    // ── Testes de login com hash (fluxo novo) ─────────────────────────────

    @Test
    fun `login deve retornar sucesso com senha hasheada corretamente`() = runTest {
        val email = "teste@teste.com"
        val senha = "minha_senha_segura"
        val salt = SenhaHasher.gerarSalt()
        val hash = SenhaHasher.hashSenha(senha, salt)

        val usuarioEntity = UsuarioEntity(
            id = "1", nome = "Teste", email = email,
            senhaHash = hash, senhaSalt = salt, biometriaHabilitada = false
        )
        coEvery { usuarioDao.buscarPorEmail(email) } returns usuarioEntity

        val resultado = authRepository.login(email, senha)

        assertThat(resultado.isSuccess).isTrue()
        assertThat(resultado.getOrNull()?.email).isEqualTo(email)
    }

    @Test
    fun `login deve retornar falha com senha errada contra hash e sem confirmacao do Firebase`() = runTest {
        val email = "teste@teste.com"
        val salt = SenhaHasher.gerarSalt()
        val hash = SenhaHasher.hashSenha("senha_correta", salt)

        val usuarioEntity = UsuarioEntity(
            id = "1", nome = "Teste", email = email,
            senhaHash = hash, senhaSalt = salt, biometriaHabilitada = false
        )
        coEvery { usuarioDao.buscarPorEmail(email) } returns usuarioEntity

        val resultado = authRepository.login(email, "senha_errada")

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoAuth.SENHA_INCORRETA.texto())
    }

    @Test
    fun `login deve aceitar senha nao confere localmente mas confirmada pelo Firebase e ressincronizar hash`() = runTest {
        val email = "recuperado@teste.com"
        val senhaAntiga = "senha_antiga"
        val senhaNova = "senha_definida_via_email"
        val salt = SenhaHasher.gerarSalt()
        val hash = SenhaHasher.hashSenha(senhaAntiga, salt)

        val usuarioEntity = UsuarioEntity(
            id = "1", nome = "Recuperado", email = email,
            senhaHash = hash, senhaSalt = salt, biometriaHabilitada = false
        )
        coEvery { usuarioDao.buscarPorEmail(email) } returns usuarioEntity
        coEvery { firebaseAuthBridge.autenticar(email, senhaNova) } returns Result.success(Unit)

        val entityInserida = slot<UsuarioEntity>()
        coEvery { usuarioDao.inserir(capture(entityInserida)) } returns Unit

        val resultado = authRepository.login(email, senhaNova)

        assertThat(resultado.isSuccess).isTrue()
        assertThat(
            SenhaHasher.verificarSenha(
                senhaNova,
                entityInserida.captured.senhaSalt,
                entityInserida.captured.senhaHash
            )
        ).isTrue()
    }

    // ── Migração automática de usuários legados ───────────────────────────

    @Test
    fun `login deve migrar usuario legado para hash na primeira autenticacao`() = runTest {
        val email = "legado@teste.com"
        val senha = "123456"
        val entityLegada = UsuarioEntity(
            id = "1", nome = "Legado", email = email,
            senhaHash = senha, senhaSalt = "", biometriaHabilitada = false
        )
        coEvery { usuarioDao.buscarPorEmail(email) } returns entityLegada

        val entityInserida = slot<UsuarioEntity>()
        coEvery { usuarioDao.inserir(capture(entityInserida)) } returns Unit

        val resultado = authRepository.login(email, senha)

        assertThat(resultado.isSuccess).isTrue()
        // Verifica que a entidade salva agora tem salt e hash (não texto puro)
        assertThat(entityInserida.captured.senhaSalt).isNotEmpty()
        assertThat(entityInserida.captured.senhaHash).isNotEqualTo(senha)
        // Verifica que o hash salvo bate com a senha original
        assertThat(
            SenhaHasher.verificarSenha(
                senha,
                entityInserida.captured.senhaSalt,
                entityInserida.captured.senhaHash
            )
        ).isTrue()
    }

    // ── Registro de novo usuário ──────────────────────────────────────────

    @Test
    fun `register deve salvar senha como hash com salt`() = runTest {
        val nome = "Novo Usuario"
        val email = "novo@teste.com"
        val senha = "password123"

        coEvery { usuarioDao.buscarPorEmail(email) } returns null

        val entityInserida = slot<UsuarioEntity>()
        coEvery { usuarioDao.inserir(capture(entityInserida)) } returns Unit

        val resultado = authRepository.register(nome, email, senha)

        assertThat(resultado.isSuccess).isTrue()
        assertThat(resultado.getOrNull()?.nome).isEqualTo(nome)
        // Senha nunca deve ser armazenada em texto puro
        assertThat(entityInserida.captured.senhaHash).isNotEqualTo(senha)
        assertThat(entityInserida.captured.senhaSalt).isNotEmpty()
        // O hash deve verificar corretamente
        assertThat(
            SenhaHasher.verificarSenha(
                senha,
                entityInserida.captured.senhaSalt,
                entityInserida.captured.senhaHash
            )
        ).isTrue()
    }

    @Test
    fun `register deve espelhar conta no Firebase para viabilizar recuperacao de senha`() = runTest {
        val email = "novo@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns null

        authRepository.register("Nome", email, "senha123")

        coVerify { firebaseAuthBridge.registrar(email, "senha123") }
    }

    @Test
    fun `register deve retornar falha quando email ja esta em uso`() = runTest {
        val email = "existente@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns UsuarioEntity(
            id = "1", nome = "Existente", email = email,
            senhaHash = "hash", senhaSalt = "salt", biometriaHabilitada = false
        )

        val resultado = authRepository.register("Nome", email, "senha")

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoAuth.EMAIL_JA_CADASTRADO.texto())
    }

    // ── Casos de erro de infraestrutura ──────────────────────────────────

    @Test
    fun `login deve retornar falha quando usuario nao existe`() = runTest {
        val email = "naoexiste@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns null

        val resultado = authRepository.login(email, "123456")

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoAuth.USUARIO_NAO_ENCONTRADO.texto())
    }

    // ── Recuperação de senha ───────────────────────────────────────────────

    @Test
    fun `recuperarSenha deve falhar quando email nao existe localmente`() = runTest {
        val email = "naoexiste@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns null

        val resultado = authRepository.recuperarSenha(email)

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto)
            .isEqualTo(TextoAuth.CONTA_NAO_ENCONTRADA_PARA_EMAIL.texto())
        coVerify(exactly = 0) { firebaseAuthBridge.enviarEmailRecuperacaoSenha(any()) }
    }

    @Test
    fun `recuperarSenha deve garantir usuario no Firebase e enviar e-mail real quando usuario existe`() = runTest {
        val email = "existente@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns UsuarioEntity(
            id = "1", nome = "Existente", email = email,
            senhaHash = "hash", senhaSalt = "salt", biometriaHabilitada = false
        )

        val resultado = authRepository.recuperarSenha(email)

        assertThat(resultado.isSuccess).isTrue()
        coVerify { firebaseAuthBridge.garantirUsuarioExiste(email) }
        coVerify { firebaseAuthBridge.enviarEmailRecuperacaoSenha(email) }
    }

    @Test
    fun `recuperarSenha deve retornar falha quando envio pelo Firebase falha`() = runTest {
        val email = "existente@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns UsuarioEntity(
            id = "1", nome = "Existente", email = email,
            senhaHash = "hash", senhaSalt = "salt", biometriaHabilitada = false
        )
        coEvery { firebaseAuthBridge.enviarEmailRecuperacaoSenha(email) } returns
            Result.failure(Exception("sem rede"))

        val resultado = authRepository.recuperarSenha(email)

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto)
            .isEqualTo(TextoAuth.EMAIL_RECUPERACAO_FALHOU.texto())
    }

    // ── Exclusão de conta ──────────────────────────────────────────────────

    @Test
    fun `excluirConta cancela agendamentos, apaga banco e dados e encerra a sessao`() = runTest {
        val resultado = authRepository.excluirConta()

        assertThat(resultado.isSuccess).isTrue()
        coVerifyOrder {
            limpezaDados.cancelarAgendamentos()
            database.clearAllTables()
            limpezaDados.apagarDados()
            firebaseAuthBridge.excluirUsuarioAtual()
            firebaseAuthBridge.sair()
        }
        assertThat(authRepository.isUsuarioLogado()).isFalse()
    }

    private suspend fun entrar() {
        coEvery { usuarioDao.buscarPorEmail(any()) } returns UsuarioEntity(
            id = "1", nome = "N", email = "a@a.com",
            senhaHash = "h", senhaSalt = "s", biometriaHabilitada = false
        )
        authRepository.loginPorEmail("a@a.com")
    }

    @Test
    fun `falha essencial depois de apagar o banco conclui com limpeza incompleta`() = runTest {
        entrar()
        coEvery { limpezaDados.apagarDados() } returns listOf("pasta:comprovantes")

        val resultado = authRepository.excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta(limpezaIncompleta = true))
        coVerifyOrder {
            firebaseAuthBridge.excluirUsuarioAtual()
            firebaseAuthBridge.sair()
        }
        assertThat(authRepository.isUsuarioLogado()).isFalse()
    }

    @Test
    fun `erro inesperado na etapa remota nao impede sair nem logout`() = runTest {
        entrar()
        coEvery { firebaseAuthBridge.excluirUsuarioAtual() } throws IllegalStateException("x")

        val resultado = authRepository.excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true))
        coVerify { firebaseAuthBridge.sair() }
        assertThat(authRepository.isUsuarioLogado()).isFalse()
    }

    @Test
    fun `cancelamento no meio nao interrompe a exclusao`() = runTest {
        entrar()
        val liberar = CompletableDeferred<Unit>()
        coEvery { limpezaDados.apagarDados() } coAnswers {
            liberar.await()
            emptyList()
        }

        val job = launch(UnconfinedTestDispatcher(testScheduler)) { authRepository.excluirConta() }
        job.cancel()
        liberar.complete(Unit)
        job.join()

        coVerify { firebaseAuthBridge.excluirUsuarioAtual() }
        coVerify { firebaseAuthBridge.sair() }
        coVerify { agendador.agendar(dadosPreservados = false) }
        assertThat(authRepository.isUsuarioLogado()).isFalse()
    }

    @Test
    fun `falha ao cancelar tarefas aborta antes de apagar o banco e reagenda`() = runTest {
        coEvery { limpezaDados.cancelarAgendamentos() } returns listOf("agendamento.tarefas")

        val resultado = authRepository.excluirConta()

        assertThat(resultado.exceptionOrNull()?.message).contains("agendamento.tarefas")
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        coVerify(exactly = 0) { firebaseAuthBridge.excluirUsuarioAtual() }
        coVerify { agendador.agendar(dadosPreservados = true) }
    }

    @Test
    fun `falha ao apagar o banco com os dados intactos reagenda tudo`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("disco")
        coEvery { usuarioDao.buscarPrimeiro() } returns mockk()

        val resultado = authRepository.excluirConta()

        assertThat(resultado.isFailure).isTrue()
        coVerify { limpezaDados.reporGeofence() }
        coVerify { agendador.agendar(dadosPreservados = true) }
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isFalse()
    }

    @Test
    fun `falha depois de o banco ja estar vazio nao reagenda como se houvesse dados`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("vacuum")
        coEvery { usuarioDao.buscarPrimeiro() } returns null

        authRepository.excluirConta()

        coVerify { agendador.agendar(dadosPreservados = false) }
    }

    @Test
    fun `exclusao concluida volta a agendar as tarefas do app`() = runTest {
        authRepository.excluirConta()

        coVerify(exactly = 1) { agendador.agendar(dadosPreservados = false) }
    }

    @Test
    fun `conta online nao excluida conclui a exclusao e sinaliza a pendencia`() = runTest {
        coEvery { firebaseAuthBridge.excluirUsuarioAtual() } returns
            Result.failure(Exception("requer reautenticacao"))

        val resultado = authRepository.excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true))
    }

    @Test
    fun `tempo esgotado no Firebase sinaliza a conta pendente`() = runTest {
        coEvery { firebaseAuthBridge.excluirUsuarioAtual() } coAnswers { awaitCancellation() }
        val repository = comDispatcher(StandardTestDispatcher(testScheduler))

        val resultado = repository.excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true))
        assertThat(testScheduler.currentTime).isEqualTo(15_000L)
        coVerify { firebaseAuthBridge.sair() }
    }

    @Test
    fun `conta pendente e limpeza incompleta sao informadas juntas`() = runTest {
        coEvery { limpezaDados.apagarDados() } returns listOf("cache")
        coEvery { firebaseAuthBridge.excluirUsuarioAtual() } returns Result.failure(Exception("offline"))

        val resultado = authRepository.excluirConta()

        assertThat(resultado.getOrNull())
            .isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true, limpezaIncompleta = true))
    }

    @Test
    fun `falha ao remover o geofence nao aborta e marca limpeza incompleta`() = runTest {
        coEvery { limpezaDados.cancelarAgendamentos() } returns listOf("agendamento.geofence")

        val resultado = authRepository.excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta(limpezaIncompleta = true))
        coVerify { database.clearAllTables() }
    }

    @Test
    fun `erro depois de o banco ja estar vazio conclui com limpeza incompleta`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("vacuum")
        coEvery { usuarioDao.buscarPrimeiro() } returns null

        val resultado = authRepository.excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta(limpezaIncompleta = true))
        coVerify { limpezaDados.apagarDados() }
        coVerify { firebaseAuthBridge.excluirUsuarioAtual() }
        coVerify(exactly = 0) { limpezaDados.reporGeofence() }
    }

    @Test
    fun `erro ao apagar o banco com empregos restantes continua sendo erro`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("disco")
        coEvery { usuarioDao.buscarPrimeiro() } returns null
        coEvery { database.empregoDao().contarTodos() } returns 1

        val resultado = authRepository.excluirConta()

        assertThat(resultado.isFailure).isTrue()
        coVerify(exactly = 0) { limpezaDados.apagarDados() }
    }

    @Test
    fun `sem conseguir conferir o banco nao apaga mais nada nem reagenda o backup`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("disco")
        coEvery { usuarioDao.buscarPrimeiro() } throws IllegalStateException("disco")

        val resultado = authRepository.excluirConta()

        assertThat(resultado.isFailure).isTrue()
        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        coVerify { agendador.agendar(dadosPreservados = false) }
    }

    @Test
    fun `reagendamento que trava tem limite de tempo e nao muda o resultado`() = runTest {
        coEvery { agendador.agendar(any()) } coAnswers { awaitCancellation() }

        val resultado = comDispatcher(StandardTestDispatcher(testScheduler)).excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta())
    }

    @Test
    fun `erro no reagendamento nao mascara o resultado`() = runTest {
        coEvery { agendador.agendar(any()) } throws IllegalStateException("x")

        val resultado = authRepository.excluirConta()

        assertThat(resultado.getOrNull()).isEqualTo(ResultadoExclusaoConta())
    }

    @Test
    fun `navegacao fica segura durante a exclusao e sem avisos vai ao inicio`() = runTest {
        var duranteExclusao = false
        coEvery { limpezaDados.apagarDados() } coAnswers {
            duranteExclusao = authRepository.exclusaoSegurandoNavegacao.value
            emptyList()
        }

        authRepository.excluirConta()

        assertThat(duranteExclusao).isTrue()
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isFalse()
        assertThat(authRepository.avisoExclusao.value).isNull()
        assertThat(authRepository.idaAoInicioPendente.value).isTrue()
        assertThat(marcador.existe()).isFalse()

        authRepository.consumirIdaAoInicio()
        assertThat(authRepository.idaAoInicioPendente.value).isFalse()
    }

    @Test
    fun `com aviso o marcador e a navegacao so sao liberados no Entendi`() = runTest {
        coEvery { limpezaDados.apagarDados() } returns listOf("cache")

        authRepository.excluirConta()

        val esperado = ResultadoExclusaoConta(limpezaIncompleta = true)
        assertThat(authRepository.avisoExclusao.value).isEqualTo(esperado)
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isTrue()
        assertThat(authRepository.idaAoInicioPendente.value).isFalse()
        assertThat(marcador.ler()).isEqualTo(EstadoExclusaoConta(true, esperado))

        authRepository.confirmarAvisoExclusao()

        assertThat(authRepository.avisoExclusao.value).isNull()
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isFalse()
        assertThat(authRepository.idaAoInicioPendente.value).isTrue()
        assertThat(marcador.existe()).isFalse()
    }

    @Test
    fun `marcador ja existe quando o banco e apagado`() = runTest {
        var noApagar: EstadoExclusaoConta? = null
        coEvery { database.clearAllTables() } answers { noApagar = marcador.ler() }

        authRepository.excluirConta()

        assertThat(noApagar).isEqualTo(EstadoExclusaoConta(bancoApagado = false))
    }

    @Test
    fun `sem gravar o marcador nada e apagado`() = runTest {
        val falho = mockk<MarcadorExclusaoConta>(relaxUnitFun = true) {
            every { existe() } returns false
            every { marcarInicio() } throws IOException("x")
        }
        val repository = comDispatcher(Dispatchers.Unconfined, falho)

        assertThat(repository.excluirConta().isFailure).isTrue()
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 0) { limpezaDados.apagarDados() }
    }

    @Test
    fun `falha com os dados preservados remove o marcador`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("disco")
        coEvery { usuarioDao.buscarPrimeiro() } returns mockk()

        authRepository.excluirConta()

        assertThat(marcador.existe()).isFalse()
    }

    @Test
    fun `conferencia que falha uma vez e repetida`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("vacuum")
        coEvery { usuarioDao.buscarPrimeiro() } throws IllegalStateException("x") andThen null

        val resultado = authRepository.excluirConta()

        assertThat(resultado.isSuccess).isTrue()
        coVerify { limpezaDados.apagarDados() }
    }

    @Test
    fun `banco incerto duas vezes repoe o geofence e mantem o marcador`() = runTest {
        coEvery { database.clearAllTables() } throws IllegalStateException("disco")
        coEvery { usuarioDao.buscarPrimeiro() } throws IllegalStateException("disco")

        authRepository.excluirConta()

        coVerify(exactly = 2) { usuarioDao.buscarPrimeiro() }
        coVerify { limpezaDados.reporGeofence() }
        assertThat(marcador.ler()).isEqualTo(EstadoExclusaoConta(bancoApagado = false))
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isFalse()
    }

    // ── Retomada depois da morte do processo ─────────────────────────────

    @Test
    fun `sem marcador a partida nao faz nada`() = runTest {
        authRepository.retomarExclusaoPendente()

        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        coVerify(exactly = 0) { agendador.agendar(any()) }
        assertThat(authRepository.idaAoInicioPendente.value).isFalse()
    }

    @Test
    fun `banco apagado sem resultado repete a limpeza e avisa a conta pendente`() = runTest {
        marcador.registrarBancoApagado()
        bancoVazio()
        val repository = comDispatcher(Dispatchers.Unconfined)
        assertThat(repository.exclusaoSegurandoNavegacao.value).isTrue()

        repository.retomarExclusaoPendente()

        coVerifyOrder {
            limpezaDados.cancelarAgendamentos()
            limpezaDados.apagarDados()
            firebaseAuthBridge.sair()
            agendador.agendar(dadosPreservados = false)
        }
        val esperado = ResultadoExclusaoConta(contaOnlinePendente = true)
        assertThat(repository.avisoExclusao.value).isEqualTo(esperado)
        assertThat(repository.exclusaoSegurandoNavegacao.value).isTrue()
        assertThat(marcador.ler()).isEqualTo(EstadoExclusaoConta(true, esperado))

        repository.confirmarAvisoExclusao()

        assertThat(marcador.existe()).isFalse()
        assertThat(repository.idaAoInicioPendente.value).isTrue()
    }

    @Test
    fun `retomada sem resultado e com nova falha na limpeza informa as duas pendencias`() = runTest {
        marcador.registrarBancoApagado()
        bancoVazio()
        coEvery { limpezaDados.apagarDados() } returns listOf("cache")

        authRepository.retomarExclusaoPendente()

        assertThat(authRepository.avisoExclusao.value)
            .isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true, limpezaIncompleta = true))
    }

    @Test
    fun `retomada com resultado sem pendencias vai ao inicio e remove o marcador`() = runTest {
        marcador.registrarResultado(ResultadoExclusaoConta())
        bancoVazio()

        authRepository.retomarExclusaoPendente()

        coVerify { limpezaDados.apagarDados() }
        assertThat(authRepository.avisoExclusao.value).isNull()
        assertThat(authRepository.idaAoInicioPendente.value).isTrue()
        assertThat(marcador.existe()).isFalse()
    }

    @Test
    fun `aviso nao confirmado volta na proxima partida com a conta ainda pendente`() = runTest {
        marcador.registrarResultado(ResultadoExclusaoConta(contaOnlinePendente = true))
        bancoVazio()

        authRepository.retomarExclusaoPendente()
        authRepository.retomarExclusaoPendente()

        coVerify(exactly = 1) { limpezaDados.apagarDados() }
        assertThat(authRepository.avisoExclusao.value)
            .isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true))
    }

    @Test
    fun `limpeza que da certo na retomada tira o aviso de limpeza incompleta`() = runTest {
        marcador.registrarResultado(ResultadoExclusaoConta(limpezaIncompleta = true))
        bancoVazio()

        authRepository.retomarExclusaoPendente()

        assertThat(authRepository.avisoExclusao.value).isNull()
        assertThat(authRepository.idaAoInicioPendente.value).isTrue()
        assertThat(marcador.existe()).isFalse()
    }

    @Test
    fun `retomada com banco ja apagado apaga as tabelas de novo e so entao limpa o resto`() = runTest {
        marcador.registrarBancoApagado()
        bancoVazio()

        authRepository.retomarExclusaoPendente()

        coVerifyOrder {
            database.clearAllTables()
            limpezaDados.apagarDados()
        }
    }

    @Test
    fun `falha ao apagar o banco na retomada nao o registra como apagado`() = runTest {
        marcador.marcarInicio()
        bancoVazio()
        coEvery { database.clearAllTables() } throws IllegalStateException("disco")
        val estados = mutableListOf<EstadoExclusaoConta?>()
        coEvery { limpezaDados.apagarDados() } answers {
            estados += marcador.ler()
            emptyList()
        }

        authRepository.retomarExclusaoPendente()

        assertThat(estados).containsExactly(EstadoExclusaoConta(bancoApagado = false))
    }

    @Test
    fun `banco apagado com dados novos nao apaga nada e encerra o marcador`() = runTest {
        // Backup restaurado com o marcador ainda presente: os dados são novos.
        marcador.registrarBancoApagado()
        coEvery { usuarioDao.buscarPrimeiro() } returns mockk()

        authRepository.retomarExclusaoPendente()

        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify { agendador.agendar(dadosPreservados = true) }
        assertThat(marcador.existe()).isFalse()
        assertThat(authRepository.avisoExclusao.value).isNull()
        assertThat(authRepository.idaAoInicioPendente.value).isFalse()
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isFalse()
    }

    @Test
    fun `resultado gravado com dados novos nao apaga nada`() = runTest {
        marcador.registrarResultado(ResultadoExclusaoConta(contaOnlinePendente = true))
        coEvery { usuarioDao.buscarPrimeiro() } returns null
        coEvery { database.empregoDao().contarTodos() } returns 2

        authRepository.retomarExclusaoPendente()

        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        assertThat(marcador.existe()).isFalse()
        assertThat(authRepository.avisoExclusao.value).isNull()
        assertThat(authRepository.idaAoInicioPendente.value).isFalse()
    }

    @Test
    fun `banco apagado sem conseguir conferir nao apaga e mantem o marcador`() = runTest {
        marcador.registrarBancoApagado()
        coEvery { usuarioDao.buscarPrimeiro() } throws IllegalStateException("disco")

        authRepository.retomarExclusaoPendente()

        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        assertThat(marcador.existe()).isTrue()
    }

    @Test
    fun `iniciada com o banco cheio nao apaga nada`() = runTest {
        marcador.marcarInicio()
        coEvery { usuarioDao.buscarPrimeiro() } returns mockk()

        authRepository.retomarExclusaoPendente()

        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify { limpezaDados.reporGeofence() }
        coVerify { agendador.agendar(dadosPreservados = true) }
        assertThat(marcador.existe()).isFalse()
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isFalse()
        assertThat(authRepository.idaAoInicioPendente.value).isFalse()
    }

    @Test
    fun `iniciada com o banco vazio conclui a exclusao`() = runTest {
        marcador.marcarInicio()
        coEvery { usuarioDao.buscarPrimeiro() } returns null
        coEvery { database.empregoDao().contarTodos() } returns 0

        authRepository.retomarExclusaoPendente()

        // A conferência só olha usuário e emprego: o resto do banco é apagado aqui.
        coVerifyOrder {
            database.clearAllTables()
            limpezaDados.apagarDados()
        }
        assertThat(authRepository.avisoExclusao.value)
            .isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true))
    }

    @Test
    fun `iniciada com o banco vazio e falha ao apagar o resto avisa limpeza incompleta`() = runTest {
        marcador.marcarInicio()
        bancoVazio()
        coEvery { database.clearAllTables() } throws IllegalStateException("disco")

        authRepository.retomarExclusaoPendente()

        assertThat(authRepository.avisoExclusao.value)
            .isEqualTo(ResultadoExclusaoConta(contaOnlinePendente = true, limpezaIncompleta = true))
    }

    @Test
    fun `iniciada sem conseguir conferir o banco nao apaga e mantem o marcador`() = runTest {
        marcador.marcarInicio()
        coEvery { usuarioDao.buscarPrimeiro() } throws IllegalStateException("disco")

        authRepository.retomarExclusaoPendente()

        coVerify(exactly = 0) { limpezaDados.apagarDados() }
        coVerify { agendador.agendar(dadosPreservados = false) }
        assertThat(marcador.existe()).isTrue()
        assertThat(authRepository.exclusaoSegurandoNavegacao.value).isFalse()
    }

    private fun bancoVazio() {
        coEvery { usuarioDao.buscarPrimeiro() } returns null
        coEvery { database.empregoDao().contarTodos() } returns 0
    }

    private fun comDispatcher(
        dispatcher: CoroutineDispatcher,
        marcadorExclusao: MarcadorExclusaoConta = marcador
    ) = AuthRepositoryImpl(
        usuarioDao, firebaseAuthBridge, database, limpezaDados, agendador, marcadorExclusao, dispatcher
    )
}
