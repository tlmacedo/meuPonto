// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/onboarding/OnboardingViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import android.accounts.AccountManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoEmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.EmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.HorarioDiaSemanaDao
import br.com.tlmacedo.meuponto.data.local.database.dao.VersaoJornadaDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoEmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HorarioDiaSemanaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.VersaoJornadaEntity
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

enum class MetodoAcesso { NENHUM, BIOMETRIA, SENHA }

data class OnboardingUiState(
    val currentPage: Int = 0,

    // Perfil do usuário
    val nomeUsuario: String = "",
    val emailUsuario: String = "",
    val nomeDetectado: String? = null,
    val emailDetectado: String? = null,

    // Acesso seguro
    val metodoAcesso: MetodoAcesso = MetodoAcesso.NENHUM,
    val senha: String = "",
    val confirmarSenha: String = "",
    val biometriaDisponivel: Boolean = false,
    val senhaErro: String? = null,

    // Emprego
    val nomeEmprego: String = "",
    val diasTrabalho: Set<DiaSemana> = setOf(
        DiaSemana.SEGUNDA, DiaSemana.TERCA, DiaSemana.QUARTA, DiaSemana.QUINTA, DiaSemana.SEXTA
    ),
    val cargaHorariaDiaria: Int = 480,

    // Opções de Registro
    val fotoHabilitada: Boolean = true,
    val localizacaoHabilitada: Boolean = true,
    val nsrHabilitado: Boolean = false,

    // Info RH e Banco de Horas
    val diaFechamentoRH: Int = 1,
    val bancoHorasHabilitado: Boolean = false,
    val periodoBancoDias: Int = 0,
    val periodoBancoSemanas: Int = 0,
    val periodoBancoMeses: Int = 0,
    val periodoBancoAnos: Int = 0,
    val dataInicioCicloBancoAtual: LocalDate? = null,

    // Jornada
    val acrescimoMinutosDiasPontes: Int = 0,

    // Sincronização
    val backupNuvemHabilitado: Boolean = true,

    val consentimentoLgpdAceito: Boolean = false,
    val isConcluido: Boolean = false
) {
    val progressoCicloBanco: Float
        get() = when {
            periodoBancoAnos > 0 -> 20f
            periodoBancoMeses > 0 -> 8f + periodoBancoMeses
            periodoBancoSemanas > 0 -> 5f + periodoBancoSemanas
            periodoBancoDias > 0 -> (periodoBancoDias - 1).toFloat()
            else -> 0f
        }

    val labelCicloBanco: String
        get() = when {
            periodoBancoAnos > 0 -> if (periodoBancoAnos == 1) "1 Ano" else "$periodoBancoAnos Anos"
            periodoBancoMeses > 0 -> if (periodoBancoMeses == 1) "1 Mês" else "$periodoBancoMeses Meses"
            periodoBancoSemanas > 0 -> if (periodoBancoSemanas == 1) "1 Semana" else "$periodoBancoSemanas Semanas"
            periodoBancoDias > 0 -> if (periodoBancoDias == 1) "1 Dia" else "$periodoBancoDias Dias"
            else -> "Não definido"
        }

    val acrescimoMinutosDiasPontesFormatado: String
        get() {
            if (acrescimoMinutosDiasPontes == 0) return "Nenhum"
            val h = acrescimoMinutosDiasPontes / 60
            val m = acrescimoMinutosDiasPontes % 60
            return if (h > 0) "${h}h ${m}min" else "${m}min"
        }
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val authRepository: AuthRepository,
    private val empregoDao: EmpregoDao,
    private val configuracaoEmpregoDao: ConfiguracaoEmpregoDao,
    private val versaoJornadaDao: VersaoJornadaDao,
    private val horarioDiaSemanaDao: HorarioDiaSemanaDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    // -------------------------------------------------------------------------
    // Perfil do usuário
    // -------------------------------------------------------------------------

    fun detectarUsuarioDispositivo(context: Context) {
        try {
            val accounts = AccountManager.get(context).getAccountsByType("com.google")
            val email = accounts.firstOrNull()?.name ?: return
            val nome = email.substringBefore("@")
                .split(".", "-", "_")
                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercaseChar() } }
            _uiState.update {
                it.copy(
                    nomeDetectado = nome,
                    emailDetectado = email,
                    nomeUsuario = if (it.nomeUsuario.isBlank()) nome else it.nomeUsuario,
                    emailUsuario = if (it.emailUsuario.isBlank()) email else it.emailUsuario
                )
            }
        } catch (_: Exception) {
            // Sem permissão ou sem conta — o usuário preenche manualmente
        }
    }

    fun usarNomeDetectado() {
        _uiState.update {
            it.copy(
                nomeUsuario = it.nomeDetectado ?: it.nomeUsuario,
                emailUsuario = it.emailDetectado ?: it.emailUsuario
            )
        }
    }

    fun onNomeUsuarioChange(nome: String) {
        _uiState.update { it.copy(nomeUsuario = nome) }
    }

    fun onEmailUsuarioChange(email: String) {
        _uiState.update { it.copy(emailUsuario = email) }
    }

    // -------------------------------------------------------------------------
    // Acesso seguro
    // -------------------------------------------------------------------------

    fun onBiometriaDisponivel(disponivel: Boolean) {
        _uiState.update { it.copy(biometriaDisponivel = disponivel) }
    }

    fun onMetodoAcessoChange(metodo: MetodoAcesso) {
        _uiState.update { it.copy(metodoAcesso = metodo, senhaErro = null) }
    }

    fun onSenhaChange(nova: String) {
        _uiState.update {
            val erro = when {
                nova.isNotEmpty() && nova.length < 6 -> "A senha deve ter pelo menos 6 caracteres"
                it.confirmarSenha.isNotEmpty() && nova != it.confirmarSenha -> "As senhas não coincidem"
                else -> null
            }
            it.copy(senha = nova, senhaErro = erro)
        }
    }

    fun onConfirmarSenhaChange(nova: String) {
        _uiState.update {
            val erro = if (nova.isNotEmpty() && nova != it.senha) "As senhas não coincidem" else null
            it.copy(confirmarSenha = nova, senhaErro = erro)
        }
    }

    // -------------------------------------------------------------------------
    // Emprego
    // -------------------------------------------------------------------------

    fun onNomeEmpregoChange(nome: String) {
        _uiState.update { it.copy(nomeEmprego = nome) }
    }

    fun onDiaTrabalhoToggle(dia: DiaSemana) {
        _uiState.update {
            val novosDias = if (it.diasTrabalho.contains(dia)) {
                it.diasTrabalho - dia
            } else {
                it.diasTrabalho + dia
            }
            it.copy(diasTrabalho = novosDias)
        }
    }

    fun onCargaHorariaDiariaChange(carga: Int) {
        _uiState.update { it.copy(cargaHorariaDiaria = carga) }
    }

    fun onFotoHabilitadaChange(habilitada: Boolean) {
        _uiState.update { it.copy(fotoHabilitada = habilitada) }
    }

    fun onLocalizacaoHabilitadaChange(habilitada: Boolean) {
        _uiState.update { it.copy(localizacaoHabilitada = habilitada) }
    }

    fun onNsrHabilitadoChange(habilitado: Boolean) {
        _uiState.update { it.copy(nsrHabilitado = habilitado) }
    }

    fun onDiaFechamentoRHChange(dia: Int) {
        _uiState.update { it.copy(diaFechamentoRH = dia) }
    }

    fun onBancoHorasHabilitadoChange(habilitado: Boolean) {
        _uiState.update { it.copy(bancoHorasHabilitado = habilitado) }
    }

    fun onProgressoCicloBancoChange(progresso: Float) {
        val p = progresso.toInt()
        _uiState.update { state ->
            when {
                p <= 5 -> state.copy(
                    periodoBancoDias = p + 1,
                    periodoBancoSemanas = 0,
                    periodoBancoMeses = 0,
                    periodoBancoAnos = 0
                )

                p <= 8 -> state.copy(
                    periodoBancoDias = 0,
                    periodoBancoSemanas = p - 5,
                    periodoBancoMeses = 0,
                    periodoBancoAnos = 0
                )

                p <= 19 -> state.copy(
                    periodoBancoDias = 0,
                    periodoBancoSemanas = 0,
                    periodoBancoMeses = p - 8,
                    periodoBancoAnos = 0
                )

                else -> state.copy(
                    periodoBancoDias = 0,
                    periodoBancoSemanas = 0,
                    periodoBancoMeses = 0,
                    periodoBancoAnos = 1
                )
            }
        }
    }

    fun onDataInicioCicloBancoChange(data: LocalDate?) {
        _uiState.update { it.copy(dataInicioCicloBancoAtual = data) }
    }

    fun onAcrescimoDiasPontesChange(minutos: Int) {
        _uiState.update { it.copy(acrescimoMinutosDiasPontes = minutos) }
    }

    fun onBackupNuvemHabilitadoChange(habilitado: Boolean) {
        _uiState.update { it.copy(backupNuvemHabilitado = habilitado) }
    }

    fun onConsentimentoLgpdAceito(aceito: Boolean) {
        _uiState.update { it.copy(consentimentoLgpdAceito = aceito) }
    }

    fun onNextPage() {
        _uiState.update { it.copy(currentPage = it.currentPage + 1) }
    }

    fun onPreviousPage() {
        _uiState.update { it.copy(currentPage = it.currentPage - 1) }
    }

    // -------------------------------------------------------------------------
    // Conclusão
    // -------------------------------------------------------------------------

    fun concluirOnboarding() {
        viewModelScope.launch {
            val state = _uiState.value

            // Determinar email final (detectado, informado ou gerado localmente)
            val emailFinal = when {
                state.emailUsuario.isNotBlank() -> state.emailUsuario
                else -> "${state.nomeUsuario.trim().lowercase().replace(" ", ".")}@meuponto.local"
            }

            // Determinar senha final (biometria gera internamente; senha usa a fornecida)
            val senhaFinal = if (state.metodoAcesso == MetodoAcesso.BIOMETRIA) {
                UUID.randomUUID().toString()
            } else {
                state.senha
            }

            // 1. Registrar o usuário localmente
            authRepository.register(
                nome = state.nomeUsuario.trim(),
                email = emailFinal,
                senha = senhaFinal
            )

            // 2. Salvar email para login biométrico subsequente
            preferenciasRepository.definirUltimoEmailLogado(emailFinal)
            preferenciasRepository.definirLembrarMe(true)

            // 3. Ativar biometria nas preferências se o usuário escolheu esse método
            if (state.metodoAcesso == MetodoAcesso.BIOMETRIA) {
                preferenciasRepository.definirBiometriaHabilitada(true)
            }

            // 4. Criar Emprego, Configuração, Versão de Jornada e Horários
            val novoEmprego = EmpregoEntity(
                nome = state.nomeEmprego,
                apelido = state.nomeEmprego,
                criadoEm = LocalDateTime.now(),
                atualizadoEm = LocalDateTime.now()
            )
            val idInserido = empregoDao.inserir(novoEmprego)

            val novaConfiguracao = ConfiguracaoEmpregoEntity(
                empregoId = idInserido,
                fotoHabilitada = state.fotoHabilitada,
                habilitarLocalizacao = state.localizacaoHabilitada,
                habilitarNsr = state.nsrHabilitado,
                fotoBackupNuvemHabilitado = state.backupNuvemHabilitado,
                criadoEm = LocalDateTime.now(),
                atualizadoEm = LocalDateTime.now()
            )
            configuracaoEmpregoDao.inserir(novaConfiguracao)

            val novaVersao = VersaoJornadaEntity(
                empregoId = idInserido,
                dataInicio = LocalDate.now().withDayOfMonth(1),
                descricao = "Jornada Inicial",
                vigente = true,
                cargaHorariaDiariaMinutos = state.cargaHorariaDiaria,
                cargaHorariaSemanalMinutos = state.cargaHorariaDiaria * state.diasTrabalho.size,
                acrescimoMinutosDiasPontes = state.acrescimoMinutosDiasPontes,
                diaInicioFechamentoRH = state.diaFechamentoRH,
                bancoHorasHabilitado = state.bancoHorasHabilitado,
                periodoBancoDias = state.periodoBancoDias,
                periodoBancoSemanas = state.periodoBancoSemanas,
                periodoBancoMeses = state.periodoBancoMeses,
                periodoBancoAnos = state.periodoBancoAnos,
                dataInicioCicloBancoAtual = state.dataInicioCicloBancoAtual,
                criadoEm = LocalDateTime.now(),
                atualizadoEm = LocalDateTime.now()
            )
            val versaoId = versaoJornadaDao.inserir(novaVersao)

            val cargaMinutos = state.cargaHorariaDiaria
            val entrada = LocalTime.of(8, 0)
            val saidaIntervalo = entrada.plusHours(4)
            val voltaIntervalo = saidaIntervalo.plusHours(1)
            val saida = voltaIntervalo.plusMinutes(cargaMinutos.toLong() - 300)

            DiaSemana.entries.forEach { dia ->
                val isDiaTrabalho = state.diasTrabalho.contains(dia)
                horarioDiaSemanaDao.inserir(
                    HorarioDiaSemanaEntity(
                        empregoId = idInserido,
                        versaoJornadaId = versaoId,
                        diaSemana = dia,
                        ativo = isDiaTrabalho,
                        cargaHorariaMinutos = if (isDiaTrabalho) cargaMinutos else 0,
                        entradaIdeal = if (isDiaTrabalho) entrada else null,
                        saidaIntervaloIdeal = if (isDiaTrabalho) saidaIntervalo else null,
                        voltaIntervaloIdeal = if (isDiaTrabalho) voltaIntervalo else null,
                        saidaIdeal = if (isDiaTrabalho) saida else null,
                        criadoEm = LocalDateTime.now(),
                        atualizadoEm = LocalDateTime.now()
                    )
                )
            }

            // 5. Definir emprego ativo e marcar onboarding concluído
            preferenciasRepository.definirEmpregoAtivoId(idInserido)
            preferenciasRepository.marcarOnboardingConcluido()

            _uiState.update { it.copy(isConcluido = true) }
        }
    }

    fun onOnboardingConcluido() {
        _uiState.update { it.copy(isConcluido = false) }
    }
}
