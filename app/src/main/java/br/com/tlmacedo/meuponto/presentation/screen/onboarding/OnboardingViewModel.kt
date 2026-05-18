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

data class OnboardingUiState(
    val currentPage: Int = 0,

    // Perfil do usuário
    val nomeUsuario: String = "",
    val emailUsuario: String = "",
    val apelidoUsuario: String = "",
    val nomeDetectado: String? = null,
    val emailDetectado: String? = null,

    // Emprego
    val nomeEmprego: String = "",
    val apelidoEmprego: String = "",
    val dataAdmissao: LocalDate? = null,

    // Dias de trabalho
    val diasTrabalho: Set<DiaSemana> = setOf(
        DiaSemana.SEGUNDA, DiaSemana.TERCA, DiaSemana.QUARTA, DiaSemana.QUINTA, DiaSemana.SEXTA
    ),

    // Horários ideais (todos os dias úteis compartilham o mesmo horário)
    val entradaIdeal: LocalTime = LocalTime.of(8, 0),
    val saidaIntervaloIdeal: LocalTime = LocalTime.of(12, 0),
    val voltaIntervaloIdeal: LocalTime = LocalTime.of(13, 0),
    val saidaIdeal: LocalTime = LocalTime.of(17, 0),

    // Carga horária
    val cargaHorariaDiaria: Int = 480,
    val acrescimoMinutosDiasPontes: Int = 0,

    // Regras de Jornada
    val jornadaMaximaDiariaMinutos: Int = 600,
    val intervaloMinimoAlmocoMinutos: Int = 60,
    val intervaloMinimoDescansoMinutos: Int = 15,
    val toleranciaRetornoIntervaloMinutos: Int = 5,
    val toleranciaIntervaloMaisMinutos: Int = 0,
    val primeiroDiaSemana: DiaSemana = DiaSemana.SEGUNDA,
    val exigeJustificativaInconsistencia: Boolean = false,

    // Opções de Registro
    val fotoHabilitada: Boolean = true,
    val localizacaoHabilitada: Boolean = true,
    val nsrHabilitado: Boolean = false,

    // Fechamento e Banco de Horas
    val diaFechamentoRH: Int = 1,
    val zerarSaldoPeriodoRH: Boolean = false,
    val ocultarSaldoTotal: Boolean = false,
    val bancoHorasHabilitado: Boolean = false,
    val periodoBancoDias: Int = 0,
    val periodoBancoSemanas: Int = 0,
    val periodoBancoMeses: Int = 0,
    val periodoBancoAnos: Int = 0,
    val dataInicioCicloBancoAtual: LocalDate? = null,
    val habilitarSugestaoAjuste: Boolean = false,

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

    fun onApelidoUsuarioChange(apelido: String) {
        _uiState.update { it.copy(apelidoUsuario = apelido) }
    }

    // -------------------------------------------------------------------------
    // Emprego
    // -------------------------------------------------------------------------

    fun onNomeEmpregoChange(nome: String) {
        _uiState.update { it.copy(nomeEmprego = nome) }
    }

    fun onApelidoEmpregoChange(apelido: String) {
        _uiState.update { it.copy(apelidoEmprego = apelido) }
    }

    fun onDataAdmissaoChange(data: LocalDate?) {
        _uiState.update { it.copy(dataAdmissao = data) }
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

    // -------------------------------------------------------------------------
    // Horários ideais
    // -------------------------------------------------------------------------

    fun onEntradaIdealChange(hora: LocalTime) {
        _uiState.update { it.copy(entradaIdeal = hora) }
    }

    fun onSaidaIntervaloIdealChange(hora: LocalTime) {
        _uiState.update { it.copy(saidaIntervaloIdeal = hora) }
    }

    fun onVoltaIntervaloIdealChange(hora: LocalTime) {
        _uiState.update { it.copy(voltaIntervaloIdeal = hora) }
    }

    fun onSaidaIdealChange(hora: LocalTime) {
        _uiState.update { it.copy(saidaIdeal = hora) }
    }

    // -------------------------------------------------------------------------
    // Carga horária
    // -------------------------------------------------------------------------

    fun onCargaHorariaDiariaChange(carga: Int) {
        _uiState.update { it.copy(cargaHorariaDiaria = carga) }
    }

    fun onAcrescimoDiasPontesChange(minutos: Int) {
        _uiState.update { it.copy(acrescimoMinutosDiasPontes = minutos) }
    }

    // -------------------------------------------------------------------------
    // Regras de Jornada
    // -------------------------------------------------------------------------

    fun onJornadaMaximaDiariaChange(minutos: Int) {
        _uiState.update { it.copy(jornadaMaximaDiariaMinutos = minutos) }
    }

    fun onIntervaloMinimoAlmocoChange(minutos: Int) {
        _uiState.update { it.copy(intervaloMinimoAlmocoMinutos = minutos) }
    }

    fun onIntervaloMinimoDescansoChange(minutos: Int) {
        _uiState.update { it.copy(intervaloMinimoDescansoMinutos = minutos) }
    }

    fun onToleranciaRetornoIntervaloChange(minutos: Int) {
        _uiState.update { it.copy(toleranciaRetornoIntervaloMinutos = minutos) }
    }

    fun onToleranciaIntervaloMaisChange(minutos: Int) {
        _uiState.update { it.copy(toleranciaIntervaloMaisMinutos = minutos) }
    }

    fun onPrimeiroDiaSemanaChange(dia: DiaSemana) {
        _uiState.update { it.copy(primeiroDiaSemana = dia) }
    }

    fun onExigeJustificativaChange(exige: Boolean) {
        _uiState.update { it.copy(exigeJustificativaInconsistencia = exige) }
    }

    // -------------------------------------------------------------------------
    // Opções de registro
    // -------------------------------------------------------------------------

    fun onFotoHabilitadaChange(habilitada: Boolean) {
        _uiState.update { it.copy(fotoHabilitada = habilitada) }
    }

    fun onLocalizacaoHabilitadaChange(habilitada: Boolean) {
        _uiState.update { it.copy(localizacaoHabilitada = habilitada) }
    }

    fun onNsrHabilitadoChange(habilitado: Boolean) {
        _uiState.update { it.copy(nsrHabilitado = habilitado) }
    }

    // -------------------------------------------------------------------------
    // Fechamento e Banco de Horas
    // -------------------------------------------------------------------------

    fun onDiaFechamentoRHChange(dia: Int) {
        _uiState.update { it.copy(diaFechamentoRH = dia) }
    }

    fun onZerarSaldoPeriodoRHChange(zerar: Boolean) {
        _uiState.update { it.copy(zerarSaldoPeriodoRH = zerar) }
    }

    fun onOcultarSaldoTotalChange(ocultar: Boolean) {
        _uiState.update { it.copy(ocultarSaldoTotal = ocultar) }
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

    fun onHabilitarSugestaoAjusteChange(habilitar: Boolean) {
        _uiState.update { it.copy(habilitarSugestaoAjuste = habilitar) }
    }

    // -------------------------------------------------------------------------
    // Sincronização / Cloud
    // -------------------------------------------------------------------------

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

            val emailFinal = when {
                state.emailUsuario.isNotBlank() -> state.emailUsuario
                else -> "${state.nomeUsuario.trim().lowercase().replace(" ", ".")}@meuponto.local"
            }

            // 1. Registrar o usuário localmente (senha aleatória — segurança configurável depois)
            authRepository.register(
                nome = state.nomeUsuario.trim(),
                email = emailFinal,
                senha = UUID.randomUUID().toString()
            )

            // 2. Salvar preferências de acesso e apelido do usuário
            preferenciasRepository.definirUltimoEmailLogado(emailFinal)
            preferenciasRepository.definirLembrarMe(true)
            preferenciasRepository.definirApelidoUsuario(
                state.apelidoUsuario.ifBlank { state.nomeUsuario.trim() }
            )

            // 3. Criar Emprego
            val novoEmprego = EmpregoEntity(
                nome = state.nomeEmprego,
                apelido = state.apelidoEmprego.ifBlank { state.nomeEmprego },
                dataInicioTrabalho = state.dataAdmissao,
                criadoEm = LocalDateTime.now(),
                atualizadoEm = LocalDateTime.now()
            )
            val idInserido = empregoDao.inserir(novoEmprego)

            // 4. Criar ConfiguracaoEmprego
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

            // 5. Criar VersaoJornada com todos os campos preenchidos pelo usuário
            val novaVersao = VersaoJornadaEntity(
                empregoId = idInserido,
                dataInicio = LocalDate.now().withDayOfMonth(1),
                descricao = "Jornada Inicial",
                vigente = true,
                cargaHorariaDiariaMinutos = state.cargaHorariaDiaria,
                cargaHorariaSemanalMinutos = state.cargaHorariaDiaria * state.diasTrabalho.size,
                acrescimoMinutosDiasPontes = state.acrescimoMinutosDiasPontes,
                jornadaMaximaDiariaMinutos = state.jornadaMaximaDiariaMinutos,
                intervaloMinimoAlmocoMinutos = state.intervaloMinimoAlmocoMinutos,
                intervaloMinimoDescansoMinutos = state.intervaloMinimoDescansoMinutos,
                toleranciaRetornoIntervaloMinutos = state.toleranciaRetornoIntervaloMinutos,
                toleranciaIntervaloMaisMinutos = state.toleranciaIntervaloMaisMinutos,
                primeiroDiaSemana = state.primeiroDiaSemana,
                diaInicioFechamentoRH = state.diaFechamentoRH,
                zerarSaldoPeriodoRH = state.zerarSaldoPeriodoRH,
                ocultarSaldoTotal = state.ocultarSaldoTotal,
                bancoHorasHabilitado = state.bancoHorasHabilitado,
                periodoBancoDias = state.periodoBancoDias,
                periodoBancoSemanas = state.periodoBancoSemanas,
                periodoBancoMeses = state.periodoBancoMeses,
                periodoBancoAnos = state.periodoBancoAnos,
                dataInicioCicloBancoAtual = state.dataInicioCicloBancoAtual,
                habilitarSugestaoAjuste = state.habilitarSugestaoAjuste,
                exigeJustificativaInconsistencia = state.exigeJustificativaInconsistencia,
                criadoEm = LocalDateTime.now(),
                atualizadoEm = LocalDateTime.now()
            )
            val versaoId = versaoJornadaDao.inserir(novaVersao)

            // 6. Criar HorarioDiaSemana com os horários informados pelo usuário
            DiaSemana.entries.forEach { dia ->
                val isDiaTrabalho = state.diasTrabalho.contains(dia)
                horarioDiaSemanaDao.inserir(
                    HorarioDiaSemanaEntity(
                        empregoId = idInserido,
                        versaoJornadaId = versaoId,
                        diaSemana = dia,
                        ativo = isDiaTrabalho,
                        cargaHorariaMinutos = if (isDiaTrabalho) state.cargaHorariaDiaria else 0,
                        entradaIdeal = if (isDiaTrabalho) state.entradaIdeal else null,
                        saidaIntervaloIdeal = if (isDiaTrabalho) state.saidaIntervaloIdeal else null,
                        voltaIntervaloIdeal = if (isDiaTrabalho) state.voltaIntervaloIdeal else null,
                        saidaIdeal = if (isDiaTrabalho) state.saidaIdeal else null,
                        criadoEm = LocalDateTime.now(),
                        atualizadoEm = LocalDateTime.now()
                    )
                )
            }

            // 7. Definir emprego ativo e marcar onboarding concluído
            preferenciasRepository.definirEmpregoAtivoId(idInserido)
            preferenciasRepository.marcarOnboardingConcluido()

            _uiState.update { it.copy(isConcluido = true) }
        }
    }

    fun onOnboardingConcluido() {
        _uiState.update { it.copy(isConcluido = false) }
    }
}
