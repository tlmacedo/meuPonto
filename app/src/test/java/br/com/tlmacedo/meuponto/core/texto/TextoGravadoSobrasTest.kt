package br.com.tlmacedo.meuponto.core.texto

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
        // DataStore de atualização (sourceLabel)
        travado(
            "worker/CheckAppUpdateWorker.kt",
            "sourceLabel = \"Erro na verificação\"",
            "\"PLAY_STORE\"    -> \"Play Store\"",
            "\"REMOTE_CONFIG\" -> \"Firebase Remote Config\"",
        )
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
