package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import android.accounts.AccountManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoEmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.EmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.HorarioDiaSemanaDao
import br.com.tlmacedo.meuponto.data.local.database.dao.VersaoJornadaDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoEmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HorarioDiaSemanaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.VersaoJornadaEntity
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.DefinirSaldoInicialUseCase
import br.com.tlmacedo.meuponto.domain.util.serializePontosHorarios
import br.com.tlmacedo.meuponto.util.oauth.DropboxOAuthHelper
import br.com.tlmacedo.meuponto.util.oauth.GoogleDriveOAuthHelper
import br.com.tlmacedo.meuponto.util.oauth.OneDriveOAuthHelper
import br.com.tlmacedo.meuponto.util.oauth.PkceHelper
import br.com.tlmacedo.meuponto.worker.DropboxBackupWorker
import br.com.tlmacedo.meuponto.worker.GoogleDriveBackupWorker
import br.com.tlmacedo.meuponto.worker.LocalBackupWorker
import br.com.tlmacedo.meuponto.worker.OneDriveBackupWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject

enum class ProvedorNuvem(val titulo: String) {
    GOOGLE_DRIVE("Google Drive"),
    DROPBOX("Dropbox"),
    ONEDRIVE("OneDrive")
}

data class OnboardingHorarioDia(
    val diaSemana: DiaSemana,
    val ativo: Boolean = diaSemana in DiaSemana.DIAS_UTEIS,
    val cargaHorariaMinutos: Int = 480,
    val pontosHorarios: List<LocalTime?> = listOf(
        LocalTime.of(8, 0), LocalTime.of(12, 0),
        LocalTime.of(13, 0), LocalTime.of(17, 0)
    )
) {
    val resumo: String
        get() = if (!ativo) "Folga"
                else pontosHorarios.filterNotNull()
                    .joinToString(" - ") { "%02d:%02d".format(it.hour, it.minute) }
                    .ifBlank { "Sem horários definidos" }

    val entradaIdeal get() = pontosHorarios.getOrNull(0)
    val saidaIntervaloIdeal get() = pontosHorarios.getOrNull(1)
    val voltaIntervaloIdeal get() = pontosHorarios.getOrNull(2)
    val saidaIdeal get() = pontosHorarios.getOrNull(3)
}

private fun horariosPadrao(): List<OnboardingHorarioDia> =
    DiaSemana.TODOS_ORDENADOS.map { OnboardingHorarioDia(diaSemana = it) }

data class OnboardingUiState(
    val nomeUsuario: String = "",
    val emailUsuario: String = "",
    val apelidoUsuario: String = "",
    val nomeDetectado: String? = null,
    val emailDetectado: String? = null,

    val nomeEmprego: String = "",
    val apelidoEmprego: String = "",
    val enderecoEmprego: String = "",
    val logoEmprego: String? = null,
    val dataAdmissao: LocalDate? = null,
    val dataTerminoTrabalho: LocalDate? = null,

    val versaoDescricao: String = "Jornada Inicial",
    val dataInicioVersao: LocalDate = LocalDate.now().withDayOfMonth(1),
    val dataFimVersao: LocalDate? = null,
    val horarios: List<OnboardingHorarioDia> = horariosPadrao(),

    val cargaHorariaDiaria: Int = 480,
    val acrescimoMinutosDiasPontes: Int = 0,
    val jornadaMaximaDiariaMinutos: Int = 600,
    val intervaloMinimoAlmocoMinutos: Int = 60,
    val intervaloMinimoDescansoMinutos: Int = 15,
    val toleranciaRetornoIntervaloMinutos: Int = 20,
    val intervaloMinimoInterjornadaMinutos: Int = 660,
    val turnoMaximoMinutos: Int = 360,
    val primeiroDiaSemana: DiaSemana = DiaSemana.SEGUNDA,
    val exigeJustificativaInconsistencia: Boolean = false,

    val fotoHabilitada: Boolean = true,
    val fotoObrigatoria: Boolean = false,
    val localizacaoHabilitada: Boolean = true,
    val localizacaoAutomatica: Boolean = false,
    val raioGeofencing: Int = 200,
    val nsrHabilitado: Boolean = false,
    val tipoNsr: TipoNsr = TipoNsr.NUMERICO,
    val comentarioHabilitado: Boolean = true,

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
    val saldoInicialHoras: Int = 0,
    val saldoInicialMinutos: Int = 0,
    val saldoInicialIsCredito: Boolean = true,

    val backupNuvemHabilitado: Boolean = true,
    val provedorSelecionado: ProvedorNuvem = ProvedorNuvem.GOOGLE_DRIVE,
    val contaGoogle: String? = null,
    val contaDropbox: String? = null,
    val contaOneDrive: String? = null,
    val isGoogleAutenticado: Boolean = false,
    val isDropboxAutenticado: Boolean = false,
    val isOneDriveAutenticado: Boolean = false,
    val autenticandoProvedor: ProvedorNuvem? = null,
    val erroNuvem: String? = null,

    val consentimentoLgpdAceito: Boolean = false,
    val isImportandoBackup: Boolean = false,
    val isConcluido: Boolean = false
) {
    val diasTrabalho: Set<DiaSemana>
        get() = horarios.filter { it.ativo }.map { it.diaSemana }.toSet()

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
        get() = formatarMinutosState(acrescimoMinutosDiasPontes, zero = "Nenhum")

    /** Total de minutos do saldo inicial (positivo = crédito, negativo = débito). */
    val saldoInicialMinutosTotal: Int
        get() = (saldoInicialHoras * 60 + saldoInicialMinutos)
            .let { if (saldoInicialIsCredito) it else -it }

    /** Verdadeiro se um saldo inicial foi informado (diferente de zero). */
    val temSaldoInicial: Boolean
        get() = saldoInicialHoras > 0 || saldoInicialMinutos > 0
}

