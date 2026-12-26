// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/datastore/PreferenciasGlobaisDataStore.kt
package br.com.tlmacedo.meuponto.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoJornada
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.FormatoData
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.FormatoHora
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.TemaEscuro
import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

private val Context.prefsGlobaisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "meuponto_preferencias_globais"
)

/**
 * Gerenciador de preferências globais do aplicativo.
 *
 * @author Thiago
 * @since 8.1.0
 */
@Singleton
class PreferenciasGlobaisDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val secureTokenStorage: SecureTokenStorage
) {
    private object Keys {
        val TEMA_ESCURO = intPreferencesKey("tema_escuro")
        val USAR_CORES_SISTEMA = booleanPreferencesKey("usar_cores_sistema")
        val COR_DESTAQUE = longPreferencesKey("cor_destaque")
        val EXIBIR_TELA_SPLASH = booleanPreferencesKey("exibir_tela_splash")
        val TELA_SPLASH_PERGUNTA_RESPONDIDA =
            booleanPreferencesKey("tela_splash_pergunta_respondida")
        val LEMBRETE_PONTO_ATIVO = booleanPreferencesKey("lembrete_ponto_ativo")
        val ALERTA_FERIADO_ATIVO = booleanPreferencesKey("alerta_feriado_ativo")
        val ALERTA_BANCO_HORAS_ATIVO = booleanPreferencesKey("alerta_banco_horas_ativo")
        val ANTECEDENCIA_ALERTA_FERIADO = intPreferencesKey("antecedencia_alerta_feriado")
        val LOCALIZACAO_PADRAO_NOME = stringPreferencesKey("localizacao_padrao_nome")
        val LOCALIZACAO_PADRAO_LAT = doublePreferencesKey("localizacao_padrao_lat")
        val LOCALIZACAO_PADRAO_LONG = doublePreferencesKey("localizacao_padrao_long")
        val RAIO_GEOFENCING = intPreferencesKey("raio_geofencing")
        val REGISTRO_AUTOMATICO_GEOFENCING = booleanPreferencesKey("registro_automatico_geofencing")
        val BACKUP_AUTOMATICO = booleanPreferencesKey("backup_automatico")
        val BACKUP_APENAS_WIFI = booleanPreferencesKey("backup_apenas_wifi")
        val BACKUP_NUVEM_ATIVO = booleanPreferencesKey("backup_nuvem_ativo")
        val ULTIMO_BACKUP_LOCAL = longPreferencesKey("ultimo_backup_local")
        val ULTIMO_BACKUP_NUVEM = longPreferencesKey("ultimo_backup_nuvem")
        // Backup só com alteração: último instante em que local/nuvem foram confirmados "em dia"
        // (checagem sem alteração) — evita alerta falso de backup desatualizado.
        val BACKUP_LOCAL_EM_DIA_EM = longPreferencesKey("backup_local_em_dia_em")
        val BACKUP_NUVEM_EM_DIA_EM = longPreferencesKey("backup_nuvem_em_dia_em")

        // Impressão digital do conteúdo no último backup bem-sucedido, por destino
        fun impressaoDigitalBackup(destino: TipoBackupDestino) =
            stringPreferencesKey("backup_impressao_digital_${destino.name.lowercase()}")

        // Agendamento do backup automático (global: vale para local e nuvem)
        val BACKUP_PERIODO = intPreferencesKey("backup_periodo")
        val BACKUP_HORA = intPreferencesKey("backup_hora")
        val BACKUP_MINUTO = intPreferencesKey("backup_minuto")

        // Tree URI (SAF) da pasta pública escolhida pelo usuário para os backups
        // internos (ex.: Download/MeuPonto) — sobrevive a reinstalações do app.
        val BACKUP_PASTA_PUBLICA_URI = stringPreferencesKey("backup_pasta_publica_uri")
        val CONTA_GOOGLE_CONECTADA = stringPreferencesKey("conta_google_conectada")

        // Id da pasta "{hash}" do emprego ativo no Google Drive — usado para detectar
        // quando o usuário apaga/recria a pasta do app na nuvem (o id muda) e assim
        // saber quando invalidar os marcadores locais de sincronização das fotos.
        val GOOGLE_DRIVE_HASH_FOLDER_ID = stringPreferencesKey("google_drive_hash_folder_id")
        // Dropbox (tokens migrados para SecureTokenStorage — apenas metadados aqui)
        val DROPBOX_CONTA = stringPreferencesKey("dropbox_conta")
        val ULTIMO_BACKUP_DROPBOX = longPreferencesKey("ultimo_backup_dropbox")
        val BACKUP_DROPBOX_ATIVO = booleanPreferencesKey("backup_dropbox_ativo")
        // OneDrive (tokens migrados para SecureTokenStorage — apenas metadados aqui)
        val ONEDRIVE_CONTA = stringPreferencesKey("onedrive_conta")
        val ULTIMO_BACKUP_ONEDRIVE = longPreferencesKey("ultimo_backup_onedrive")
        val BACKUP_ONEDRIVE_ATIVO = booleanPreferencesKey("backup_onedrive_ativo")
        val FORMATO_DATA = intPreferencesKey("formato_data")
        val FORMATO_HORA = intPreferencesKey("formato_hora")
        val PRIMEIRO_DIA_SEMANA = intPreferencesKey("primeiro_dia_semana")

        // ConfiguracaoJornada (migrado de PreferencesDataStore)
        val CARGA_HORARIA_DIARIA = intPreferencesKey("jornada_carga_horaria_diaria")
        val CARGA_HORARIA_SEMANAL = intPreferencesKey("jornada_carga_horaria_semanal")
        val INTERVALO_MINIMO = intPreferencesKey("jornada_intervalo_minimo")
        val TOLERANCIA = intPreferencesKey("jornada_tolerancia")
        val JORNADA_MAXIMA = intPreferencesKey("jornada_maxima_diaria")
        val HORA_ENTRADA_PADRAO = intPreferencesKey("jornada_hora_entrada")
        val MINUTO_ENTRADA_PADRAO = intPreferencesKey("jornada_minuto_entrada")
        val HORA_SAIDA_PADRAO = intPreferencesKey("jornada_hora_saida")
        val MINUTO_SAIDA_PADRAO = intPreferencesKey("jornada_minuto_saida")
        val PRIMEIRO_ACESSO = booleanPreferencesKey("primeiro_acesso")
    }

    // O combine garante que o Flow reemita quando tokens criptografados mudam,
    // sem expô-los via DataStore não-criptografado.
    val preferenciasGlobais: Flow<PreferenciasGlobais> = combine(
        context.prefsGlobaisDataStore.data,
        secureTokenStorage.updates
    ) { prefs, _ ->
        PreferenciasGlobais(
            temaEscuro = TemaEscuro.fromOrdinal(
                prefs[Keys.TEMA_ESCURO] ?: TemaEscuro.SISTEMA.ordinal
            ),
            usarCoresDoSistema = prefs[Keys.USAR_CORES_SISTEMA] ?: true,
            corDestaque = prefs[Keys.COR_DESTAQUE] ?: 0xFF6200EE,
            exibirTelaSplash = prefs[Keys.EXIBIR_TELA_SPLASH] ?: true,
            telaSplashPerguntaRespondida = prefs[Keys.TELA_SPLASH_PERGUNTA_RESPONDIDA] ?: false,
            lembretePontoAtivo = prefs[Keys.LEMBRETE_PONTO_ATIVO] ?: true,
            alertaFeriadoAtivo = prefs[Keys.ALERTA_FERIADO_ATIVO] ?: true,
            alertaBancoHorasAtivo = prefs[Keys.ALERTA_BANCO_HORAS_ATIVO] ?: true,
            antecedenciaAlertaFeriadoDias = prefs[Keys.ANTECEDENCIA_ALERTA_FERIADO] ?: 7,
            localizacaoPadraoNome = prefs[Keys.LOCALIZACAO_PADRAO_NOME] ?: "",
            localizacaoPadraoLatitude = prefs[Keys.LOCALIZACAO_PADRAO_LAT],
            localizacaoPadraoLongitude = prefs[Keys.LOCALIZACAO_PADRAO_LONG],
            raioGeofencingMetros = prefs[Keys.RAIO_GEOFENCING] ?: 100,
            registroAutomaticoGeofencing = prefs[Keys.REGISTRO_AUTOMATICO_GEOFENCING] ?: false,
            backupAutomaticoAtivo = prefs[Keys.BACKUP_AUTOMATICO] ?: false,
            backupApenasWifi = prefs[Keys.BACKUP_APENAS_WIFI] ?: true,
            backupNuvemAtivo = prefs[Keys.BACKUP_NUVEM_ATIVO] ?: false,
            ultimoBackupLocal = prefs[Keys.ULTIMO_BACKUP_LOCAL] ?: 0L,
            ultimoBackupNuvem = prefs[Keys.ULTIMO_BACKUP_NUVEM] ?: 0L,
            backupLocalEmDiaEm = prefs[Keys.BACKUP_LOCAL_EM_DIA_EM] ?: 0L,
            backupNuvemEmDiaEm = prefs[Keys.BACKUP_NUVEM_EM_DIA_EM] ?: 0L,
            backupPeriodo = BackupPeriodo.fromOrdinal(
                prefs[Keys.BACKUP_PERIODO] ?: BackupPeriodo.DIARIO.ordinal
            ),
            backupHora = prefs[Keys.BACKUP_HORA] ?: 23,
            backupMinuto = prefs[Keys.BACKUP_MINUTO] ?: 0,
            backupPastaPublicaUri = prefs[Keys.BACKUP_PASTA_PUBLICA_URI],
            contaGoogleConectada = prefs[Keys.CONTA_GOOGLE_CONECTADA],
            googleDriveHashFolderId = prefs[Keys.GOOGLE_DRIVE_HASH_FOLDER_ID],
            googleDriveAccessToken = secureTokenStorage.getToken(SecureTokenStorage.KEY_GOOGLE_DRIVE_ACCESS),
            googleDriveRefreshToken = secureTokenStorage.getToken(SecureTokenStorage.KEY_GOOGLE_DRIVE_REFRESH),
            dropboxAccessToken = secureTokenStorage.getToken(SecureTokenStorage.KEY_DROPBOX_ACCESS),
            dropboxRefreshToken = secureTokenStorage.getToken(SecureTokenStorage.KEY_DROPBOX_REFRESH),
            contaDropboxConectada = prefs[Keys.DROPBOX_CONTA],
            ultimoBackupDropbox = prefs[Keys.ULTIMO_BACKUP_DROPBOX] ?: 0L,
            backupDropboxAtivo = prefs[Keys.BACKUP_DROPBOX_ATIVO] ?: false,
            oneDriveAccessToken = secureTokenStorage.getToken(SecureTokenStorage.KEY_ONEDRIVE_ACCESS),
            oneDriveRefreshToken = secureTokenStorage.getToken(SecureTokenStorage.KEY_ONEDRIVE_REFRESH),
            contaOneDriveConectada = prefs[Keys.ONEDRIVE_CONTA],
            ultimoBackupOneDrive = prefs[Keys.ULTIMO_BACKUP_ONEDRIVE] ?: 0L,
            backupOneDriveAtivo = prefs[Keys.BACKUP_ONEDRIVE_ATIVO] ?: false,
            formatoData = FormatoData.fromOrdinal(
                prefs[Keys.FORMATO_DATA] ?: FormatoData.DD_MM_YYYY.ordinal
            ),
            formatoHora = FormatoHora.fromOrdinal(
                prefs[Keys.FORMATO_HORA] ?: FormatoHora.H24.ordinal
            ),
            primeiroDiaSemana = DayOfWeek.of(
                prefs[Keys.PRIMEIRO_DIA_SEMANA] ?: DayOfWeek.SUNDAY.value
            )
        )
    }

    suspend fun salvarAparencia(
        temaEscuro: TemaEscuro,
        usarCoresDoSistema: Boolean,
        corDestaque: Long
    ) {
        Timber.d("Salvando aparência: tema=$temaEscuro")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.TEMA_ESCURO] = temaEscuro.ordinal
            prefs[Keys.USAR_CORES_SISTEMA] = usarCoresDoSistema
            prefs[Keys.COR_DESTAQUE] = corDestaque
        }
    }

    suspend fun salvarTelaSplash(exibir: Boolean) {
        /*
         * Preferência global, vale para todos os empregos e usuários locais.
         * O padrão permanece ativado para cumprir o chamado, mas o usuário pode
         * desativar quando não quiser ver a tela splash na abertura.
         */
        Timber.d("Salvando tela splash: exibir=$exibir")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.EXIBIR_TELA_SPLASH] = exibir
        }
    }

    suspend fun salvarRespostaPerguntaTelaSplash(exibir: Boolean) {
        /*
         * Após a primeira splash, o usuário escolhe se quer continuar vendo a
         * animação em toda abertura. A pergunta não deve aparecer novamente
         * depois de respondida, mas a escolha pode ser alterada em Aparência.
         */
        Timber.d("Salvando resposta da pergunta de tela splash: exibir=$exibir")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.EXIBIR_TELA_SPLASH] = exibir
            prefs[Keys.TELA_SPLASH_PERGUNTA_RESPONDIDA] = true
        }
    }

    suspend fun salvarNotificacoes(
        lembretePontoAtivo: Boolean,
        alertaFeriadoAtivo: Boolean,
        alertaBancoHorasAtivo: Boolean,
        antecedenciaAlertaFeriadoDias: Int
    ) {
        val antecedenciaValidada = antecedenciaAlertaFeriadoDias.coerceIn(
            PreferenciasGlobais.ANTECEDENCIA_FERIADO_MIN,
            PreferenciasGlobais.ANTECEDENCIA_FERIADO_MAX
        )
        Timber.d("Salvando notificações: lembrete=$lembretePontoAtivo")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.LEMBRETE_PONTO_ATIVO] = lembretePontoAtivo
            prefs[Keys.ALERTA_FERIADO_ATIVO] = alertaFeriadoAtivo
            prefs[Keys.ALERTA_BANCO_HORAS_ATIVO] = alertaBancoHorasAtivo
            prefs[Keys.ANTECEDENCIA_ALERTA_FERIADO] = antecedenciaValidada
        }
    }

    suspend fun salvarLocalizacao(
        nome: String,
        latitude: Double?,
        longitude: Double?,
        raioGeofencing: Int,
        registroAutomatico: Boolean
    ) {
        val raioValidado = raioGeofencing.coerceIn(
            PreferenciasGlobais.RAIO_GEOFENCING_MIN,
            PreferenciasGlobais.RAIO_GEOFENCING_MAX
        )
        Timber.d("Salvando configuração de localização")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.LOCALIZACAO_PADRAO_NOME] = nome
            if (latitude != null) prefs[Keys.LOCALIZACAO_PADRAO_LAT] = latitude
            else prefs.remove(Keys.LOCALIZACAO_PADRAO_LAT)
            if (longitude != null) prefs[Keys.LOCALIZACAO_PADRAO_LONG] = longitude
            else prefs.remove(Keys.LOCALIZACAO_PADRAO_LONG)
            prefs[Keys.RAIO_GEOFENCING] = raioValidado
            prefs[Keys.REGISTRO_AUTOMATICO_GEOFENCING] = registroAutomatico
        }
    }

    suspend fun salvarFormatos(
        formatoData: FormatoData,
        formatoHora: FormatoHora,
        primeiroDiaSemana: DayOfWeek
    ) {
        Timber.d("Salvando formatos: data=$formatoData, hora=$formatoHora")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.FORMATO_DATA] = formatoData.ordinal
            prefs[Keys.FORMATO_HORA] = formatoHora.ordinal
            prefs[Keys.PRIMEIRO_DIA_SEMANA] = primeiroDiaSemana.value
        }
    }

    suspend fun salvarBackup(
        backupAutomaticoAtivo: Boolean,
        backupApenasWifi: Boolean? = null,
        backupNuvemAtivo: Boolean? = null,
        ultimoBackup: Long? = null,
        ultimoBackupNuvem: Long? = null,
        contaGoogle: String? = null
    ) {
        Timber.d("Salvando backup: automatico=$backupAutomaticoAtivo")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.BACKUP_AUTOMATICO] = backupAutomaticoAtivo
            backupApenasWifi?.let { prefs[Keys.BACKUP_APENAS_WIFI] = it }
            backupNuvemAtivo?.let { prefs[Keys.BACKUP_NUVEM_ATIVO] = it }
            ultimoBackup?.let { prefs[Keys.ULTIMO_BACKUP_LOCAL] = it }
            ultimoBackupNuvem?.let { prefs[Keys.ULTIMO_BACKUP_NUVEM] = it }
            // Zerar o último backup invalida a impressão digital: o próximo backup deve rodar.
            if (ultimoBackup == 0L) limparReferenciaBackup(prefs, TipoBackupDestino.LOCAL)
            if (ultimoBackupNuvem == 0L) limparReferenciaBackup(prefs, TipoBackupDestino.GOOGLE_DRIVE)
            contaGoogle?.let {
                if (it.isEmpty()) prefs.remove(Keys.CONTA_GOOGLE_CONECTADA)
                else prefs[Keys.CONTA_GOOGLE_CONECTADA] = it
            }
        }
    }

    /** Salva o agendamento global (período + horário) do backup automático. */
    suspend fun salvarAgendamentoBackup(periodo: BackupPeriodo, hora: Int, minuto: Int) {
        val horaValidada = hora.coerceIn(0, 23)
        val minutoValidado = minuto.coerceIn(0, 59)
        Timber.d("Salvando agendamento de backup: periodo=$periodo hora=$horaValidada:$minutoValidado")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.BACKUP_PERIODO] = periodo.ordinal
            prefs[Keys.BACKUP_HORA] = horaValidada
            prefs[Keys.BACKUP_MINUTO] = minutoValidado
        }
    }

    /** Guarda (ou limpa, com null) o tree URI da pasta pública de backups internos. */
    suspend fun salvarBackupPastaPublicaUri(uri: String?) {
        context.prefsGlobaisDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.BACKUP_PASTA_PUBLICA_URI)
            else prefs[Keys.BACKUP_PASTA_PUBLICA_URI] = uri
            // A pasta nova não tem o backup anterior: o próximo local deve rodar.
            limparReferenciaBackup(prefs, TipoBackupDestino.LOCAL)
        }
    }

    suspend fun registrarBackupRealizado(
        isNuvem: Boolean = false,
        isDropbox: Boolean = false,
        isOneDrive: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        Timber.d("Registrando backup realizado: nuvem=$isNuvem, dropbox=$isDropbox, onedrive=$isOneDrive")
        context.prefsGlobaisDataStore.edit { prefs ->
            when {
                isDropbox -> prefs[Keys.ULTIMO_BACKUP_DROPBOX] = now
                isOneDrive -> prefs[Keys.ULTIMO_BACKUP_ONEDRIVE] = now
                isNuvem -> prefs[Keys.ULTIMO_BACKUP_NUVEM] = now
                else -> prefs[Keys.ULTIMO_BACKUP_LOCAL] = now
            }
        }
    }

    /**
     * Esquece a impressão digital e a confirmação "em dia" dos destinos (todos, se nenhum for
     * informado), para o próximo backup automático rodar. Usar quando o estado do destino muda
     * por fora: restauração de backup, novo login em nuvem, troca da pasta pública.
     */
    suspend fun limparReferenciasBackup(vararg destinos: TipoBackupDestino) {
        val alvo = if (destinos.isEmpty()) TipoBackupDestino.values().toList() else destinos.toList()
        context.prefsGlobaisDataStore.edit { prefs -> alvo.forEach { limparReferenciaBackup(prefs, it) } }
    }

    /** Remove a impressão digital e a confirmação "em dia" do destino (próximo backup volta a rodar). */
    private fun limparReferenciaBackup(prefs: androidx.datastore.preferences.core.MutablePreferences, destino: TipoBackupDestino) {
        prefs.remove(Keys.impressaoDigitalBackup(destino))
        when (destino) {
            TipoBackupDestino.LOCAL -> prefs.remove(Keys.BACKUP_LOCAL_EM_DIA_EM)
            TipoBackupDestino.GOOGLE_DRIVE -> prefs.remove(Keys.BACKUP_NUVEM_EM_DIA_EM)
            else -> Unit
        }
    }

    /** Impressão digital do conteúdo no último backup bem-sucedido do destino (null se não houver). */
    suspend fun obterImpressaoDigitalBackup(destino: TipoBackupDestino): String? =
        context.prefsGlobaisDataStore.data.first()[Keys.impressaoDigitalBackup(destino)]

    suspend fun salvarImpressaoDigitalBackup(destino: TipoBackupDestino, impressao: String) {
        context.prefsGlobaisDataStore.edit { it[Keys.impressaoDigitalBackup(destino)] = impressao }
    }

    /**
     * Registra que o destino foi checado e não tinha alteração a enviar (backup pulado).
     * Só local e Google Drive entram no alerta de backup desatualizado.
     */
    suspend fun registrarBackupEmDia(destino: TipoBackupDestino) {
        val agora = System.currentTimeMillis()
        context.prefsGlobaisDataStore.edit { prefs ->
            when (destino) {
                TipoBackupDestino.LOCAL -> prefs[Keys.BACKUP_LOCAL_EM_DIA_EM] = agora
                TipoBackupDestino.GOOGLE_DRIVE -> prefs[Keys.BACKUP_NUVEM_EM_DIA_EM] = agora
                else -> Unit
            }
        }
    }

    suspend fun salvarDropbox(
        accessToken: String? = null,
        refreshToken: String? = null,
        conta: String? = null,
        backupAtivo: Boolean? = null,
        ultimoBackup: Long? = null
    ) {
        // Tokens vão para EncryptedSharedPreferences; metadados vão para DataStore.
        if (accessToken != null) secureTokenStorage.setToken(SecureTokenStorage.KEY_DROPBOX_ACCESS, accessToken.ifEmpty { null })
        if (refreshToken != null) secureTokenStorage.setToken(SecureTokenStorage.KEY_DROPBOX_REFRESH, refreshToken.ifEmpty { null })
        context.prefsGlobaisDataStore.edit { prefs ->
            if (conta != null) {
                if (conta.isEmpty()) prefs.remove(Keys.DROPBOX_CONTA)
                else prefs[Keys.DROPBOX_CONTA] = conta
            }
            backupAtivo?.let { prefs[Keys.BACKUP_DROPBOX_ATIVO] = it }
            ultimoBackup?.let { prefs[Keys.ULTIMO_BACKUP_DROPBOX] = it }
            if (ultimoBackup == 0L) limparReferenciaBackup(prefs, TipoBackupDestino.DROPBOX)
        }
    }

    suspend fun salvarGoogleDrive(
        accessToken: String? = null,
        refreshToken: String? = null,
        conta: String? = null,
        backupAtivo: Boolean? = null,
        ultimoBackup: Long? = null
    ) {
        // Tokens vão para EncryptedSharedPreferences; metadados vão para DataStore.
        if (accessToken != null) secureTokenStorage.setToken(
            SecureTokenStorage.KEY_GOOGLE_DRIVE_ACCESS,
            accessToken.ifEmpty { null })
        if (refreshToken != null) secureTokenStorage.setToken(
            SecureTokenStorage.KEY_GOOGLE_DRIVE_REFRESH,
            refreshToken.ifEmpty { null })
        context.prefsGlobaisDataStore.edit { prefs ->
            if (conta != null) {
                if (conta.isEmpty()) prefs.remove(Keys.CONTA_GOOGLE_CONECTADA)
                else prefs[Keys.CONTA_GOOGLE_CONECTADA] = conta
            }
            backupAtivo?.let { prefs[Keys.BACKUP_NUVEM_ATIVO] = it }
            ultimoBackup?.let { prefs[Keys.ULTIMO_BACKUP_NUVEM] = it }
            if (ultimoBackup == 0L) limparReferenciaBackup(prefs, TipoBackupDestino.GOOGLE_DRIVE)
        }
    }

    suspend fun salvarGoogleDriveHashFolderId(folderId: String) {
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_DRIVE_HASH_FOLDER_ID] = folderId
        }
    }

    suspend fun salvarOneDrive(
        accessToken: String? = null,
        refreshToken: String? = null,
        conta: String? = null,
        backupAtivo: Boolean? = null,
        ultimoBackup: Long? = null
    ) {
        // Tokens vão para EncryptedSharedPreferences; metadados vão para DataStore.
        if (accessToken != null) secureTokenStorage.setToken(SecureTokenStorage.KEY_ONEDRIVE_ACCESS, accessToken.ifEmpty { null })
        if (refreshToken != null) secureTokenStorage.setToken(SecureTokenStorage.KEY_ONEDRIVE_REFRESH, refreshToken.ifEmpty { null })
        context.prefsGlobaisDataStore.edit { prefs ->
            if (conta != null) {
                if (conta.isEmpty()) prefs.remove(Keys.ONEDRIVE_CONTA)
                else prefs[Keys.ONEDRIVE_CONTA] = conta
            }
            backupAtivo?.let { prefs[Keys.BACKUP_ONEDRIVE_ATIVO] = it }
            ultimoBackup?.let { prefs[Keys.ULTIMO_BACKUP_ONEDRIVE] = it }
            if (ultimoBackup == 0L) limparReferenciaBackup(prefs, TipoBackupDestino.ONE_DRIVE)
        }
    }

    // ── ConfiguracaoJornada ──────────────────────────────────────────────────

    val configuracaoJornada: Flow<ConfiguracaoJornada> =
        context.prefsGlobaisDataStore.data.map { prefs ->
            ConfiguracaoJornada(
                cargaHorariaDiariaMinutos = prefs[Keys.CARGA_HORARIA_DIARIA]
                    ?: ConfiguracaoJornada.DEFAULT_CARGA_HORARIA_DIARIA,
                cargaHorariaSemanalMinutos = prefs[Keys.CARGA_HORARIA_SEMANAL]
                    ?: ConfiguracaoJornada.DEFAULT_CARGA_HORARIA_SEMANAL,
                intervaloMinimoMinutos = prefs[Keys.INTERVALO_MINIMO]
                    ?: ConfiguracaoJornada.DEFAULT_INTERVALO_MINIMO,
                toleranciaMinutos = prefs[Keys.TOLERANCIA]
                    ?: ConfiguracaoJornada.DEFAULT_TOLERANCIA,
                jornadaMaximaDiariaMinutos = prefs[Keys.JORNADA_MAXIMA]
                    ?: ConfiguracaoJornada.DEFAULT_JORNADA_MAXIMA,
                horaEntradaPadrao = prefs[Keys.HORA_ENTRADA_PADRAO]
                    ?: ConfiguracaoJornada.DEFAULT_HORA_ENTRADA,
                minutoEntradaPadrao = prefs[Keys.MINUTO_ENTRADA_PADRAO]
                    ?: ConfiguracaoJornada.DEFAULT_MINUTO_ENTRADA,
                horaSaidaPadrao = prefs[Keys.HORA_SAIDA_PADRAO]
                    ?: ConfiguracaoJornada.DEFAULT_HORA_SAIDA,
                minutoSaidaPadrao = prefs[Keys.MINUTO_SAIDA_PADRAO]
                    ?: ConfiguracaoJornada.DEFAULT_MINUTO_SAIDA
            )
        }

    suspend fun salvarConfiguracaoJornada(configuracao: ConfiguracaoJornada) {
        Timber.d("Salvando configuração de jornada: $configuracao")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.CARGA_HORARIA_DIARIA] = configuracao.cargaHorariaDiariaMinutos
            prefs[Keys.CARGA_HORARIA_SEMANAL] = configuracao.cargaHorariaSemanalMinutos
            prefs[Keys.INTERVALO_MINIMO] = configuracao.intervaloMinimoMinutos
            prefs[Keys.TOLERANCIA] = configuracao.toleranciaMinutos
            prefs[Keys.JORNADA_MAXIMA] = configuracao.jornadaMaximaDiariaMinutos
            prefs[Keys.HORA_ENTRADA_PADRAO] = configuracao.horaEntradaPadrao
            prefs[Keys.MINUTO_ENTRADA_PADRAO] = configuracao.minutoEntradaPadrao
            prefs[Keys.HORA_SAIDA_PADRAO] = configuracao.horaSaidaPadrao
            prefs[Keys.MINUTO_SAIDA_PADRAO] = configuracao.minutoSaidaPadrao
        }
    }

    /** Apaga todas as preferências deste arquivo (exclusão de conta). */
    suspend fun limparTudo() {
        context.prefsGlobaisDataStore.edit { it.clear() }
    }

    // ── Importação pendente (resultado a exibir após reinício) ───────────────

    private object ImportacaoKeys {
        val PENDING_IMPORT_RESULT = stringPreferencesKey("pending_import_result")
    }

    suspend fun salvarImportacaoPendente(json: String) {
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[ImportacaoKeys.PENDING_IMPORT_RESULT] = json
        }
    }

    suspend fun obterImportacaoPendente(): String? =
        context.prefsGlobaisDataStore.data.map { it[ImportacaoKeys.PENDING_IMPORT_RESULT] }.first()

    suspend fun limparImportacaoPendente() {
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs.remove(ImportacaoKeys.PENDING_IMPORT_RESULT)
        }
    }

    // ── Primeiro Acesso ──────────────────────────────────────────────────────

    val isPrimeiroAcesso: Flow<Boolean> =
        context.prefsGlobaisDataStore.data.map { prefs ->
            prefs[Keys.PRIMEIRO_ACESSO] ?: true
        }

    suspend fun marcarPrimeiroAcessoConcluido() {
        Timber.d("Marcando primeiro acesso como concluído")
        context.prefsGlobaisDataStore.edit { prefs ->
            prefs[Keys.PRIMEIRO_ACESSO] = false
        }
    }
}
