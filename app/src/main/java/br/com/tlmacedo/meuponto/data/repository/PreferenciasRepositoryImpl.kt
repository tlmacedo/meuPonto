// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/PreferenciasRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extensão para criar o DataStore de preferências.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "meu_ponto_preferences"
)

/**
 * Implementação do repositório de preferências usando DataStore.
 *
 * @updated 12.0.0 - Adicionadas preferências de Autenticação e Biometria
 */
@Singleton
class PreferenciasRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val configuracaoNotificacaoEmpregoRepository: ConfiguracaoNotificacaoEmpregoRepository
) : PreferenciasRepository {

    private object PreferencesKeys {
        val EMPREGO_ATIVO_ID = longPreferencesKey("emprego_ativo_id")
        val PRIMEIRA_EXECUCAO = booleanPreferencesKey("primeira_execucao")
        val ONBOARDING_CONCLUIDO = booleanPreferencesKey("onboarding_concluido")
        val TEMA = stringPreferencesKey("tema")
        val ESTILO_VISUALIZACAO_TURNO = stringPreferencesKey("estilo_visualizacao_turno")
        val NOTIFICACOES_HABILITADAS = booleanPreferencesKey("notificacoes_habilitadas")

        // Fase 1
        val LEMBRAR_ME = booleanPreferencesKey("lembrar_me")
        val ULTIMO_EMAIL_LOGADO = stringPreferencesKey("ultimo_email_logado")
        val BLOQUEIO_BIOMETRIA = booleanPreferencesKey("privacidade_bloqueio_biometria")
        val BLOQUEIO_AUTOMATICO = booleanPreferencesKey("privacidade_bloqueio_automatico")
        val TEMPO_PARA_BLOQUEAR = stringPreferencesKey("privacidade_tempo_para_bloquear")
        val AVISO_BLOQUEIO_DESLIGADO = booleanPreferencesKey("privacidade_aviso_bloqueio_desligado")

        // Visibilidade (C-100)
        val OCULTAR_RECENTES = booleanPreferencesKey("privacidade_ocultar_recentes")
        val BLOQUEAR_CAPTURA = booleanPreferencesKey("privacidade_bloquear_captura")
        val AVISO_CHAVES_ANTIGAS = booleanPreferencesKey("privacidade_aviso_chaves_antigas")

        // Notificações granulares (legado — mantidos para compatibilidade)
        val LEMBRETE_ENTRADA = booleanPreferencesKey("notif_lembrete_entrada")
        val LEMBRETE_SAIDA = booleanPreferencesKey("notif_lembrete_saida")
        val LEMBRETE_INTERVALO = booleanPreferencesKey("notif_lembrete_intervalo")
        val ALERTA_HORA_EXTRA = booleanPreferencesKey("notif_alerta_hora_extra")
        val ALERTA_JORNADA_MAXIMA = booleanPreferencesKey("notif_alerta_jornada_maxima")
        val VIBRACAO_HABILITADA = booleanPreferencesKey("notif_vibracao")
        val SOM_HABILITADO = booleanPreferencesKey("notif_som")
        val TOM_MENSAGENS_NOTIFICACAO = stringPreferencesKey("notif_tom_mensagens")

        // Configuração detalhada de notificações
        val NOTIF_HORA_COMECA_ATIVO = booleanPreferencesKey("notif_hora_comeca_ativo")
        val NOTIF_HORA_COMECA_ANTECEDENCIA = intPreferencesKey("notif_hora_comeca_antecedencia")
        val NOTIF_ENTRADA_ANTES = intPreferencesKey("notif_entrada_antes")
        val NOTIF_ENTRADA_NO_HORARIO = booleanPreferencesKey("notif_entrada_no_horario")
        val NOTIF_ENTRADA_DEPOIS = intPreferencesKey("notif_entrada_depois")
        val NOTIF_HORA_INTERVALO_ATIVO = booleanPreferencesKey("notif_hora_intervalo_ativo")
        val NOTIF_INTERVALO_ANTES = intPreferencesKey("notif_intervalo_antes")
        val NOTIF_INTERVALO_NO_HORARIO = booleanPreferencesKey("notif_intervalo_no_horario")
        val NOTIF_INTERVALO_DEPOIS = intPreferencesKey("notif_intervalo_depois")
        val NOTIF_HORA_RETORNAR_ATIVO = booleanPreferencesKey("notif_hora_retornar_ativo")
        val NOTIF_HORA_RETORNAR_ANTECEDENCIA = intPreferencesKey("notif_hora_retornar_antecedencia")
        val NOTIF_RETORNO_ANTES = intPreferencesKey("notif_retorno_antes")
        val NOTIF_RETORNO_NO_HORARIO = booleanPreferencesKey("notif_retorno_no_horario")
        val NOTIF_RETORNO_DEPOIS = intPreferencesKey("notif_retorno_depois")
        val NOTIF_HORA_IR_CASA_ATIVO = booleanPreferencesKey("notif_hora_ir_casa_ativo")
        val NOTIF_HORA_IR_CASA_ANTECEDENCIA = intPreferencesKey("notif_hora_ir_casa_antecedencia")
        val NOTIF_HORA_IR_CASA_ATRASO = intPreferencesKey("notif_hora_ir_casa_atraso")
        val NOTIF_SAIDA_ANTES = intPreferencesKey("notif_saida_antes")
        val NOTIF_SAIDA_NO_HORARIO = booleanPreferencesKey("notif_saida_no_horario")
        val NOTIF_SAIDA_DEPOIS = intPreferencesKey("notif_saida_depois")
        val NOTIF_JORNADA_COMPLETA_ATIVO = booleanPreferencesKey("notif_jornada_completa_ativo")
        val NOTIF_SALDO_MENSAL_ATIVO = booleanPreferencesKey("notif_saldo_mensal_ativo")
        val NOTIF_BANCO_HORAS_ATIVO = booleanPreferencesKey("notif_banco_horas_ativo")
        val NOTIF_TURNO_MAXIMO_ATIVO = booleanPreferencesKey("notif_turno_maximo_ativo")
        val NOTIF_TURNO_MAXIMO_ANTECEDENCIA = intPreferencesKey("notif_turno_maximo_antecedencia")
        val NOTIF_JORNADA_MAXIMA_ATIVO = booleanPreferencesKey("notif_jornada_maxima_ativo")
        val NOTIF_JORNADA_MAXIMA_ANTECEDENCIA = intPreferencesKey("notif_jornada_maxima_antecedencia")
        val NOTIF_META_SEMANAL_ATIVO = booleanPreferencesKey("notif_meta_semanal_ativo")
        val NOTIF_META_MENSAL_ATIVO = booleanPreferencesKey("notif_meta_mensal_ativo")
        val NOTIF_TOCAR_INCESSANTEMENTE = booleanPreferencesKey("notif_tocar_incessantemente")
        val NOTIF_PERMITIR_VER_AGENDADAS = booleanPreferencesKey("notif_permitir_ver_agendadas")

        // Rastreamento de alertas (data do último disparo)
        val DATA_ALERTA_TURNO_MAXIMO = stringPreferencesKey("data_alerta_turno_maximo")
        val DATA_ALERTA_JORNADA_MAXIMA = stringPreferencesKey("data_alerta_jornada_maxima")
        val DATA_ALERTA_JORNADA_COMPLETA = stringPreferencesKey("data_alerta_jornada_completa")
        val DATA_ALERTA_SALDO_POSITIVO = stringPreferencesKey("data_alerta_saldo_positivo")
        val DATA_ALERTA_SALDO_MENSAL = stringPreferencesKey("data_alerta_saldo_mensal")
        val DATA_ALERTA_BANCO_HORAS = stringPreferencesKey("data_alerta_banco_horas")
        val DATA_ALERTA_META_SEMANAL = stringPreferencesKey("data_alerta_meta_semanal")
        val DATA_ALERTA_META_MENSAL = stringPreferencesKey("data_alerta_meta_mensal")

        // Jornada
        val CARGA_HORARIA_PADRAO = intPreferencesKey("carga_horaria_padrao")
        val INTERVALO_MINIMO_PADRAO = intPreferencesKey("intervalo_minimo_padrao")
        val TOLERANCIA_GERAL_PADRAO = intPreferencesKey("tolerancia_geral_padrao")
        val TOTAL_PONTOS_REGISTRADOS = intPreferencesKey("total_pontos_registrados")
        val AVALIACAO_SOLICITADA = booleanPreferencesKey("avaliacao_solicitada")
        val CORES_DINAMICAS = booleanPreferencesKey("cores_dinamicas")
        val HOME_RESUMO_DIA_EXPANDIDO = booleanPreferencesKey("home_resumo_dia_expandido")
        val HOME_RESUMO_DIA_ESTILO = stringPreferencesKey("home_resumo_dia_estilo")
        val COMPARTILHAR_DIA_HORARIOS = booleanPreferencesKey("compartilhar_dia_horarios")
        val COMPARTILHAR_DIA_TRABALHADO = booleanPreferencesKey("compartilhar_dia_trabalhado")
        val COMPARTILHAR_DIA_SALDO = booleanPreferencesKey("compartilhar_dia_saldo")
        val COMPARTILHAR_DIA_BANCO = booleanPreferencesKey("compartilhar_dia_banco")
        val COMPARTILHAR_DIA_COMPROVANTES = booleanPreferencesKey("compartilhar_dia_comprovantes")
        val HOME_MANTER_RESUMO_BOTAO_REGISTRO_FIXOS =
            booleanPreferencesKey("home_manter_resumo_botao_registro_fixos")
        val HISTORICO_RESUMO_PERIODO_ITENS_VISIVEIS =
            stringSetPreferencesKey("historico_resumo_periodo_itens_visiveis")
        val HISTORICO_RESUMO_PERIODO_ORDEM =
            stringPreferencesKey("historico_resumo_periodo_ordem")
        val HISTORICO_VISUALIZACAO_CALENDARIO =
            booleanPreferencesKey("historico_visualizacao_calendario")
        val HISTORICO_RESUMO_CICLO = booleanPreferencesKey("historico_resumo_ciclo")
        val DICA_ARRASTAR_RESUMO_VISTA = booleanPreferencesKey("dica_arrastar_resumo_vista")
        val APELIDO_USUARIO = stringPreferencesKey("apelido_usuario")
    }

    /**
     * Chaves antigas de privacidade que nunca tiveram efeito: só a migração as conhece, para apagá-las.
     */
    private val chavesAntigasDePrivacidade = listOf(
        booleanPreferencesKey("ocultar_preview_habilitada"),
        booleanPreferencesKey("biometria_habilitada"),
        booleanPreferencesKey("bloqueio_automatico_habilitada")
    )

    /** Acesso ao DataStore só para os testes gravarem chaves antigas, que o app já não escreve. */
    @get:VisibleForTesting
    internal val dataStoreParaTeste: DataStore<Preferences> get() = context.dataStore

    private object Defaults {
        const val TEMA = "system"
        const val ESTILO_VISUALIZACAO_TURNO = "timeline"
        const val NOTIFICACOES_HABILITADAS = true
        const val PRIMEIRA_EXECUCAO = true
        const val LEMBRAR_ME = false

        const val LEMBRETE_ENTRADA = true
        const val LEMBRETE_SAIDA = true
        const val LEMBRETE_INTERVALO = false
        const val ALERTA_HORA_EXTRA = true
        const val ALERTA_JORNADA_MAXIMA = true
        const val VIBRACAO_HABILITADA = true
        const val SOM_HABILITADO = true

        const val CARGA_HORARIA_PADRAO = 480 // 8 horas
        const val INTERVALO_MINIMO_PADRAO = 60 // 1 hora
        const val TOLERANCIA_GERAL_PADRAO = 10 // 10 minutos

        // Configuração detalhada de notificações
        const val NOTIF_HORA_COMECA_ATIVO = true
        const val NOTIF_HORA_COMECA_ANTECEDENCIA = 0
        const val NOTIF_ENTRADA_DEPOIS = 0
        const val NOTIF_ENTRADA_NO_HORARIO = true
        const val NOTIF_HORA_INTERVALO_ATIVO = false
        const val NOTIF_INTERVALO_ANTES = 0
        const val NOTIF_INTERVALO_NO_HORARIO = true
        const val NOTIF_INTERVALO_DEPOIS = 0
        const val NOTIF_HORA_RETORNAR_ATIVO = true
        const val NOTIF_HORA_RETORNAR_ANTECEDENCIA = 10
        const val NOTIF_RETORNO_DEPOIS = 0
        const val NOTIF_RETORNO_NO_HORARIO = true
        const val NOTIF_HORA_IR_CASA_ATIVO = true
        const val NOTIF_HORA_IR_CASA_ANTECEDENCIA = 10
        const val NOTIF_HORA_IR_CASA_ATRASO = -1
        const val NOTIF_SAIDA_DEPOIS = 0
        const val NOTIF_SAIDA_NO_HORARIO = true
        const val NOTIF_JORNADA_COMPLETA_ATIVO = true
        const val NOTIF_SALDO_MENSAL_ATIVO = false
        const val NOTIF_BANCO_HORAS_ATIVO = true
        const val NOTIF_TURNO_MAXIMO_ATIVO = true
        const val NOTIF_TURNO_MAXIMO_ANTECEDENCIA = 20
        const val NOTIF_JORNADA_MAXIMA_ATIVO = true
        const val NOTIF_JORNADA_MAXIMA_ANTECEDENCIA = 20
        const val NOTIF_META_SEMANAL_ATIVO = false
        const val NOTIF_META_MENSAL_ATIVO = false
        const val NOTIF_TOCAR_INCESSANTEMENTE = false
        const val NOTIF_PERMITIR_VER_AGENDADAS = false
        const val HOME_RESUMO_DIA_EXPANDIDO = true
        const val ESTILO_RESUMO_DIA = "expandido"
        const val HOME_MANTER_RESUMO_BOTAO_REGISTRO_FIXOS = true
        val HISTORICO_RESUMO_PERIODO_ITENS_VISIVEIS: Set<String> = setOf(
            "DIAS_UTEIS",
            "TRABALHADO",
            "META",
            "SALDO",
            "AUSENCIAS",
            "DESCANSO",
            "TOLERANCIAS",
            "SALDO_INICIAL",
            "BANCO_HORAS"
        )
        val HISTORICO_RESUMO_PERIODO_ORDEM: List<String> = listOf(
            "DIAS_UTEIS",
            "TRABALHADO",
            "META",
            "SALDO",
            "AUSENCIAS",
            "DESCANSO",
            "TOLERANCIAS",
            "SALDO_INICIAL",
            "BANCO_HORAS"
        )
        const val HISTORICO_VISUALIZACAO_CALENDARIO = true
        const val HISTORICO_RESUMO_CICLO = false
    }

    // ========================================================================
    // Autenticação e Segurança (Fase 1)
    // ========================================================================

    override suspend fun isLembrarMeAtivo(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.LEMBRAR_ME] ?: Defaults.LEMBRAR_ME
    }

    override suspend fun definirLembrarMe(ativo: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LEMBRAR_ME] = ativo
        }
    }

    override fun observarLembrarMe(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.LEMBRAR_ME] ?: Defaults.LEMBRAR_ME
        }
    }

    override suspend fun obterUltimoEmailLogado(): String? {
        return context.dataStore.data.first()[PreferencesKeys.ULTIMO_EMAIL_LOGADO]
    }

    override suspend fun definirUltimoEmailLogado(email: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ULTIMO_EMAIL_LOGADO] = email
        }
    }

    // ========================================================================
    // Bloqueio do app (C-100)
    // ========================================================================

    override fun observarConfiguracaoBloqueio(): Flow<ConfiguracaoBloqueio> {
        return context.dataStore.data.map { preferences ->
            val tempoGravado = preferences[PreferencesKeys.TEMPO_PARA_BLOQUEAR]
            ConfiguracaoBloqueio(
                biometria = preferences[PreferencesKeys.BLOQUEIO_BIOMETRIA] ?: false,
                automatico = preferences[PreferencesKeys.BLOQUEIO_AUTOMATICO] ?: false,
                // Valor desconhecido (backup de outra versão) volta ao padrão em vez de falhar.
                tempo = TempoParaBloquear.entries.firstOrNull { it.name == tempoGravado }
                    ?: TempoParaBloquear.PADRAO
            )
        }
    }

    override suspend fun definirBloqueioPorBiometria(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLOQUEIO_BIOMETRIA] = habilitado
            // Na mesma transação: sem biometria o bloqueio automático não existe.
            if (!habilitado) preferences[PreferencesKeys.BLOQUEIO_AUTOMATICO] = false
        }
    }

    override suspend fun definirBloqueioAutomatico(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLOQUEIO_AUTOMATICO] = habilitado
        }
    }

    override suspend fun definirTempoParaBloquear(tempo: TempoParaBloquear) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TEMPO_PARA_BLOQUEAR] = tempo.name
        }
    }

    override fun observarAvisoBloqueioDesligadoPendente(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.AVISO_BLOQUEIO_DESLIGADO] ?: false
        }
    }

    override suspend fun definirAvisoBloqueioDesligadoPendente(pendente: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.AVISO_BLOQUEIO_DESLIGADO] = pendente
        }
    }

    // ========================================================================
    // Visibilidade (C-100)
    // ========================================================================

    override fun observarConfiguracaoVisibilidade(): Flow<ConfiguracaoVisibilidade> {
        return context.dataStore.data.map { preferences ->
            ConfiguracaoVisibilidade(
                ocultarRecentes = preferences[PreferencesKeys.OCULTAR_RECENTES] ?: false,
                bloquearCaptura = preferences[PreferencesKeys.BLOQUEAR_CAPTURA] ?: false
            )
        }
    }

    override suspend fun definirOcultarRecentes(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.OCULTAR_RECENTES] = habilitado
        }
    }

    override suspend fun definirBloquearCaptura(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLOQUEAR_CAPTURA] = habilitado
        }
    }

    override suspend fun migrarChavesAntigasDePrivacidade(): Boolean {
        var algumaLigada = false
        // Tudo numa só transação: ler, apagar e marcar o aviso não podem se separar.
        context.dataStore.edit { preferences ->
            algumaLigada = chavesAntigasDePrivacidade.any { preferences[it] == true }
            chavesAntigasDePrivacidade.forEach { preferences.remove(it) }
            if (algumaLigada) preferences[PreferencesKeys.AVISO_CHAVES_ANTIGAS] = true
        }
        return algumaLigada
    }

    override fun observarAvisoChavesAntigasPendente(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.AVISO_CHAVES_ANTIGAS] ?: false
        }
    }

    override suspend fun marcarAvisoChavesAntigasVisto() {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.AVISO_CHAVES_ANTIGAS] = false
        }
    }

    // ========================================================================
    // Emprego Ativo
    // ========================================================================

    override suspend fun obterEmpregoAtivoId(): Long? {
        return context.dataStore.data.first()[PreferencesKeys.EMPREGO_ATIVO_ID]
    }

    override suspend fun definirEmpregoAtivoId(empregoId: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.EMPREGO_ATIVO_ID] = empregoId
        }
    }

    override fun observarEmpregoAtivoId(): Flow<Long?> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.EMPREGO_ATIVO_ID]
        }
    }

    override suspend fun limparEmpregoAtivo() {
        context.dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.EMPREGO_ATIVO_ID)
        }
    }

    // ========================================================================
    // Primeira Execução / Onboarding
    // ========================================================================

    override suspend fun isPrimeiraExecucao(): Boolean {
        val onboardingConcluido = context.dataStore.data
            .first()[PreferencesKeys.ONBOARDING_CONCLUIDO] ?: false
        return !onboardingConcluido
    }

    override suspend fun marcarOnboardingConcluido() {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ONBOARDING_CONCLUIDO] = true
            preferences[PreferencesKeys.PRIMEIRA_EXECUCAO] = false
        }
    }

    override fun observarPrimeiraExecucao(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            !(preferences[PreferencesKeys.ONBOARDING_CONCLUIDO] ?: false)
        }
    }

    // ========================================================================
    // Configurações Gerais do App
    // ========================================================================

    override suspend fun obterTema(): String {
        return context.dataStore.data.first()[PreferencesKeys.TEMA] ?: Defaults.TEMA
    }

    override suspend fun definirTema(tema: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TEMA] = tema
        }
    }

    override fun observarTema(): Flow<String> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.TEMA] ?: Defaults.TEMA
        }
    }

    override suspend fun obterEstiloVisualizacaoTurno(): String {
        return context.dataStore.data.first()[PreferencesKeys.ESTILO_VISUALIZACAO_TURNO]
            ?: Defaults.ESTILO_VISUALIZACAO_TURNO
    }

    override suspend fun definirEstiloVisualizacaoTurno(estilo: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ESTILO_VISUALIZACAO_TURNO] = estilo
        }
    }

    override fun observarEstiloVisualizacaoTurno(): Flow<String> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.ESTILO_VISUALIZACAO_TURNO]
                ?: Defaults.ESTILO_VISUALIZACAO_TURNO
        }
    }

    override suspend fun isNotificacoesHabilitadas(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.NOTIFICACOES_HABILITADAS]
            ?: Defaults.NOTIFICACOES_HABILITADAS
    }

    override suspend fun definirNotificacoesHabilitadas(habilitadas: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIFICACOES_HABILITADAS] = habilitadas
        }
    }

    override fun observarNotificacoesHabilitadas(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.NOTIFICACOES_HABILITADAS]
                ?: Defaults.NOTIFICACOES_HABILITADAS
        }
    }

    // ---- Preferências granulares de notificação ----

    override suspend fun isLembreteEntradaHabilitado(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.LEMBRETE_ENTRADA]
            ?: Defaults.LEMBRETE_ENTRADA
    }

    override suspend fun definirLembreteEntrada(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LEMBRETE_ENTRADA] = habilitado
        }
    }

    override fun observarLembreteEntrada(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.LEMBRETE_ENTRADA] ?: Defaults.LEMBRETE_ENTRADA
        }
    }

    override suspend fun isLembreteSaidaHabilitado(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.LEMBRETE_SAIDA]
            ?: Defaults.LEMBRETE_SAIDA
    }

    override suspend fun definirLembreteSaida(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LEMBRETE_SAIDA] = habilitado
        }
    }

    override fun observarLembreteSaida(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.LEMBRETE_SAIDA] ?: Defaults.LEMBRETE_SAIDA
        }
    }

    override suspend fun isLembreteIntervaloHabilitado(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.LEMBRETE_INTERVALO]
            ?: Defaults.LEMBRETE_INTERVALO
    }

    override suspend fun definirLembreteIntervalo(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LEMBRETE_INTERVALO] = habilitado
        }
    }

    override fun observarLembreteIntervalo(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.LEMBRETE_INTERVALO] ?: Defaults.LEMBRETE_INTERVALO
        }
    }

    override suspend fun isAlertaHoraExtraHabilitado(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.ALERTA_HORA_EXTRA]
            ?: Defaults.ALERTA_HORA_EXTRA
    }

    override suspend fun definirAlertaHoraExtra(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ALERTA_HORA_EXTRA] = habilitado
        }
    }

    override fun observarAlertaHoraExtra(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.ALERTA_HORA_EXTRA] ?: Defaults.ALERTA_HORA_EXTRA
        }
    }

    override suspend fun isAlertaJornadaMaximaHabilitado(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.ALERTA_JORNADA_MAXIMA]
            ?: Defaults.ALERTA_JORNADA_MAXIMA
    }

    override suspend fun definirAlertaJornadaMaxima(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ALERTA_JORNADA_MAXIMA] = habilitado
        }
    }

    override fun observarAlertaJornadaMaxima(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.ALERTA_JORNADA_MAXIMA] ?: Defaults.ALERTA_JORNADA_MAXIMA
        }
    }

    override suspend fun isVibracaoHabilitada(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.VIBRACAO_HABILITADA]
            ?: Defaults.VIBRACAO_HABILITADA
    }

    override suspend fun definirVibracao(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VIBRACAO_HABILITADA] = habilitado
        }
    }

    override fun observarVibracao(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.VIBRACAO_HABILITADA] ?: Defaults.VIBRACAO_HABILITADA
        }
    }

    override suspend fun obterTomMensagensNotificacao(): TomMensagensNotificacao =
        TomMensagensNotificacao.from(
            context.dataStore.data.first()[PreferencesKeys.TOM_MENSAGENS_NOTIFICACAO]
        )

    override fun observarTomMensagensNotificacao(): Flow<TomMensagensNotificacao> =
        context.dataStore.data.map { preferences ->
            TomMensagensNotificacao.from(preferences[PreferencesKeys.TOM_MENSAGENS_NOTIFICACAO])
        }

    override suspend fun definirTomMensagensNotificacao(tom: TomMensagensNotificacao) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TOM_MENSAGENS_NOTIFICACAO] = tom.name
        }
    }

    override suspend fun isSomHabilitado(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.SOM_HABILITADO]
            ?: Defaults.SOM_HABILITADO
    }

    override suspend fun definirSom(habilitado: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SOM_HABILITADO] = habilitado
        }
    }

    override fun observarSom(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.SOM_HABILITADO] ?: Defaults.SOM_HABILITADO
        }
    }

    // ========================================================================
    // Configurações de Jornada (Padrões Globais)
    // ========================================================================

    override suspend fun obterCargaHorariaPadrao(): Int {
        return context.dataStore.data.first()[PreferencesKeys.CARGA_HORARIA_PADRAO]
            ?: Defaults.CARGA_HORARIA_PADRAO
    }

    override suspend fun definirCargaHorariaPadrao(minutos: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CARGA_HORARIA_PADRAO] = minutos
        }
    }

    override fun observarCargaHorariaPadrao(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.CARGA_HORARIA_PADRAO] ?: Defaults.CARGA_HORARIA_PADRAO
        }
    }

    override suspend fun obterIntervaloMinimoPadrao(): Int {
        return context.dataStore.data.first()[PreferencesKeys.INTERVALO_MINIMO_PADRAO]
            ?: Defaults.INTERVALO_MINIMO_PADRAO
    }

    override suspend fun definirIntervaloMinimoPadrao(minutos: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.INTERVALO_MINIMO_PADRAO] = minutos
        }
    }

    override fun observarIntervaloMinimoPadrao(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.INTERVALO_MINIMO_PADRAO] ?: Defaults.INTERVALO_MINIMO_PADRAO
        }
    }

    override suspend fun obterToleranciaGeralPadrao(): Int {
        return context.dataStore.data.first()[PreferencesKeys.TOLERANCIA_GERAL_PADRAO]
            ?: Defaults.TOLERANCIA_GERAL_PADRAO
    }

    override suspend fun definirToleranciaGeralPadrao(minutos: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TOLERANCIA_GERAL_PADRAO] = minutos
        }
    }

    override fun observarToleranciaGeralPadrao(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.TOLERANCIA_GERAL_PADRAO] ?: Defaults.TOLERANCIA_GERAL_PADRAO
        }
    }

    override suspend fun incrementarTotalPontosRegistrados(): Int {
        var novoTotal = 0
        context.dataStore.edit { prefs ->
            novoTotal = (prefs[PreferencesKeys.TOTAL_PONTOS_REGISTRADOS] ?: 0) + 1
            prefs[PreferencesKeys.TOTAL_PONTOS_REGISTRADOS] = novoTotal
        }
        return novoTotal
    }

    override suspend fun isAvaliacaoJaSolicitada(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.AVALIACAO_SOLICITADA] ?: false
    }

    override suspend fun marcarAvaliacaoSolicitada() {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.AVALIACAO_SOLICITADA] = true
        }
    }

    override fun observarCorDinamica(): Flow<Boolean> =
        context.dataStore.data.map { it[PreferencesKeys.CORES_DINAMICAS] ?: false }

    override suspend fun definirCorDinamica(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.CORES_DINAMICAS] = enabled }
    }

    // Migração: preferência antiga era um Boolean (expandido/recolhido). A nova
    // chave de estilo (3 estados) prevalece; se ainda não foi gravada, usamos o
    // valor do Boolean antigo como ponto de partida para não resetar a
    // preferência de quem já usava o app antes desta mudança.
    private fun resolverEstiloResumoDia(preferences: Preferences): String {
        preferences[PreferencesKeys.HOME_RESUMO_DIA_ESTILO]?.let { return it }
        preferences[PreferencesKeys.HOME_RESUMO_DIA_EXPANDIDO]?.let { expandidoAntigo ->
            return if (expandidoAntigo) "expandido" else "compacto"
        }
        return Defaults.ESTILO_RESUMO_DIA
    }

    override suspend fun obterEstiloResumoDia(): String {
        return resolverEstiloResumoDia(context.dataStore.data.first())
    }

    override suspend fun definirEstiloResumoDia(estilo: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HOME_RESUMO_DIA_ESTILO] = estilo
        }
    }

    override fun observarEstiloResumoDia(): Flow<String> =
        context.dataStore.data.map { preferences -> resolverEstiloResumoDia(preferences) }

    override suspend fun obterOpcoesCompartilhamentoDia(): OpcoesCompartilhamentoDia {
        val p = context.dataStore.data.first()
        val padrao = OpcoesCompartilhamentoDia()
        return OpcoesCompartilhamentoDia(
            horarios = p[PreferencesKeys.COMPARTILHAR_DIA_HORARIOS] ?: padrao.horarios,
            trabalhado = p[PreferencesKeys.COMPARTILHAR_DIA_TRABALHADO] ?: padrao.trabalhado,
            saldoDia = p[PreferencesKeys.COMPARTILHAR_DIA_SALDO] ?: padrao.saldoDia,
            bancoHoras = p[PreferencesKeys.COMPARTILHAR_DIA_BANCO] ?: padrao.bancoHoras,
            comprovantes = p[PreferencesKeys.COMPARTILHAR_DIA_COMPROVANTES] ?: padrao.comprovantes
        )
    }

    override suspend fun definirOpcoesCompartilhamentoDia(opcoes: OpcoesCompartilhamentoDia) {
        context.dataStore.edit { p ->
            p[PreferencesKeys.COMPARTILHAR_DIA_HORARIOS] = opcoes.horarios
            p[PreferencesKeys.COMPARTILHAR_DIA_TRABALHADO] = opcoes.trabalhado
            p[PreferencesKeys.COMPARTILHAR_DIA_SALDO] = opcoes.saldoDia
            p[PreferencesKeys.COMPARTILHAR_DIA_BANCO] = opcoes.bancoHoras
            p[PreferencesKeys.COMPARTILHAR_DIA_COMPROVANTES] = opcoes.comprovantes
        }
    }

    override suspend fun isManterResumoBotaoRegistroFixos(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.HOME_MANTER_RESUMO_BOTAO_REGISTRO_FIXOS]
            ?: Defaults.HOME_MANTER_RESUMO_BOTAO_REGISTRO_FIXOS
    }

    override suspend fun definirManterResumoBotaoRegistroFixos(fixo: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HOME_MANTER_RESUMO_BOTAO_REGISTRO_FIXOS] = fixo
        }
    }

    override fun observarManterResumoBotaoRegistroFixos(): Flow<Boolean> =
        context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.HOME_MANTER_RESUMO_BOTAO_REGISTRO_FIXOS]
                ?: Defaults.HOME_MANTER_RESUMO_BOTAO_REGISTRO_FIXOS
        }

    override suspend fun obterResumoPeriodoItensVisiveis(): Set<String> {
        return context.dataStore.data.first()[PreferencesKeys.HISTORICO_RESUMO_PERIODO_ITENS_VISIVEIS]
            ?: Defaults.HISTORICO_RESUMO_PERIODO_ITENS_VISIVEIS
    }

    override suspend fun definirResumoPeriodoItensVisiveis(itens: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HISTORICO_RESUMO_PERIODO_ITENS_VISIVEIS] = itens
        }
    }

    override fun observarResumoPeriodoItensVisiveis(): Flow<Set<String>> =
        context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.HISTORICO_RESUMO_PERIODO_ITENS_VISIVEIS]
                ?: Defaults.HISTORICO_RESUMO_PERIODO_ITENS_VISIVEIS
        }

    override suspend fun obterResumoPeriodoOrdemItens(): List<String> {
        val raw = context.dataStore.data.first()[PreferencesKeys.HISTORICO_RESUMO_PERIODO_ORDEM]
        return raw
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: Defaults.HISTORICO_RESUMO_PERIODO_ORDEM
    }

    override suspend fun definirResumoPeriodoOrdemItens(ordem: List<String>) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HISTORICO_RESUMO_PERIODO_ORDEM] = ordem.joinToString(",")
        }
    }

    override fun observarResumoPeriodoOrdemItens(): Flow<List<String>> =
        context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.HISTORICO_RESUMO_PERIODO_ORDEM]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() }
                ?: Defaults.HISTORICO_RESUMO_PERIODO_ORDEM
        }

    override suspend fun isHistoricoVisualizacaoCalendario(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.HISTORICO_VISUALIZACAO_CALENDARIO]
            ?: Defaults.HISTORICO_VISUALIZACAO_CALENDARIO
    }

    override suspend fun definirHistoricoVisualizacaoCalendario(calendario: Boolean) {
        /*
         * Preferência visual do Histórico.
         * Como o backup completo já exporta/importa a pasta datastore, esta
         * escolha acompanha automaticamente exportações e restaurações do app.
         */
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HISTORICO_VISUALIZACAO_CALENDARIO] = calendario
        }
    }

    override fun observarHistoricoVisualizacaoCalendario(): Flow<Boolean> =
        context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.HISTORICO_VISUALIZACAO_CALENDARIO]
                ?: Defaults.HISTORICO_VISUALIZACAO_CALENDARIO
        }

    override suspend fun isHistoricoResumoCiclo(): Boolean {
        return context.dataStore.data.first()[PreferencesKeys.HISTORICO_RESUMO_CICLO]
            ?: Defaults.HISTORICO_RESUMO_CICLO
    }

    override suspend fun definirHistoricoResumoCiclo(ciclo: Boolean) {
        // Preferência visual do Histórico; acompanha backup/restauração da pasta datastore.
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HISTORICO_RESUMO_CICLO] = ciclo
        }
    }

    override fun observarHistoricoResumoCiclo(): Flow<Boolean> =
        context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.HISTORICO_RESUMO_CICLO] ?: Defaults.HISTORICO_RESUMO_CICLO
        }

    override suspend fun isDicaArrastarResumoVista(): Boolean =
        context.dataStore.data.map { it[PreferencesKeys.DICA_ARRASTAR_RESUMO_VISTA] ?: false }
            .first()

    override suspend fun marcarDicaArrastarResumoVista() {
        context.dataStore.edit { it[PreferencesKeys.DICA_ARRASTAR_RESUMO_VISTA] = true }
    }

    override fun observarDicaArrastarResumoVista(): Flow<Boolean> =
        context.dataStore.data.map { it[PreferencesKeys.DICA_ARRASTAR_RESUMO_VISTA] ?: false }


    override suspend fun obterApelidoUsuario(): String? =
        context.dataStore.data.first()[PreferencesKeys.APELIDO_USUARIO]

    override suspend fun definirApelidoUsuario(apelido: String) {
        context.dataStore.edit { it[PreferencesKeys.APELIDO_USUARIO] = apelido }
    }

    override fun observarApelidoUsuario(): Flow<String?> =
        context.dataStore.data.map { it[PreferencesKeys.APELIDO_USUARIO] }

    // ========================================================================
    // Configuração detalhada de notificações
    // ========================================================================

    fun observarConfiguracaoNotificacoesLegadaDataStore(): Flow<ConfiguracaoNotificacoes> =
        context.dataStore.data.map { prefs ->
            ConfiguracaoNotificacoes(
                horaComecaAtivo = prefs[PreferencesKeys.NOTIF_HORA_COMECA_ATIVO] ?: Defaults.NOTIF_HORA_COMECA_ATIVO,
                horaComecaAntecedenciaMinutos = prefs[PreferencesKeys.NOTIF_HORA_COMECA_ANTECEDENCIA] ?: Defaults.NOTIF_HORA_COMECA_ANTECEDENCIA,
                entradaAntesMinutos = prefs[PreferencesKeys.NOTIF_ENTRADA_ANTES]
                    ?: prefs[PreferencesKeys.NOTIF_HORA_COMECA_ANTECEDENCIA]
                    ?: Defaults.NOTIF_HORA_COMECA_ANTECEDENCIA,
                entradaNoHorarioAtivo = prefs[PreferencesKeys.NOTIF_ENTRADA_NO_HORARIO]
                    ?: Defaults.NOTIF_ENTRADA_NO_HORARIO,
                entradaDepoisMinutos = prefs[PreferencesKeys.NOTIF_ENTRADA_DEPOIS]
                    ?: Defaults.NOTIF_ENTRADA_DEPOIS,
                horaIntervaloAtivo = prefs[PreferencesKeys.NOTIF_HORA_INTERVALO_ATIVO] ?: Defaults.NOTIF_HORA_INTERVALO_ATIVO,
                intervaloAntesMinutos = prefs[PreferencesKeys.NOTIF_INTERVALO_ANTES]
                    ?: Defaults.NOTIF_INTERVALO_ANTES,
                intervaloNoHorarioAtivo = prefs[PreferencesKeys.NOTIF_INTERVALO_NO_HORARIO]
                    ?: Defaults.NOTIF_INTERVALO_NO_HORARIO,
                intervaloDepoisMinutos = prefs[PreferencesKeys.NOTIF_INTERVALO_DEPOIS]
                    ?: Defaults.NOTIF_INTERVALO_DEPOIS,
                horaRetornarAtivo = prefs[PreferencesKeys.NOTIF_HORA_RETORNAR_ATIVO] ?: Defaults.NOTIF_HORA_RETORNAR_ATIVO,
                horaRetornarAntecedenciaMinutos = prefs[PreferencesKeys.NOTIF_HORA_RETORNAR_ANTECEDENCIA] ?: Defaults.NOTIF_HORA_RETORNAR_ANTECEDENCIA,
                retornoAntesMinutos = prefs[PreferencesKeys.NOTIF_RETORNO_ANTES]
                    ?: prefs[PreferencesKeys.NOTIF_HORA_RETORNAR_ANTECEDENCIA]
                    ?: Defaults.NOTIF_HORA_RETORNAR_ANTECEDENCIA,
                retornoNoHorarioAtivo = prefs[PreferencesKeys.NOTIF_RETORNO_NO_HORARIO]
                    ?: Defaults.NOTIF_RETORNO_NO_HORARIO,
                retornoDepoisMinutos = prefs[PreferencesKeys.NOTIF_RETORNO_DEPOIS]
                    ?: Defaults.NOTIF_RETORNO_DEPOIS,
                horaIrCasaAtivo = prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ATIVO] ?: Defaults.NOTIF_HORA_IR_CASA_ATIVO,
                horaIrCasaAntecedenciaMinutos = prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ANTECEDENCIA] ?: Defaults.NOTIF_HORA_IR_CASA_ANTECEDENCIA,
                horaIrCasaAtrasoMinutos = prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ATRASO] ?: Defaults.NOTIF_HORA_IR_CASA_ATRASO,
                saidaAntesMinutos = prefs[PreferencesKeys.NOTIF_SAIDA_ANTES]
                    ?: prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ANTECEDENCIA]
                    ?: Defaults.NOTIF_HORA_IR_CASA_ANTECEDENCIA,
                saidaNoHorarioAtivo = prefs[PreferencesKeys.NOTIF_SAIDA_NO_HORARIO]
                    ?: Defaults.NOTIF_SAIDA_NO_HORARIO,
                saidaDepoisMinutos = prefs[PreferencesKeys.NOTIF_SAIDA_DEPOIS]
                    ?: prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ATRASO]
                        ?.takeIf { it > 0 }
                    ?: Defaults.NOTIF_SAIDA_DEPOIS,
                jornadaCompletaAtivo = prefs[PreferencesKeys.NOTIF_JORNADA_COMPLETA_ATIVO]
                    ?: Defaults.NOTIF_JORNADA_COMPLETA_ATIVO,
                saldoMensalPositivoAtivo = prefs[PreferencesKeys.NOTIF_SALDO_MENSAL_ATIVO] ?: Defaults.NOTIF_SALDO_MENSAL_ATIVO,
                bancoHorasPositivoAtivo = prefs[PreferencesKeys.NOTIF_BANCO_HORAS_ATIVO] ?: Defaults.NOTIF_BANCO_HORAS_ATIVO,
                turnoMaximoExcedidoAtivo = prefs[PreferencesKeys.NOTIF_TURNO_MAXIMO_ATIVO] ?: Defaults.NOTIF_TURNO_MAXIMO_ATIVO,
                turnoMaximoAntecedenciaMinutos = prefs[PreferencesKeys.NOTIF_TURNO_MAXIMO_ANTECEDENCIA] ?: Defaults.NOTIF_TURNO_MAXIMO_ANTECEDENCIA,
                jornadaMaximaExcedidaAtivo = prefs[PreferencesKeys.NOTIF_JORNADA_MAXIMA_ATIVO] ?: Defaults.NOTIF_JORNADA_MAXIMA_ATIVO,
                jornadaMaximaAntecedenciaMinutos = prefs[PreferencesKeys.NOTIF_JORNADA_MAXIMA_ANTECEDENCIA] ?: Defaults.NOTIF_JORNADA_MAXIMA_ANTECEDENCIA,
                metaSemanalAtivo = prefs[PreferencesKeys.NOTIF_META_SEMANAL_ATIVO] ?: Defaults.NOTIF_META_SEMANAL_ATIVO,
                metaMensalAtivo = prefs[PreferencesKeys.NOTIF_META_MENSAL_ATIVO] ?: Defaults.NOTIF_META_MENSAL_ATIVO,
                tocarIncessantemente = prefs[PreferencesKeys.NOTIF_TOCAR_INCESSANTEMENTE] ?: Defaults.NOTIF_TOCAR_INCESSANTEMENTE,
                permitirVerAgendadas = prefs[PreferencesKeys.NOTIF_PERMITIR_VER_AGENDADAS] ?: Defaults.NOTIF_PERMITIR_VER_AGENDADAS
            )
        }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observarConfiguracaoNotificacoes(): Flow<ConfiguracaoNotificacoes> =
        observarEmpregoAtivoId().flatMapLatest { empregoId ->
            if (empregoId == null) {
                observarConfiguracaoNotificacoesLegadaDataStore()
            } else {
                configuracaoNotificacaoEmpregoRepository.observar(empregoId)
            }
        }

    override fun observarConfiguracaoNotificacoes(empregoId: Long): Flow<ConfiguracaoNotificacoes> =
        configuracaoNotificacaoEmpregoRepository.observar(empregoId)

    override suspend fun obterConfiguracaoNotificacoes(): ConfiguracaoNotificacoes =
        obterEmpregoAtivoId()
            ?.let { obterConfiguracaoNotificacoes(it) }
            ?: observarConfiguracaoNotificacoesLegadaDataStore().first()

    override suspend fun obterConfiguracaoNotificacoes(empregoId: Long): ConfiguracaoNotificacoes =
        configuracaoNotificacaoEmpregoRepository.obterOuCriar(
            empregoId = empregoId,
            fallback = observarConfiguracaoNotificacoesLegadaDataStore().first()
        )

    suspend fun obterConfiguracaoNotificacoesLegada(): ConfiguracaoNotificacoes =
        observarConfiguracaoNotificacoesLegadaDataStore().first()

    override suspend fun salvarConfiguracaoNotificacoes(config: ConfiguracaoNotificacoes) {
        val empregoId = obterEmpregoAtivoId()
        if (empregoId != null) {
            salvarConfiguracaoNotificacoes(empregoId, config)
            return
        }
        salvarConfiguracaoNotificacoesLegadaDataStore(config)
    }

    override suspend fun salvarConfiguracaoNotificacoes(
        empregoId: Long,
        config: ConfiguracaoNotificacoes
    ) {
        configuracaoNotificacaoEmpregoRepository.salvar(empregoId, config)
    }

    private suspend fun salvarConfiguracaoNotificacoesLegadaDataStore(config: ConfiguracaoNotificacoes) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.NOTIF_HORA_COMECA_ATIVO] = config.horaComecaAtivo
            prefs[PreferencesKeys.NOTIF_HORA_COMECA_ANTECEDENCIA] = config.horaComecaAntecedenciaMinutos
            prefs[PreferencesKeys.NOTIF_ENTRADA_ANTES] = config.entradaAntesMinutos
            prefs[PreferencesKeys.NOTIF_ENTRADA_NO_HORARIO] = config.entradaNoHorarioAtivo
            prefs[PreferencesKeys.NOTIF_ENTRADA_DEPOIS] = config.entradaDepoisMinutos
            prefs[PreferencesKeys.NOTIF_HORA_INTERVALO_ATIVO] = config.horaIntervaloAtivo
            prefs[PreferencesKeys.NOTIF_INTERVALO_ANTES] = config.intervaloAntesMinutos
            prefs[PreferencesKeys.NOTIF_INTERVALO_NO_HORARIO] = config.intervaloNoHorarioAtivo
            prefs[PreferencesKeys.NOTIF_INTERVALO_DEPOIS] = config.intervaloDepoisMinutos
            prefs[PreferencesKeys.NOTIF_HORA_RETORNAR_ATIVO] = config.horaRetornarAtivo
            prefs[PreferencesKeys.NOTIF_HORA_RETORNAR_ANTECEDENCIA] = config.retornoAntesMinutos
            prefs[PreferencesKeys.NOTIF_RETORNO_ANTES] = config.retornoAntesMinutos
            prefs[PreferencesKeys.NOTIF_RETORNO_NO_HORARIO] = config.retornoNoHorarioAtivo
            prefs[PreferencesKeys.NOTIF_RETORNO_DEPOIS] = config.retornoDepoisMinutos
            prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ATIVO] = config.horaIrCasaAtivo
            prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ANTECEDENCIA] = config.saidaAntesMinutos
            prefs[PreferencesKeys.NOTIF_HORA_IR_CASA_ATRASO] = config.saidaDepoisMinutos
            prefs[PreferencesKeys.NOTIF_SAIDA_ANTES] = config.saidaAntesMinutos
            prefs[PreferencesKeys.NOTIF_SAIDA_NO_HORARIO] = config.saidaNoHorarioAtivo
            prefs[PreferencesKeys.NOTIF_SAIDA_DEPOIS] = config.saidaDepoisMinutos
            prefs[PreferencesKeys.NOTIF_JORNADA_COMPLETA_ATIVO] = config.jornadaCompletaAtivo
            prefs[PreferencesKeys.NOTIF_SALDO_MENSAL_ATIVO] = config.saldoMensalPositivoAtivo
            prefs[PreferencesKeys.NOTIF_BANCO_HORAS_ATIVO] = config.bancoHorasPositivoAtivo
            prefs[PreferencesKeys.NOTIF_TURNO_MAXIMO_ATIVO] = config.turnoMaximoExcedidoAtivo
            prefs[PreferencesKeys.NOTIF_TURNO_MAXIMO_ANTECEDENCIA] = config.turnoMaximoAntecedenciaMinutos
            prefs[PreferencesKeys.NOTIF_JORNADA_MAXIMA_ATIVO] = config.jornadaMaximaExcedidaAtivo
            prefs[PreferencesKeys.NOTIF_JORNADA_MAXIMA_ANTECEDENCIA] = config.jornadaMaximaAntecedenciaMinutos
            prefs[PreferencesKeys.NOTIF_META_SEMANAL_ATIVO] = config.metaSemanalAtivo
            prefs[PreferencesKeys.NOTIF_META_MENSAL_ATIVO] = config.metaMensalAtivo
            prefs[PreferencesKeys.NOTIF_TOCAR_INCESSANTEMENTE] = config.tocarIncessantemente
            prefs[PreferencesKeys.NOTIF_PERMITIR_VER_AGENDADAS] = config.permitirVerAgendadas
        }
    }

    override suspend fun obterDataUltimoAlertaTurnoMaximo(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_TURNO_MAXIMO]

    override suspend fun definirDataUltimoAlertaTurnoMaximo(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_TURNO_MAXIMO] = data }
    }

    override suspend fun obterDataUltimoAlertaJornadaMaxima(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_JORNADA_MAXIMA]

    override suspend fun definirDataUltimoAlertaJornadaMaxima(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_JORNADA_MAXIMA] = data }
    }

    override suspend fun obterDataUltimoAlertaJornadaCompleta(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_JORNADA_COMPLETA]

    override suspend fun definirDataUltimoAlertaJornadaCompleta(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_JORNADA_COMPLETA] = data }
    }

    override suspend fun obterDataUltimoAlertaSaldoPositivo(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_SALDO_POSITIVO]

    override suspend fun definirDataUltimoAlertaSaldoPositivo(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_SALDO_POSITIVO] = data }
    }

    override suspend fun obterDataUltimoAlertaSaldoMensal(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_SALDO_MENSAL]

    override suspend fun definirDataUltimoAlertaSaldoMensal(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_SALDO_MENSAL] = data }
    }

    override suspend fun obterDataUltimoAlertaBancoHoras(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_BANCO_HORAS]

    override suspend fun definirDataUltimoAlertaBancoHoras(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_BANCO_HORAS] = data }
    }

    override suspend fun obterDataUltimoAlertaMetaSemanal(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_META_SEMANAL]

    override suspend fun definirDataUltimoAlertaMetaSemanal(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_META_SEMANAL] = data }
    }

    override suspend fun obterDataUltimoAlertaMetaMensal(): String? =
        context.dataStore.data.first()[PreferencesKeys.DATA_ALERTA_META_MENSAL]

    override suspend fun definirDataUltimoAlertaMetaMensal(data: String) {
        context.dataStore.edit { it[PreferencesKeys.DATA_ALERTA_META_MENSAL] = data }
    }

    override suspend fun limparTudo() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