sealed interface OnboardingEvent {

    data object ReiniciarAppAposImportacaoBackup : OnboardingEvent
    data class MostrarMensagem(val mensagem: String) : OnboardingEvent
    data class SolicitarAutenticacaoGoogleDrive(val authUrl: String, val codeVerifier: String) :
        OnboardingEvent
    data class SolicitarAutenticacaoDropbox(val authUrl: String, val codeVerifier: String) :
        OnboardingEvent

    data class SolicitarAutenticacaoOneDrive(val authUrl: String, val codeVerifier: String) :
        OnboardingEvent
}

private fun formatarMinutosState(minutos: Int, zero: String = "0 min"): String {
    if (minutos == 0) return zero
    val h = minutos / 60
    val m = minutos % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}min"
        h > 0 -> "${h}h"
        else -> "${m}min"
    }
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val backupRepository: BackupRepository,
    private val preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore,
    private val authRepository: AuthRepository,
    private val empregoDao: EmpregoDao,
    private val configuracaoEmpregoDao: ConfiguracaoEmpregoDao,
    private val versaoJornadaDao: VersaoJornadaDao,
    private val horarioDiaSemanaDao: HorarioDiaSemanaDao,
    private val googleDriveBackupRepository: GoogleDriveBackupRepository,
    private val dropboxBackupRepository: DropboxBackupRepository,
    private val oneDriveBackupRepository: OneDriveBackupRepository,
    private val definirSaldoInicialUseCase: DefinirSaldoInicialUseCase,
    private val dropboxOAuthHelper: DropboxOAuthHelper,
    private val oneDriveOAuthHelper: OneDriveOAuthHelper,
    private val googleDriveOAuthHelper: GoogleDriveOAuthHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<OnboardingEvent>()
    val eventos: SharedFlow<OnboardingEvent> = _eventos.asSharedFlow()

    init {
        carregarContasNuvem()
    }

    private fun carregarContasNuvem() {
        viewModelScope.launch {
            val prefs = preferenciasGlobaisDataStore.preferenciasGlobais.first()
            val contaGoogle =
                googleDriveBackupRepository.getContaConectada() ?: prefs.contaGoogleConectada
            _uiState.update {
                it.copy(
                    contaGoogle = contaGoogle,
                    isGoogleAutenticado = !contaGoogle.isNullOrBlank() || !prefs.googleDriveAccessToken.isNullOrBlank() || !prefs.googleDriveRefreshToken.isNullOrBlank(),
                    contaDropbox = prefs.contaDropboxConectada,
                    isDropboxAutenticado = !prefs.dropboxAccessToken.isNullOrBlank() || !prefs.dropboxRefreshToken.isNullOrBlank(),
                    contaOneDrive = prefs.contaOneDriveConectada,
                    isOneDriveAutenticado = !prefs.oneDriveAccessToken.isNullOrBlank() || !prefs.oneDriveRefreshToken.isNullOrBlank()
                )
            }
        }
    }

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

    fun onNomeUsuarioChange(nome: String) = _uiState.update { it.copy(nomeUsuario = nome) }
    fun onEmailUsuarioChange(email: String) = _uiState.update { it.copy(emailUsuario = email) }
    fun onApelidoUsuarioChange(apelido: String) =
        _uiState.update { it.copy(apelidoUsuario = apelido) }

    fun onNomeEmpregoChange(nome: String) = _uiState.update { it.copy(nomeEmprego = nome) }
    fun onApelidoEmpregoChange(apelido: String) =
        _uiState.update { it.copy(apelidoEmprego = apelido) }

    fun onEnderecoEmpregoChange(endereco: String) =
        _uiState.update { it.copy(enderecoEmprego = endereco) }

    fun onLogoEmpregoChange(logo: String?) = _uiState.update { it.copy(logoEmprego = logo) }
    fun onDataAdmissaoChange(data: LocalDate?) = _uiState.update { it.copy(dataAdmissao = data) }
    fun onDataTerminoTrabalhoChange(data: LocalDate?) =
        _uiState.update { it.copy(dataTerminoTrabalho = data) }

    fun onVersaoDescricaoChange(descricao: String) =
        _uiState.update { it.copy(versaoDescricao = descricao) }

    fun onDataInicioVersaoChange(data: LocalDate?) =
        _uiState.update { it.copy(dataInicioVersao = data ?: it.dataInicioVersao) }

    fun onDataFimVersaoChange(data: LocalDate?) = _uiState.update { it.copy(dataFimVersao = data) }

    fun onHorarioDiaChange(horario: OnboardingHorarioDia) {
        _uiState.update { state ->
            state.copy(horarios = state.horarios.map { if (it.diaSemana == horario.diaSemana) horario else it })
        }
    }

    fun onHorarioDiaToggle(dia: DiaSemana, ativo: Boolean) {
        _uiState.update { state ->
            state.copy(horarios = state.horarios.map { if (it.diaSemana == dia) it.copy(ativo = ativo) else it })
        }
    }

    fun onCargaHorariaDiariaChange(carga: Int) {
        _uiState.update { state ->
            state.copy(
                cargaHorariaDiaria = carga,
                horarios = state.horarios.map {
                    if (it.ativo) it.copy(cargaHorariaMinutos = carga) else it
                }
            )
        }
    }

    fun onAcrescimoDiasPontesChange(minutos: Int) =
        _uiState.update { it.copy(acrescimoMinutosDiasPontes = minutos) }

    fun onJornadaMaximaDiariaChange(minutos: Int) =
        _uiState.update { it.copy(jornadaMaximaDiariaMinutos = minutos) }

    fun onIntervaloMinimoAlmocoChange(minutos: Int) =
        _uiState.update { it.copy(intervaloMinimoAlmocoMinutos = minutos) }

    fun onIntervaloMinimoDescansoChange(minutos: Int) =
        _uiState.update { it.copy(intervaloMinimoDescansoMinutos = minutos) }

    fun onToleranciaRetornoIntervaloChange(minutos: Int) =
        _uiState.update { it.copy(toleranciaRetornoIntervaloMinutos = minutos) }

    fun onIntervaloMinimoInterjornadaChange(minutos: Int) =
        _uiState.update { it.copy(intervaloMinimoInterjornadaMinutos = minutos) }

    fun onTurnoMaximoChange(minutos: Int) =
        _uiState.update { it.copy(turnoMaximoMinutos = minutos) }

    fun onPrimeiroDiaSemanaChange(dia: DiaSemana) =
        _uiState.update { it.copy(primeiroDiaSemana = dia) }

    fun onExigeJustificativaChange(exige: Boolean) =
        _uiState.update { it.copy(exigeJustificativaInconsistencia = exige) }

    fun onFotoHabilitadaChange(habilitada: Boolean) =
        _uiState.update { it.copy(fotoHabilitada = habilitada) }

    fun onFotoObrigatoriaChange(obrigatoria: Boolean) =
        _uiState.update { it.copy(fotoObrigatoria = obrigatoria) }

    fun onLocalizacaoHabilitadaChange(habilitada: Boolean) =
        _uiState.update { it.copy(localizacaoHabilitada = habilitada) }

    fun onLocalizacaoAutomaticaChange(automatica: Boolean) =
        _uiState.update { it.copy(localizacaoAutomatica = automatica) }

    fun onRaioGeofencingChange(raio: Int) = _uiState.update { it.copy(raioGeofencing = raio) }
    fun onNsrHabilitadoChange(habilitado: Boolean) =
        _uiState.update { it.copy(nsrHabilitado = habilitado) }

    fun onTipoNsrChange(tipo: TipoNsr) = _uiState.update { it.copy(tipoNsr = tipo) }
    fun onComentarioHabilitadoChange(habilitado: Boolean) =
        _uiState.update { it.copy(comentarioHabilitado = habilitado) }

    fun onDiaFechamentoRHChange(dia: Int) =
        _uiState.update { it.copy(diaFechamentoRH = dia.coerceIn(1, 28)) }

    fun onZerarSaldoPeriodoRHChange(zerar: Boolean) =
        _uiState.update { it.copy(zerarSaldoPeriodoRH = zerar) }

    fun onOcultarSaldoTotalChange(ocultar: Boolean) =
        _uiState.update { it.copy(ocultarSaldoTotal = ocultar) }

    fun onBancoHorasHabilitadoChange(habilitado: Boolean) =
        _uiState.update { it.copy(bancoHorasHabilitado = habilitado) }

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

    fun onDataInicioCicloBancoChange(data: LocalDate?) =
        _uiState.update { it.copy(dataInicioCicloBancoAtual = data) }

    fun onHabilitarSugestaoAjusteChange(habilitar: Boolean) =
        _uiState.update { it.copy(habilitarSugestaoAjuste = habilitar) }

    fun onSaldoInicialHorasChange(horas: Int) =
        _uiState.update { it.copy(saldoInicialHoras = horas) }

    fun onSaldoInicialMinutosChange(minutos: Int) =
        _uiState.update { it.copy(saldoInicialMinutos = minutos) }

    fun onSaldoInicialIsCreditoChange(credito: Boolean) =
        _uiState.update { it.copy(saldoInicialIsCredito = credito) }

    fun onBackupNuvemHabilitadoChange(habilitado: Boolean) =
        _uiState.update { it.copy(backupNuvemHabilitado = habilitado) }

    fun onProvedorSelecionadoChange(provedor: ProvedorNuvem) =
        _uiState.update { it.copy(provedorSelecionado = provedor, erroNuvem = null) }

    fun onConsentimentoLgpdAceito(aceito: Boolean) =
        _uiState.update { it.copy(consentimentoLgpdAceito = aceito) }

    fun autenticarProvedor(provedor: ProvedorNuvem) {
        _uiState.update {
            it.copy(
                provedorSelecionado = provedor,
                autenticandoProvedor = provedor,
                erroNuvem = null
            )
        }
        when (provedor) {
            ProvedorNuvem.GOOGLE_DRIVE -> iniciarAutenticacaoGoogleDrive()
            ProvedorNuvem.DROPBOX -> iniciarAutenticacaoDropbox()
            ProvedorNuvem.ONEDRIVE -> iniciarAutenticacaoOneDrive()
        }
    }

    private fun iniciarAutenticacaoGoogleDrive() {
        viewModelScope.launch {
            try {
                val verifier = PkceHelper.generateCodeVerifier()
                val challenge = PkceHelper.generateCodeChallenge(verifier)
                val state = PkceHelper.generateState()
                _eventos.emit(
                    OnboardingEvent.SolicitarAutenticacaoGoogleDrive(
                        googleDriveOAuthHelper.buildAuthUrl(challenge, state),
                        verifier
                    )
                )
            } catch (e: Exception) {
                finalizarAutenticacaoComErro(
                    ProvedorNuvem.GOOGLE_DRIVE,
                    "Erro ao iniciar Google Drive: ${e.message}"
                )
            }
        }
    }

    private fun iniciarAutenticacaoDropbox() {
        viewModelScope.launch {
            try {
                val verifier = PkceHelper.generateCodeVerifier()
                val challenge = PkceHelper.generateCodeChallenge(verifier)
                val state = PkceHelper.generateState()
                _eventos.emit(
                    OnboardingEvent.SolicitarAutenticacaoDropbox(
                        dropboxOAuthHelper.buildAuthUrl(
                            challenge,
                            state
                        ), verifier
                    )
                )
            } catch (e: Exception) {
                finalizarAutenticacaoComErro(
                    ProvedorNuvem.DROPBOX,
                    "Erro ao iniciar Dropbox: ${e.message}"
                )
            }
        }
    }

    private fun iniciarAutenticacaoOneDrive() {
        viewModelScope.launch {
            try {
                val verifier = PkceHelper.generateCodeVerifier()
                val challenge = PkceHelper.generateCodeChallenge(verifier)
                val state = PkceHelper.generateState()
                _eventos.emit(
                    OnboardingEvent.SolicitarAutenticacaoOneDrive(
                        oneDriveOAuthHelper.buildAuthUrl(
                            challenge,
                            state
                        ), verifier
                    )
                )
            } catch (e: Exception) {
                finalizarAutenticacaoComErro(
                    ProvedorNuvem.ONEDRIVE,
                    "Erro ao iniciar OneDrive: ${e.message}"
                )
            }
        }
    }

    fun onGoogleDriveAuthResult(code: String?, codeVerifier: String) {
        viewModelScope.launch {
            if (code.isNullOrBlank()) {
                finalizarAutenticacaoComErro(
                    ProvedorNuvem.GOOGLE_DRIVE,
                    "Autenticação Google Drive cancelada"
                )
                return@launch
            }
            googleDriveBackupRepository.trocarCodigoPorToken(code, codeVerifier)
                .onSuccess {
                    val conta = googleDriveBackupRepository.getContaConectada()
                    _uiState.update {
                        it.copy(
                            contaGoogle = conta,
                            isGoogleAutenticado = true,
                            provedorSelecionado = ProvedorNuvem.GOOGLE_DRIVE,
                            autenticandoProvedor = null,
                            erroNuvem = null
                        )
                    }
                    _eventos.emit(OnboardingEvent.MostrarMensagem("Google Drive conectado com sucesso"))
                }
                .onFailure { e ->
                    Timber.e(
                        e,
                        "Não foi possível confirmar conexão com Google Drive no onboarding"
                    )
                    finalizarAutenticacaoComErro(
                        ProvedorNuvem.GOOGLE_DRIVE,
                        "Erro ao conectar Google Drive: ${e.message}"
                    )
                }
        }
    }

    fun onDropboxAuthResult(code: String?, codeVerifier: String) {
        viewModelScope.launch {
            if (code.isNullOrBlank()) {
                finalizarAutenticacaoComErro(
                    ProvedorNuvem.DROPBOX,
                    "Autenticação Dropbox cancelada"
                )
                return@launch
            }
            dropboxBackupRepository.trocarCodigoPorToken(code, codeVerifier)
                .onSuccess {
                    val conta = dropboxBackupRepository.getContaConectada()
                    _uiState.update {
                        it.copy(
                            contaDropbox = conta,
                            isDropboxAutenticado = true,
                            provedorSelecionado = ProvedorNuvem.DROPBOX,
                            autenticandoProvedor = null,
                            erroNuvem = null
                        )
                    }
                    _eventos.emit(OnboardingEvent.MostrarMensagem("Dropbox conectado com sucesso"))
                }
                .onFailure {
                    finalizarAutenticacaoComErro(
                        ProvedorNuvem.DROPBOX,
                        "Erro ao conectar Dropbox: ${it.message}"
                    )
                }
        }
    }

    fun onOneDriveAuthResult(code: String?, codeVerifier: String) {
        viewModelScope.launch {
            if (code.isNullOrBlank()) {
                finalizarAutenticacaoComErro(
                    ProvedorNuvem.ONEDRIVE,
                    "Autenticação OneDrive cancelada"
                )
                return@launch
            }
            oneDriveBackupRepository.trocarCodigoPorToken(code, codeVerifier)
                .onSuccess {
                    val conta = oneDriveBackupRepository.getContaConectada()
                    _uiState.update {
                        it.copy(
                            contaOneDrive = conta,
                            isOneDriveAutenticado = true,
                            provedorSelecionado = ProvedorNuvem.ONEDRIVE,
                            autenticandoProvedor = null,
                            erroNuvem = null
                        )
                    }
                    _eventos.emit(OnboardingEvent.MostrarMensagem("OneDrive conectado com sucesso"))
                }
                .onFailure {
                    finalizarAutenticacaoComErro(
                        ProvedorNuvem.ONEDRIVE,
                        "Erro ao conectar OneDrive: ${it.message}"
                    )
                }
        }
    }

    private suspend fun finalizarAutenticacaoComErro(provedor: ProvedorNuvem, mensagem: String) {
        _uiState.update {
            it.copy(
                autenticandoProvedor = if (it.autenticandoProvedor == provedor) null else it.autenticandoProvedor,
                erroNuvem = mensagem
            )
        }
        _eventos.emit(OnboardingEvent.MostrarMensagem(mensagem))
    }


    fun importarBackupLocal(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportandoBackup = true) }

            val resultado = runCatching {
                withContext(Dispatchers.IO) {
                    val inputStream = context.contentResolver.openInputStream(uri)
                        ?: error("Não foi possível abrir o arquivo selecionado.")

                    inputStream.use { stream ->
                        backupRepository.importarBanco(stream).getOrThrow()
                    }

                    // Garante que, ao reabrir, o app vá direto para Home.
                    preferenciasRepository.marcarOnboardingConcluido()
                }
            }

            resultado
                .onSuccess {
                    _eventos.emit(
                        OnboardingEvent.MostrarMensagem(
                            "Backup restaurado com sucesso. Reabrindo o app..."
                        )
                    )

                    _uiState.update {
                        it.copy(
                            isImportandoBackup = false,
                            isConcluido = false
                        )
                    }

                    // Dá tempo para a mensagem aparecer antes do restart controlado.
                    delay(700)

                    _eventos.emit(OnboardingEvent.ReiniciarAppAposImportacaoBackup)
                }
                .onFailure { erro ->
                    Timber.e(erro, "Falha ao importar backup pelo onboarding")
                    _eventos.emit(
                        OnboardingEvent.MostrarMensagem(
                            erro.message ?: "Não foi possível importar o backup selecionado."
                        )
                    )
                    _uiState.update { it.copy(isImportandoBackup = false) }
                }
        }
    }

    fun concluirOnboarding() {
        viewModelScope.launch {
            val state = _uiState.value
            val emailFinal = state.emailUsuario.ifBlank {
                "${state.nomeUsuario.trim().lowercase().replace(" ", ".")}@meuponto.local"
            }
            val agora = LocalDateTime.now()
            val apelido = state.apelidoUsuario.ifBlank { state.nomeUsuario.trim() }

            authRepository.register(
                nome = state.nomeUsuario.trim(),
                email = emailFinal,
                senha = UUID.randomUUID().toString(),
                apelido = apelido
            )

            preferenciasRepository.definirUltimoEmailLogado(emailFinal)
            preferenciasRepository.definirLembrarMe(true)
            preferenciasRepository.definirApelidoUsuario(apelido)

            val novoEmprego = EmpregoEntity(
                nome = state.nomeEmprego.trim(),
                apelido = state.apelidoEmprego.ifBlank { state.nomeEmprego }.trim(),
                endereco = state.enderecoEmprego.ifBlank { null },
                dataInicioTrabalho = state.dataAdmissao,
                dataTerminoTrabalho = state.dataTerminoTrabalho,
                logo = state.logoEmprego,
                criadoEm = agora,
                atualizadoEm = agora
            )
            val empregoId = empregoDao.inserir(novoEmprego)

            // Saldo inicial de banco de horas:
            // cria um evento SALDO_INICIAL no primeiro dia da vigência da versão.
            if (state.bancoHorasHabilitado && state.temSaldoInicial) {
                definirSaldoInicialUseCase(
                    empregoId = empregoId,
                    minutos = state.saldoInicialMinutosTotal,
                    dataInicioCiclo = state.dataInicioVersao
                )
            }

            configuracaoEmpregoDao.inserir(
                ConfiguracaoEmpregoEntity(
                    empregoId = empregoId,
                    habilitarNsr = state.nsrHabilitado,
                    tipoNsr = state.tipoNsr,
                    habilitarLocalizacao = state.localizacaoHabilitada,
                    localizacaoAutomatica = state.localizacaoAutomatica,
                    raioGeofencing = state.raioGeofencing,
                    fotoHabilitada = state.fotoHabilitada,
                    fotoObrigatoria = state.fotoObrigatoria,
                    fotoBackupNuvemHabilitado = state.backupNuvemHabilitado,
                    comentarioHabilitado = state.comentarioHabilitado,
                    criadoEm = agora,
                    atualizadoEm = agora
                )
            )

            val diasAtivos = state.horarios.filter { it.ativo }
            val cargaSemanal = diasAtivos.sumOf { it.cargaHorariaMinutos }
            val versaoId = versaoJornadaDao.inserir(
                VersaoJornadaEntity(
                    empregoId = empregoId,
                    dataInicio = state.dataInicioVersao,
                    dataFim = state.dataFimVersao,
                    descricao = state.versaoDescricao.ifBlank { "Jornada Inicial" },
                    vigente = true,
                    cargaHorariaDiariaMinutos = state.cargaHorariaDiaria,
                    cargaHorariaSemanalMinutos = cargaSemanal,
                    acrescimoMinutosDiasPontes = state.acrescimoMinutosDiasPontes,
                    jornadaMaximaDiariaMinutos = state.jornadaMaximaDiariaMinutos,
                    intervaloMinimoInterjornadaMinutos = state.intervaloMinimoInterjornadaMinutos,
                    turnoMaximoMinutos = state.turnoMaximoMinutos,
                    intervaloMinimoAlmocoMinutos = state.intervaloMinimoAlmocoMinutos,
                    intervaloMinimoDescansoMinutos = state.intervaloMinimoDescansoMinutos,
                    toleranciaRetornoIntervaloMinutos = state.toleranciaRetornoIntervaloMinutos,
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
                    criadoEm = agora,
                    atualizadoEm = agora
                )
            )

            state.horarios.forEach { horario ->
                horarioDiaSemanaDao.inserir(
                    HorarioDiaSemanaEntity(
                        empregoId = empregoId,
                        versaoJornadaId = versaoId,
                        diaSemana = horario.diaSemana,
                        ativo = horario.ativo,
                        cargaHorariaMinutos = if (horario.ativo) horario.cargaHorariaMinutos else 0,
                        entradaIdeal = if (horario.ativo) horario.pontosHorarios.getOrNull(0) else null,
                        saidaIntervaloIdeal = if (horario.ativo) horario.pontosHorarios.getOrNull(1) else null,
                        voltaIntervaloIdeal = if (horario.ativo) horario.pontosHorarios.getOrNull(2) else null,
                        saidaIdeal = if (horario.ativo) horario.pontosHorarios.getOrNull(3) else null,
                        pontosHorariosJson = if (horario.ativo) serializePontosHorarios(horario.pontosHorarios) else null,
                        criadoEm = agora,
                        atualizadoEm = agora
                    )
                )
            }

            preferenciasRepository.definirEmpregoAtivoId(empregoId)
            persistirPreferenciasGlobaisDoOnboarding(state)
            configurarBackupInicial(state)
            preferenciasRepository.marcarOnboardingConcluido()
            _uiState.update { it.copy(isConcluido = true) }
        }
    }


    /**
     * Persiste preferências globais escolhidas durante o onboarding.
     *
     * Importante:
     * - não grava valores fixos quando o onboarding não expõe o campo;
     * - preserva o valor atual do DataStore nesses casos;
     * - evita sobrescrever escolha real do usuário com defaults invisíveis.
     */
    private suspend fun persistirPreferenciasGlobaisDoOnboarding(state: OnboardingUiState) {
        val prefsAtuais = preferenciasGlobaisDataStore.preferenciasGlobais.first()

        preferenciasGlobaisDataStore.salvarNotificacoes(
            lembretePontoAtivo = prefsAtuais.lembretePontoAtivo,
            alertaFeriadoAtivo = prefsAtuais.alertaFeriadoAtivo,
            alertaBancoHorasAtivo = prefsAtuais.alertaBancoHorasAtivo,
            antecedenciaAlertaFeriadoDias = prefsAtuais.antecedenciaAlertaFeriadoDias
        )

        preferenciasGlobaisDataStore.salvarLocalizacao(
            nome = state.enderecoEmprego.takeIf { state.localizacaoHabilitada }
                ?: prefsAtuais.localizacaoPadraoNome,
            latitude = null.takeIf { state.localizacaoHabilitada }
                ?: prefsAtuais.localizacaoPadraoLatitude,
            longitude = null.takeIf { state.localizacaoHabilitada }
                ?: prefsAtuais.localizacaoPadraoLongitude,
            raioGeofencing = state.raioGeofencing,
            registroAutomatico = state.localizacaoAutomatica
        )

        preferenciasGlobaisDataStore.salvarBackup(
            backupAutomaticoAtivo = prefsAtuais.backupAutomaticoAtivo,
            backupNuvemAtivo = state.backupNuvemHabilitado
        )
    }

    private suspend fun configurarBackupInicial(state: OnboardingUiState) {
        val prefs = preferenciasGlobaisDataStore.preferenciasGlobais.first()
        preferenciasGlobaisDataStore.salvarBackup(
            backupAutomaticoAtivo = state.backupNuvemHabilitado,
            backupNuvemAtivo = state.backupNuvemHabilitado && state.provedorSelecionado == ProvedorNuvem.GOOGLE_DRIVE && state.isGoogleAutenticado,
            contaGoogle = state.contaGoogle
        )
        preferenciasGlobaisDataStore.salvarDropbox(
            backupAtivo = state.backupNuvemHabilitado && state.provedorSelecionado == ProvedorNuvem.DROPBOX && state.isDropboxAutenticado
        )
        preferenciasGlobaisDataStore.salvarOneDrive(
            backupAtivo = state.backupNuvemHabilitado && state.provedorSelecionado == ProvedorNuvem.ONEDRIVE && state.isOneDriveAutenticado
        )

        if (!state.backupNuvemHabilitado) return

        val conectado = when (state.provedorSelecionado) {
            ProvedorNuvem.GOOGLE_DRIVE -> state.isGoogleAutenticado
            ProvedorNuvem.DROPBOX -> state.isDropboxAutenticado
            ProvedorNuvem.ONEDRIVE -> state.isOneDriveAutenticado
        }
        if (!conectado) return

        agendarBackupLocal()
        when (state.provedorSelecionado) {
            ProvedorNuvem.GOOGLE_DRIVE -> {
                preferenciasGlobaisDataStore.salvarBackup(
                    backupAutomaticoAtivo = true,
                    backupNuvemAtivo = true,
                    contaGoogle = state.contaGoogle ?: prefs.contaGoogleConectada
                )
                agendarBackupNuvem()
            }

            ProvedorNuvem.DROPBOX -> agendarBackupDropbox()
            ProvedorNuvem.ONEDRIVE -> agendarBackupOneDrive()
        }
    }

    private fun agendarBackupLocal() {
        val request = PeriodicWorkRequestBuilder<LocalBackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            LocalBackupWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun agendarBackupNuvem() =
        agendarBackupCloud(GoogleDriveBackupWorker.WORK_NAME, GoogleDriveBackupWorker::class.java)

    private fun agendarBackupDropbox() =
        agendarBackupCloud(DropboxBackupWorker.WORK_NAME, DropboxBackupWorker::class.java)

    private fun agendarBackupOneDrive() =
        agendarBackupCloud(OneDriveBackupWorker.WORK_NAME, OneDriveBackupWorker::class.java)

    private fun agendarBackupCloud(
        workName: String,
        workerClass: Class<out androidx.work.ListenableWorker>
    ) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = androidx.work.PeriodicWorkRequest.Builder(workerClass, 24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun onOnboardingConcluido() {
        _uiState.update { it.copy(isConcluido = false) }
    }
}
