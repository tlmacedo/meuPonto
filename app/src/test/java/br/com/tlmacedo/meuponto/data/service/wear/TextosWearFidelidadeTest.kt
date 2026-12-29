package br.com.tlmacedo.meuponto.data.service.wear

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoSemUiUseCase.Motivo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade das mensagens enviadas ao relógio (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava em `WearSyncListenerService` antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosWearFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun mensagem(motivo: Motivo): String = context.getString(motivo.mensagemRelogioRes())

    @Test
    fun `frase do resultado inesperado de registro rapido`() {
        assertEquals(
            "Complete o registro pelo celular",
            context.getString(R.string.wear_bloqueio_complete_pelo_celular)
        )
    }

    @Test
    fun `frase de cada motivo de bloqueio`() {
        assertEquals("Nenhum emprego ativo selecionado no celular", mensagem(Motivo.SEM_EMPREGO_ATIVO))
        assertEquals(
            "Não foi possível obter a localização obrigatória",
            mensagem(Motivo.LOCALIZACAO_OBRIGATORIA_INDISPONIVEL)
        )
        assertEquals(
            "Este dia tem uma inconsistência: complete pelo celular",
            mensagem(Motivo.INCONSISTENCIA_REAL_EXIGE_JUSTIFICATIVA)
        )
        assertEquals(
            "NSR ou foto do comprovante são obrigatórios: complete pelo celular",
            mensagem(Motivo.REGISTRO_RAPIDO_NAO_HABILITADO)
        )
        assertEquals(
            "Já existe um ponto a menos de 5 minutos: complete pelo celular",
            mensagem(Motivo.INTERVALO_MINIMO)
        )
        assertEquals("Não foi possível registrar: complete pelo celular", mensagem(Motivo.RESULTADO_INESPERADO))
    }

    @Test
    fun `todo motivo tem frase propria`() {
        // Motivo novo sem frase não compila (when exaustivo); aqui se barra dois motivos com a mesma frase.
        assertEquals(Motivo.entries.size, Motivo.entries.map { it.mensagemRelogioRes() }.toSet().size)
    }
}
