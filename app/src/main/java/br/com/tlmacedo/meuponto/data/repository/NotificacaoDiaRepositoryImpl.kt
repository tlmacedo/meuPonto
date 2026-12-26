package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.notificacoesDiaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "notificacoes_dia_preferences"
)

@Singleton
class NotificacaoDiaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : NotificacaoDiaRepository {

    override fun observar(data: LocalDate): Flow<List<NotificacaoDia>> =
        context.notificacoesDiaDataStore.data.map { prefs ->
            prefs[key(data)]?.let(::decode).orEmpty()
        }

    override suspend fun listar(data: LocalDate): List<NotificacaoDia> =
        context.notificacoesDiaDataStore.data.first()[key(data)]?.let(::decode).orEmpty()

    override suspend fun salvar(data: LocalDate, notificacoes: List<NotificacaoDia>) {
        context.notificacoesDiaDataStore.edit { prefs ->
            prefs[key(data)] = encode(notificacoes)
        }
    }

    override suspend fun limparTudo() {
        context.notificacoesDiaDataStore.edit { it.clear() }
    }

    private fun key(data: LocalDate) = stringPreferencesKey("notificacoes_${data}")

    private fun encode(notificacoes: List<NotificacaoDia>): String =
        notificacoes.joinToString("\n") { notificacao ->
            listOf(
                notificacao.tipo.name,
                notificacao.data.toString(),
                notificacao.horario?.toString().orEmpty(),
                notificacao.status.name,
                encodeField(notificacao.mensagem),
                encodeField(notificacao.motivo.orEmpty()),
                notificacao.tipoMensagem?.name.orEmpty(),
                encodeField(notificacao.titulo),
                notificacao.acoes.joinToString(",") { it.name }
            ).joinToString("|")
        }

    private fun decode(raw: String): List<NotificacaoDia> =
        raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 9)
                runCatching {
                    NotificacaoDia(
                        tipo = TipoNotificacaoDia.valueOf(parts[0]),
                        data = LocalDate.parse(parts[1]),
                        horario = parts[2].takeIf { it.isNotBlank() }?.let(LocalDateTime::parse),
                        status = StatusNotificacaoDia.valueOf(parts[3]),
                        mensagem = decodeField(parts[4]),
                        motivo = parts.getOrNull(5)?.let(::decodeField)?.takeIf { it.isNotBlank() },
                        tipoMensagem = parts.getOrNull(6)
                            ?.takeIf { it.isNotBlank() }
                            ?.let(TipoNotificacaoPonto::valueOf),
                        titulo = parts.getOrNull(7)
                            ?.let(::decodeField)
                            ?.takeIf { it.isNotBlank() }
                            ?: TipoNotificacaoDia.valueOf(parts[0]).titulo,
                        acoes = parts.getOrNull(8)
                            ?.split(",")
                            ?.filter { it.isNotBlank() }
                            ?.mapNotNull { acao ->
                                runCatching { AcaoNotificacao.valueOf(acao) }.getOrNull()
                            }
                            .orEmpty()
                    )
                }.getOrNull()
            }
            .toList()

    private fun encodeField(value: String): String =
        value.replace("%", "%25").replace("|", "%7C").replace("\n", "%0A")

    private fun decodeField(value: String): String =
        value.replace("%0A", "\n").replace("%7C", "|").replace("%25", "%")
}
