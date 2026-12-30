package br.com.tlmacedo.meuponto.domain.usecase.ponto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Trava dos textos GRAVADOS dos casos de uso de ponto (C-88, PR 17): ficam em português fixo, no próprio
 * código, e não podem virar recurso nem mudar um caractere enquanto o plano dos gravados não chegar.
 *
 * - "Lembretes bloqueados: …": [ResumoDiaCompleto.motivoBloqueioNotificacaoJornada] vai para o campo `motivo`
 *   da lista de notificações do dia (`NotificacaoDiaRepositoryImpl`, DataStore, uma chave por data, sem
 *   limpeza), junto dos outros motivos que o orquestrador e o receiver gravam em português.
 * - Motivos de auditoria (`audit_logs.motivo`) e o motivo da volta da foto para a lixeira.
 *
 * Lê a fonte, sem compilar nada, como as guardas de `GuardasTextoTest`.
 */
class TextoGravadoPontoTest {

    private val pasta = File("src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto")

    private fun fonte(arquivo: String): String = File(pasta, arquivo).also {
        assertTrue("fonte não encontrada: ${it.path}", it.isFile)
    }.readText()

    @Test
    fun `as doze frases de lembretes bloqueados continuam literais e iguais`() {
        val esperadas = listOf(
            "Lembretes bloqueados: período de férias",
            "Lembretes bloqueados: ausência por atestado",
            "Lembretes bloqueados: day off",
            "Lembretes bloqueados: falta justificada",
            "Lembretes bloqueados: falta injustificada",
            "Lembretes bloqueados: compensação de banco de horas",
            "Lembretes bloqueados: descanso",
            "Lembretes bloqueados: folga",
            "Lembretes bloqueados: feriado sem jornada",
            "Lembretes bloqueados: ausência sem jornada obrigatória",
            "Lembretes bloqueados: dia sem jornada útil",
            "Lembretes bloqueados: carga horária efetiva zerada",
        )
        val naFonte = Regex("\"(Lembretes bloqueados: [^\"]*)\"")
            .findAll(fonte("ObterResumoDiaCompletoUseCase.kt"))
            .map { it.groupValues[1] }
            .toList()

        assertEquals(esperadas, naFonte)
    }

    @Test
    fun `os motivos gravados de apagar de vez e de restaurar continuam literais e iguais`() {
        assertTrue(
            fonte("ExcluirPontoPermanenteUseCase.kt")
                .contains("motivo = \"Exclusão permanente solicitada pelo usuário\",")
        )
        val restaurar = fonte("RestaurarPontoUseCase.kt")
        assertTrue(restaurar.contains("motivo = \"Ponto restaurado da lixeira\","))
        assertTrue(restaurar.contains("imageTrashManager.moveToTrash(it, ponto.id, \"Restauração não concluída\")"))
    }
}
