package br.com.tlmacedo.meuponto.core.texto

import br.com.tlmacedo.meuponto.data.update.AppUpdateSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Trava dos textos GRAVADOS que a série do C-88 deixou sem teste próprio (PR 31, sobras): ficam em português
 * fixo, no próprio código, e não podem virar recurso nem mudar um caractere enquanto o plano dos gravados
 * (seção 9.1 do plano) não chegar. Cada linha diz onde o texto é gravado.
 *
 * Lê a fonte, sem compilar nada, como as guardas de [GuardasTextoTest].
 */
class TextoGravadoSobrasTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")

    private fun fonte(arquivo: String): String = File(raiz, arquivo).also {
        assertTrue("fonte não encontrada: ${it.path}", it.isFile)
    }.readText()

    private fun travado(arquivo: String, vararg literais: String) = literais.forEach {
        assertTrue("$arquivo perdeu o texto gravado: $it", fonte(arquivo).contains(it))
    }

    @Test
    fun `observacao gravada do ponto registrado pela cerca continua igual`() {
        // pontos.observacao
        travado(
            "worker/GeofenceWorker.kt",
            "\"Registro automático: Entrada detectada via Geofencing\"",
            "\"Registro automático: Saída detectada via Geofencing\"",
        )
    }

    @Test
    fun `rotulos da origem da verificacao de atualizacao gravados nas preferencias continuam iguais`() {
        // DataStore de atualização (sourceLabel): o valor é literal no enum e quem grava só lê do enum.
        assertEquals(
            mapOf(
                AppUpdateSource.PLAY_STORE to "Play Store",
                AppUpdateSource.REMOTE_CONFIG to "Firebase Remote Config",
                AppUpdateSource.ERROR to "Erro na verificação",
            ),
            AppUpdateSource.entries.associateWith { it.rotuloGravado }
        )
        travado("data/update/AppUpdateChecker.kt", "PLAY_STORE(\"Play Store\")")
        travado(
            "worker/CheckAppUpdateWorker.kt",
            "salvarResultadoVerificacao(sourceLabel = AppUpdateSource.ERROR.rotuloGravado)",
            "val sourceLabel = resultado.source.rotuloGravado",
        )
        travado(
            "presentation/startup/AppUpdateViewModel.kt",
            "val label = resultado.source.rotuloGravado",
            "= source.rotuloGravado",
            "sourceLabel = AppUpdateSource.ERROR.rotuloGravado",
        )
        // Todo sourceLabel desses arquivos sai do enum (direto ou pela variável), nunca de um literal ou recurso.
        val daFonteUnica = setOf("label", "sourceLabel", "AppUpdateSource.ERROR.rotuloGravado", "s.lastCheckSourceLabel")
        listOf("worker/CheckAppUpdateWorker.kt", "presentation/startup/AppUpdateViewModel.kt").forEach { arquivo ->
            val foraDaFonte = Regex("""(?<!val )\bsourceLabel\s*=\s*([\w.("]+)""").findAll(fonte(arquivo))
                .map { it.groupValues[1] }.filterNot { it in daFonteUnica }.toList()
            assertEquals("$arquivo grava rótulo fora de AppUpdateSource", emptyList<String>(), foraDaFonte)
        }
        // Versão sem nome, gravada pelo mesmo DataStore.
        travado("data/local/datastore/update/AppUpdateDataStore.kt", "\"versão \$versionCode\"", "\"versão \$checkedVersionCode\"")
    }

    @Test
    fun `motivo gravado do lembrete sem resumo do dia continua igual`() {
        // Motivo de indisponibilidade da notificação do dia
        travado("receiver/LembreteAlarmReceiver.kt", "\"Não foi possível confirmar a jornada do dia\"")
    }

    @Test
    fun `erros gravados na fila de sincronizacao da nuvem continuam iguais`() {
        // cloud_sync_queue.ultimoErro (mensagem da exceção)
        travado(
            "worker/CloudSyncQueueWorker.kt",
            "IllegalArgumentException(\"Item sem caminho de imagem\")",
            "IllegalStateException(\"Nem todos os provedores sincronizaram a imagem\")",
        )
    }

    @Test
    fun `justificativas automaticas do ajuste de saldo continuam iguais`() {
        // ajustes_saldo.justificativa
        travado(
            "domain/model/AjusteSaldo.kt",
            "justificativa: String = \"Saldo inicial do emprego\"",
            "justificativa = \"Migração: \$origemDescricao\"",
        )
        travado(
            "domain/usecase/ajuste/DefinirSaldoInicialUseCase.kt",
            "\"Saldo inicial do banco de horas no início da vigência\"",
        )
    }

    @Test
    fun `observacao gravada do feriado importado continua igual`() {
        // feriados.observacao
        travado("data/remote/dto/FeriadoNacionalDto.kt", "observacao = \"Importado da Brasil API\"")
    }
}
