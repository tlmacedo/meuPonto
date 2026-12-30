package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.StatusDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.dia.ClassificacaoDia
import br.com.tlmacedo.meuponto.domain.model.dia.TextoSituacaoDia
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

/**
 * Fidelidade dos textos da situação do dia (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`). Uma asserção
 * por literal listado (48); o comentário de cada uma diz o arquivo e a linha de origem.
 *
 * As frases do `ResumoDia` são geradas pelo próprio modelo, para conferir também a ligação da chave no ponto
 * de chamada (qual situação do dia leva a qual frase).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosSituacaoDiaFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosSituacaoDia, TabelaTiposAusencia))

    private fun frase(texto: TextoDominio): String = textos.de(texto)
    private fun frases(resumo: ResumoDia): List<String> = resumo.listaInconsistencias.map { context.getString(it.rotuloRes()) }

    /** Dia passado e fixo: `isHoje` e `isFuturo` ficam falsos, como pedem as regras de inconsistência. */
    private val data: LocalDate = LocalDate.of(2024, 6, 10)
    private fun hora(h: Int): LocalTime = LocalTime.of(h, 0)
    private fun resumo(tipo: TipoAusencia? = null, jornada: Int = 480, entrada: LocalTime? = null) =
        ResumoDia(data = data, entrada = entrada, jornadaPrevistaMinutos = jornada, tipoAusencia = tipo)

    @Test
    fun `rotulos de StatusDia`() {
        // StatusDia.kt:21–45
        assertEquals("Completo", context.getString(StatusDia.COMPLETO.rotuloRes()))
        assertEquals("Em andamento", context.getString(StatusDia.EM_ANDAMENTO.rotuloRes()))
        assertEquals("Completo sem intervalo", context.getString(StatusDia.COMPLETO_SEM_INTERVALO.rotuloRes()))
        assertEquals("Incompleto", context.getString(StatusDia.INCOMPLETO.rotuloRes()))
        assertEquals("Sequência inválida", context.getString(StatusDia.SEQUENCIA_INVALIDA.rotuloRes()))
        assertEquals("Excesso de pontos", context.getString(StatusDia.EXCESSO_PONTOS.rotuloRes()))
        assertEquals("Intervalo insuficiente", context.getString(StatusDia.INTERVALO_INSUFICIENTE.rotuloRes()))
        assertEquals("Jornada excedida", context.getString(StatusDia.JORNADA_EXCEDIDA.rotuloRes()))
        assertEquals("Sem registro", context.getString(StatusDia.SEM_REGISTRO.rotuloRes()))
        assertEquals(9, StatusDia.entries.size)
    }

    @Test
    fun `rotulos de StatusDiaResumo`() {
        // StatusDiaResumo.kt:4–19
        assertEquals("Completo", context.getString(StatusDiaResumo.COMPLETO.rotuloRes()))
        assertEquals("Incompleto", context.getString(StatusDiaResumo.INCOMPLETO.rotuloRes()))
        assertEquals("Em andamento", context.getString(StatusDiaResumo.EM_ANDAMENTO.rotuloRes()))
        assertEquals("Futuro", context.getString(StatusDiaResumo.FUTURO.rotuloRes()))
        assertEquals("Sem registro", context.getString(StatusDiaResumo.SEM_REGISTRO.rotuloRes()))
        assertEquals("Com informações", context.getString(StatusDiaResumo.COM_INFORMACOES.rotuloRes()))
        assertEquals("Pendente justificativa", context.getString(StatusDiaResumo.PENDENTE_JUSTIFICATIVA.rotuloRes()))
        assertEquals("Bloqueado", context.getString(StatusDiaResumo.BLOQUEADO.rotuloRes()))
        assertEquals("Descanso", context.getString(StatusDiaResumo.DESCANSO.rotuloRes()))
        assertEquals("Descanso trabalhado", context.getString(StatusDiaResumo.DESCANSO_TRABALHADO.rotuloRes()))
        assertEquals("Folga", context.getString(StatusDiaResumo.FOLGA.rotuloRes()))
        assertEquals("Abonado", context.getString(StatusDiaResumo.ABONADO.rotuloRes()))
        assertEquals("Falta", context.getString(StatusDiaResumo.FALTA.rotuloRes()))
        assertEquals("Saldo positivo", context.getString(StatusDiaResumo.POSITIVO.rotuloRes()))
        assertEquals("Débito de horas", context.getString(StatusDiaResumo.NEGATIVO.rotuloRes()))
        assertEquals("Neutro", context.getString(StatusDiaResumo.NEUTRO.rotuloRes()))
        assertEquals(16, StatusDiaResumo.entries.size)
    }

    @Test
    fun `rotulos de ClassificacaoDia`() {
        // ClassificacaoDia.kt:7–10
        assertEquals("Dia normal", context.getString(ClassificacaoDia.NORMAL.rotuloRes()))
        assertEquals("Folga", context.getString(ClassificacaoDia.FOLGA.rotuloRes()))
        assertEquals("Descanso", context.getString(ClassificacaoDia.DESCANSO.rotuloRes()))
        assertEquals("Ausência", context.getString(ClassificacaoDia.AUSENCIA.rotuloRes()))
        assertEquals(4, ClassificacaoDia.entries.size)
    }

    @Test
    fun `tipo do dia e titulo do resumo`() {
        // ResumoDia.kt:124 (descricaoTipoDia)
        assertEquals("Dia normal", frase(resumo().descricaoTipoDia))
        // ResumoDia.kt:226 (tituloResumo)
        assertEquals("Dia normal", frase(resumo().tituloResumo))
    }

    @Test
    fun `rotulo da ausencia sai igual ao que o tipo traz`() {
        // Sem literal próprio: o argumento é o texto do próprio tipo (PR 15). A frase é a do tipo, sem nada a mais.
        val esperado = mapOf(
            TipoAusencia.Ferias to "Férias",
            TipoAusencia.Abono to "Abono",
            TipoAusencia.Treinamento to "Treinamento",
            TipoAusencia.Feriado.Oficial to "Feriado",
        )
        esperado.forEach { (tipo, rotulo) ->
            assertEquals(rotulo, frase(resumo(tipo).descricaoTipoDia))
            assertEquals(rotulo, frase(resumo(tipo).tituloResumo))
        }
        // Tipos sem subtítulo próprio caem no rótulo do tipo, como antes.
        assertEquals("Abono", frase(resumo(TipoAusencia.Abono).subtituloResumo))
        assertEquals("Treinamento", frase(resumo(TipoAusencia.Treinamento).subtituloResumo))
        // O símbolo de formato dentro do rótulo não é interpretado.
        assertEquals("100% abonado", frase(TextoDominio(TextoSituacaoDia.ROTULO_DA_AUSENCIA, listOf("100% abonado"))))
    }

    @Test
    fun `subtitulo do resumo`() {
        // ResumoDia.kt:234
        assertEquals("Folga semanal", frase(resumo(jornada = 0).subtituloResumo))
        // ResumoDia.kt:235
        assertEquals("Nenhum ponto registrado", frase(resumo().subtituloResumo))
        // ResumoDia.kt:238
        assertEquals("Jornada registrada", frase(resumo(entrada = hora(8)).subtituloResumo))
        // ResumoDia.kt:239
        assertEquals("Folga semanal", frase(resumo(TipoAusencia.Folga).subtituloResumo))
        // ResumoDia.kt:240
        assertEquals("Período de férias", frase(resumo(TipoAusencia.Ferias).subtituloResumo))
        // ResumoDia.kt:241
        assertEquals("Feriado", frase(resumo(TipoAusencia.Feriado.Oficial).subtituloResumo))
        // ResumoDia.kt:242
        assertEquals("Ausência por atestado médico", frase(resumo(TipoAusencia.Atestado).subtituloResumo))
        // ResumoDia.kt:243
        assertEquals("Ausência parcial por declaração", frase(resumo(TipoAusencia.Declaracao).subtituloResumo))
        // ResumoDia.kt:244
        assertEquals("Day off abonado", frase(resumo(TipoAusencia.DayOff).subtituloResumo))
        // ResumoDia.kt:245
        assertEquals("Compensação com banco de horas", frase(resumo(TipoAusencia.CompensacaoBanco).subtituloResumo))
        // ResumoDia.kt:246
        assertEquals("Falta justificada", frase(resumo(TipoAusencia.Falta.Justificada).subtituloResumo))
        // ResumoDia.kt:247
        assertEquals("Falta injustificada", frase(resumo(TipoAusencia.Falta.Injustificada).subtituloResumo))
    }

    @Test
    fun `inconsistencias de batida`() {
        // ResumoDia.kt:323
        assertEquals(
            listOf("Registro de entrada ausente."),
            frases(ResumoDia(data = data, saida = hora(17)))
        )
        // ResumoDia.kt:327 e 335
        assertEquals(
            listOf("Retorno do intervalo ausente.", "Saída ausente."),
            frases(ResumoDia(data = data, entrada = hora(8), saidaAlmoco = hora(12)))
        )
        // ResumoDia.kt:331
        assertEquals(
            listOf("Saída para intervalo ausente."),
            frases(ResumoDia(data = data, entrada = hora(8), voltaAlmoco = hora(13), saida = hora(17)))
        )
        // ResumoDia.kt:339
        assertEquals(
            listOf("Intervalo com retorno anterior à saída."),
            frases(ResumoDia(data = data, entrada = hora(8), saidaAlmoco = hora(13), voltaAlmoco = hora(12), saida = hora(17)))
        )
    }

    @Test
    fun `a tabela e o rotulo da inconsistencia dao a mesma frase`() {
        TextoSituacaoDia.entries.filter { it != TextoSituacaoDia.ROTULO_DA_AUSENCIA }.forEach { chave ->
            assertEquals(context.getString(chave.rotuloRes()), textos.de(TextoDominio(chave)))
        }
    }
}
