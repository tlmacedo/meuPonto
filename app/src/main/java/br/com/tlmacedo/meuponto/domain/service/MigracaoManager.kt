// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/service/MigracaoManager.kt
package br.com.tlmacedo.meuponto.domain.service

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
// import br.com.tlmacedo.meuponto.domain.usecase.chamado.PopularChamadosInicialUseCase
import br.com.tlmacedo.meuponto.data.repository.PreferenciasRepositoryImpl
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularToleranciasPontosUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

private val Context.migracaoDataStore by preferencesDataStore(name = "migracoes")

/**
 * Gerenciador de migrações de dados do aplicativo.
 *
 * Controla a execução única de migrações necessárias após atualizações
 * que alterem a lógica de cálculo ou estrutura de dados.
 *
 * @author Thiago
 * @since 7.1.0
 */
@Singleton
class MigracaoManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recalcularToleranciasPontosUseCase: RecalcularToleranciasPontosUseCase,
    private val preferenciasRepository: PreferenciasRepositoryImpl,
    private val configuracaoNotificacaoEmpregoRepository: ConfiguracaoNotificacaoEmpregoRepository,
    private val usuarioDao: br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
    // private val popularChamadosInicialUseCase: PopularChamadosInicialUseCase
) {

    companion object {
        // Chaves das migrações - adicione novas migrações aqui
        private val MIGRACAO_V7_1_TOLERANCIA_INTERVALO =
            booleanPreferencesKey("migracao_v7_1_tolerancia_intervalo")
        private val SEED_CHAMADOS_WHATSAPP_20260521 =
            booleanPreferencesKey("seed_chamados_whatsapp_20260521")
        private val MIGRACAO_CONFIG_NOTIFICACOES_ROOM_202605 =
            booleanPreferencesKey("migracao_config_notificacoes_room_202605")
        private val MIGRACAO_APELIDO_USUARIO_ROOM_20260531 =
            booleanPreferencesKey("migracao_apelido_usuario_room_20260531")
        private val MIGRACAO_HORA_CONSIDERADA_20260604 =
            booleanPreferencesKey("migracao_hora_considerada_20260604")
        private val MIGRACAO_TOLERANCIAS_ATUALIZACAO_20260607 =
            booleanPreferencesKey("migracao_tolerancias_atualizacao_20260607")
        private val MIGRACAO_HORA_CONSIDERADA_ALMOCO_PRINCIPAL_20260621 =
            booleanPreferencesKey("migracao_hora_considerada_almoco_principal_20260621")
    }

    /**
     * Executa todas as migrações pendentes.
     * Deve ser chamado na inicialização do app.
     */
    suspend fun executarMigracoesPendentes() {
        Timber.i("Verificando migrações pendentes...")

        executarMigracaoToleranciaIntervalo()
        executarMigracaoHoraConsiderada20260604()
        executarMigracaoToleranciasAtualizacao20260607()
        executarMigracaoHoraConsideradaAlmocoPrincipal20260621()
        executarMigracaoConfiguracoesNotificacaoRoom()
        executarMigracaoApelidoUsuarioRoom()
        // executarSeedChamadosWhatsapp()

        Timber.i("Verificação de migrações concluída")
    }

    /**
     * Migração v7.1.0 - Recalcula tolerâncias de volta do intervalo.
     *
     * Corrige o bug onde a horaConsiderada da volta do intervalo
     * não estava sendo calculada corretamente.
     */
    private suspend fun executarMigracaoToleranciaIntervalo() {
        val jaExecutada = context.migracaoDataStore.data
            .map { preferences -> preferences[MIGRACAO_V7_1_TOLERANCIA_INTERVALO] ?: false }
            .first()

        if (jaExecutada) {
            Timber.d("Migração v7.1 (tolerância intervalo) já executada")
            return
        }

        Timber.i("Executando migração v7.1 - Recálculo de tolerâncias de intervalo...")

        try {
            val resultado = recalcularToleranciasPontosUseCase()

            if (resultado.sucesso) {
                Timber.i(
                    "Migração v7.1 concluída: %d dias processados, %d pontos processados, %d atualizados",
                    resultado.totalDiasProcessados,
                    resultado.totalPontosProcessados,
                    resultado.totalPontosAtualizados
                )

                // Marca a migração como executada
                context.migracaoDataStore.edit { preferences ->
                    preferences[MIGRACAO_V7_1_TOLERANCIA_INTERVALO] = true
                }
            } else {
                Timber.e("Migração v7.1 concluída com erros: ${resultado.erros}")
                // Não marca como executada para tentar novamente
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao executar migração v7.1")
            // Não marca como executada para tentar novamente
        }
    }

    /**
     * Migração 2026-06-07.
     *
     * Força um recálculo único da horaConsiderada após os ajustes recentes em:
     * - recálculo centralizado por dia;
     * - atualização de versão/jornada;
     * - importação do Ponto Fácil;
     * - eventos de saldo e ciclos de banco.
     *
     * A migração é idempotente: se falhar, não marca como executada e tenta de novo
     * na próxima inicialização.
     */
    private suspend fun executarMigracaoToleranciasAtualizacao20260607() {
        val jaExecutada = context.migracaoDataStore.data
            .map { preferences -> preferences[MIGRACAO_TOLERANCIAS_ATUALIZACAO_20260607] ?: false }
            .first()

        if (jaExecutada) {
            Timber.d("Migração de tolerâncias 2026-06-07 já executada")
            return
        }

        Timber.i("Executando migração de tolerâncias 2026-06-07...")

        try {
            val resultado = recalcularToleranciasPontosUseCase()

            if (resultado.sucesso) {
                Timber.i(
                    "Migração tolerâncias 2026-06-07 concluída: %d dias, %d pontos, %d atualizados",
                    resultado.totalDiasProcessados,
                    resultado.totalPontosProcessados,
                    resultado.totalPontosAtualizados
                )

                context.migracaoDataStore.edit { preferences ->
                    preferences[MIGRACAO_TOLERANCIAS_ATUALIZACAO_20260607] = true
                }
            } else {
                Timber.e("Migração tolerâncias 2026-06-07 com erros: ${resultado.erros}")
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao executar migração de tolerâncias 2026-06-07")
        }
    }

    /**
     * Migração 2026-06-21.
     *
     * Recalcula novamente a horaConsiderada dos pontos existentes após a
     * correção da regra de almoço principal único:
     *
     * - dataHora/data/hora continuam sendo a hora real/original do ponto;
     * - horaConsiderada é a hora válida para cálculo;
     * - pontos sem ajuste válido devem persistir horaConsiderada = hora;
     * - apenas o retorno do almoço principal pode manter tolerância aplicada.
     *
     * Esta migração corrige dados históricos onde um segundo intervalo do dia
     * manteve horaConsiderada antiga, mesmo após o almoço principal já ter
     * cumprido o mínimo.
     */
    private suspend fun executarMigracaoHoraConsideradaAlmocoPrincipal20260621() {
        val jaExecutada = context.migracaoDataStore.data
            .map { preferences ->
                preferences[MIGRACAO_HORA_CONSIDERADA_ALMOCO_PRINCIPAL_20260621] ?: false
            }
            .first()

        if (jaExecutada) {
            Timber.d("Migração horaConsiderada almoço principal 2026-06-21 já executada")
            return
        }

        Timber.i("Executando migração 2026-06-21 - Normalização de horaConsiderada...")

        try {
            val resultado = recalcularToleranciasPontosUseCase()

            if (resultado.sucesso) {
                context.migracaoDataStore.edit { preferences ->
                    preferences[MIGRACAO_HORA_CONSIDERADA_ALMOCO_PRINCIPAL_20260621] = true
                }

                Timber.i(
                    "Migração 2026-06-21 concluída: %d dias, %d pontos, %d atualizados",
                    resultado.totalDiasProcessados,
                    resultado.totalPontosProcessados,
                    resultado.totalPontosAtualizados
                )
            } else {
                Timber.e("Migração 2026-06-21 concluída com erros: ${resultado.erros}")
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao executar migração 2026-06-21")
        }
    }

    private suspend fun executarSeedChamadosWhatsapp() {
        val jaExecutada = context.migracaoDataStore.data
            .map { preferences -> preferences[SEED_CHAMADOS_WHATSAPP_20260521] ?: false }
            .first()

        if (jaExecutada) {
            Timber.d("Seed chamados WhatsApp 21/05/2026 já executado")
            return
        }

        Timber.i("Executando seed de chamados do WhatsApp (21/05/2026)...")

        try {
            // val resultado = popularChamadosInicialUseCase()
            //
            // Timber.i(
            //     "Seed chamados concluído: %d inseridos, %d ignorados (já existiam)",
            //     resultado.inseridos,
            //     resultado.ignorados
            // )

            context.migracaoDataStore.edit { preferences ->
                preferences[SEED_CHAMADOS_WHATSAPP_20260521] = true
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao executar seed de chamados")
        }
    }

    /**
     * Copia a configuração global legada do DataStore para uma configuração
     * independente de notificações por emprego no Room.
     */
    private suspend fun executarMigracaoConfiguracoesNotificacaoRoom() {
        val jaExecutada = context.migracaoDataStore.data
            .map { preferences -> preferences[MIGRACAO_CONFIG_NOTIFICACOES_ROOM_202605] ?: false }
            .first()

        if (jaExecutada) {
            Timber.d("Migração de configurações de notificações por emprego já executada")
            return
        }

        Timber.i("Executando migração de configurações de notificações para Room...")

        try {
            val configuracaoLegada = preferenciasRepository.obterConfiguracaoNotificacoesLegada()
            configuracaoNotificacaoEmpregoRepository.garantirParaEmpregosSemConfiguracao(
                configuracaoLegada
            )

            context.migracaoDataStore.edit { preferences ->
                preferences[MIGRACAO_CONFIG_NOTIFICACOES_ROOM_202605] = true
            }
            Timber.i("Migração de configurações de notificações por emprego concluída")
        } catch (e: Exception) {
            Timber.e(e, "Erro ao migrar configurações de notificações para Room")
        }
    }

    /**
     * Migração 2026-06-04 - Recalcula toda a hora considerada com a regra atual.
     *
     * Força uma nova passagem mesmo para instalações que já executaram a migração
     * antiga de tolerância, garantindo persistência correta para retorno de intervalo
     * e consistência histórica dos cálculos baseados em hora considerada.
     */
    private suspend fun executarMigracaoHoraConsiderada20260604() {
        val jaExecutada = context.migracaoDataStore.data
            .map { preferences -> preferences[MIGRACAO_HORA_CONSIDERADA_20260604] ?: false }
            .first()

        if (jaExecutada) {
            Timber.d("Migração 2026-06-04 (hora considerada) já executada")
            return
        }

        Timber.i("Executando migração 2026-06-04 - Recálculo completo de hora considerada...")

        try {
            val resultado = recalcularToleranciasPontosUseCase()

            if (resultado.sucesso) {
                context.migracaoDataStore.edit { preferences ->
                    preferences[MIGRACAO_HORA_CONSIDERADA_20260604] = true
                }

                Timber.i(
                    "Migração 2026-06-04 concluída: %d dias processados, %d pontos processados, %d atualizados",
                    resultado.totalDiasProcessados,
                    resultado.totalPontosProcessados,
                    resultado.totalPontosAtualizados
                )
            } else {
                Timber.e("Migração 2026-06-04 concluída com erros: ${resultado.erros}")
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao executar migração 2026-06-04")
        }
    }

    private suspend fun executarMigracaoApelidoUsuarioRoom() {
        val jaExecutada = context.migracaoDataStore.data
            .map { preferences -> preferences[MIGRACAO_APELIDO_USUARIO_ROOM_20260531] ?: false }
            .first()

        if (jaExecutada) {
            Timber.d("Migração de apelido de usuário para Room já executada")
            return
        }

        Timber.i("Executando migração de apelido de usuário para Room...")

        try {
            val apelidoLegado = preferenciasRepository.obterApelidoUsuario()
            if (!apelidoLegado.isNullOrBlank()) {
                val usuario = usuarioDao.buscarPrimeiro()
                if (usuario != null) {
                    usuarioDao.atualizarApelido(usuario.id, apelidoLegado)
                    Timber.i("Apelido '$apelidoLegado' migrado para o usuário '${usuario.email}'")
                }
            }

            context.migracaoDataStore.edit { preferences ->
                preferences[MIGRACAO_APELIDO_USUARIO_ROOM_20260531] = true
            }
            Timber.i("Migração de apelido de usuário para Room concluída")
        } catch (e: Exception) {
            Timber.e(e, "Erro ao migrar apelido de usuário para Room")
        }
    }

    /**
     * Força a reexecução de uma migração específica.
     * Útil para debug ou correções manuais.
     */
    suspend fun resetarMigracao(chave: String) {
        val preferencesKey = when (chave) {
            "v7.1_tolerancia_intervalo" -> MIGRACAO_V7_1_TOLERANCIA_INTERVALO
            "seed_chamados_whatsapp_20260521" -> SEED_CHAMADOS_WHATSAPP_20260521
            "config_notificacoes_room_202605" -> MIGRACAO_CONFIG_NOTIFICACOES_ROOM_202605
            "apelido_usuario_room_20260531" -> MIGRACAO_APELIDO_USUARIO_ROOM_20260531
            "hora_considerada_20260604" -> MIGRACAO_HORA_CONSIDERADA_20260604
            "hora_considerada_almoco_principal_20260621" ->
                MIGRACAO_HORA_CONSIDERADA_ALMOCO_PRINCIPAL_20260621
            else -> {
                Timber.w("Chave de migração desconhecida: $chave")
                return
            }
        }

        context.migracaoDataStore.edit { preferences ->
            preferences[preferencesKey] = false
        }
        Timber.i("Migração $chave resetada")
    }
}
