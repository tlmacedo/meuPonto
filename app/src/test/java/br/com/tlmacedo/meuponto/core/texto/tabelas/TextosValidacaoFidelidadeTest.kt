package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.detalhesTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheDescansoEntreDias
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheDistanciaDoLocal
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheExcedenteNaoContabilizado
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheIntervaloRealizado
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheJornadaExcedida
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheTurnoExcedido
import br.com.tlmacedo.meuponto.domain.usecase.validacao.ValidarEmpregoUseCase.ErroValidacao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos da validação de ponto (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no código antes da migração (copiado de `tools/check_textos.sh --listar`). Uma asserção
 * por literal migrado (33: 29 rótulos de `Inconsistencia` e 4 erros de `ValidarEmpregoUseCase`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosValidacaoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosValidacao))

    @Test
    fun `rotulos de Inconsistencia`() {
        // Inconsistencia.kt:26–148, na ordem das constantes
        val esperados = listOf(
            Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO to "Entrada sem saída em dia passado",
            Inconsistencia.REGISTROS_IMPARES_PASSADO to "Quantidade ímpar de registros em dia passado",
            Inconsistencia.REGISTROS_IMPARES to "Número ímpar de registros no dia",
            Inconsistencia.REGISTRO_NO_FUTURO to "Registro com data/hora no futuro",
            Inconsistencia.SAIDA_SEM_ENTRADA to "Saída registrada sem entrada correspondente",
            Inconsistencia.ENTRADA_DUPLICADA to "Entrada duplicada sem saída intermediária",
            Inconsistencia.SAIDA_DUPLICADA to "Saída duplicada sem entrada intermediária",
            Inconsistencia.ENTRADA_SEM_SAIDA to "Entrada sem saída correspondente",
            Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE to "Intervalo menor que o mínimo configurado",
            Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE to "Intervalo de almoço menor que o mínimo legal",
            Inconsistencia.TURNO_EXCEDIDO_6H to "Turno de trabalho maior que 6 horas",
            Inconsistencia.JORNADA_EXCEDIDA_10H to "Jornada diária acima de 10 horas",
            Inconsistencia.JORNADA_EXCEDIDA to "Jornada diária excedeu o limite permitido",
            Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE to "Descanso entre jornadas menor que 11 horas",
            Inconsistencia.INTERVALO_INTERJORNADA_INSUFICIENTE to "Intervalo entre jornadas menor que 11 horas",
            Inconsistencia.COMPROVANTE_AUSENTE to "Comprovante obrigatório não anexado",
            Inconsistencia.FORA_DO_GEOFENCING to "Registro fora do raio de geofencing",
            Inconsistencia.FORA_AREA_PERMITIDA to "Registro fora da área geográfica permitida",
            Inconsistencia.TRABALHO_EM_DIA_ESPECIAL to "Trabalho em feriado ou dia de descanso",
            Inconsistencia.SALDO_NEGATIVO to "Débito de horas",
            Inconsistencia.JORNADA_REDUZIDA to "Jornada menor que 8 horas",
            Inconsistencia.REGISTRO_EDITADO to "Registro foi editado manualmente",
            Inconsistencia.REGISTRO_RETROATIVO to "Registro inserido retroativamente",
            Inconsistencia.FORA_HORARIO_ESPERADO to "Registro fora do horário esperado de trabalho",
            Inconsistencia.INTERVALO_MUITO_CURTO to "Intervalo de trabalho muito curto",
            Inconsistencia.INTERVALO_MUITO_LONGO to "Intervalo de trabalho muito longo",
            Inconsistencia.REGISTRO_MUITO_ANTIGO to "Registro anterior à data permitida",
            Inconsistencia.LOCALIZACAO_NAO_CAPTURADA to "Localização não foi capturada",
            Inconsistencia.FALTA_SEM_JUSTIFICATIVA to "Dia útil sem registro",
        )
        assertEquals(Inconsistencia.entries, esperados.map { it.first })
        esperados.forEach { (tipo, rotulo) -> assertEquals(rotulo, context.getString(tipo.rotuloRes())) }
    }

    @Test
    fun `erros do nome do emprego`() {
        // ValidarEmpregoUseCase.kt:23
        assertEquals("Nome do emprego é obrigatório", textos.de(ErroValidacao.NomeVazio.texto))
        // ValidarEmpregoUseCase.kt:25
        assertEquals("Nome deve ter pelo menos 2 caracteres", textos.de(ErroValidacao.NomeMuitoCurto.texto))
        // ValidarEmpregoUseCase.kt:28
        assertEquals("Nome deve ter no máximo 100 caracteres", textos.de(ErroValidacao.NomeMuitoLongo.texto))
        // ValidarEmpregoUseCase.kt:31 — "Já existe um emprego com o nome '$nome'"
        assertEquals(
            "Já existe um emprego com o nome 'Padaria D'Ávila 100%'",
            textos.de(ErroValidacao.NomeDuplicado("Padaria D'Ávila 100%").texto)
        )
    }

    /**
     * O detalhe da inconsistência deixou de ser frase pronta: a tela resolve com `detalhesTexto`, que só conhece
     * a tabela das pendências. Os seis detalhes que o domínio produz saem iguais aos de antes (PR 20).
     */
    @Test
    fun `detalhes da inconsistencia resolvidos pela tela`() {
        fun frase(detalhe: TextoDominio?) =
            InconsistenciaDetectada(Inconsistencia.JORNADA_EXCEDIDA_10H, detalhe).detalhesTexto(context)

        assertEquals("Turno de 7h 5min | Máximo: 6h 0min", frase(detalheTurnoExcedido(425, 360)))
        assertEquals("Total: 12h 0min | Máximo: 10h 0min", frase(detalheJornadaExcedida(720, 600)))
        assertEquals(
            "Total: 12h 0min | Máximo: 10h 0min | Excedente não contabilizado no banco de horas: 2h 0min (a pagar em folha)",
            frase(detalheExcedenteNaoContabilizado(detalheJornadaExcedida(720, 600), 120))
        )
        assertEquals("Intervalo de 9h 30min entre dias | Mínimo: 11h 0min", frase(detalheDescansoEntreDias(570, 660)))
        assertEquals("350m do local", frase(detalheDistanciaDoLocal(350)))
        assertEquals("Realizado: 50min | Mínimo: 60min", frase(detalheIntervaloRealizado(50, 60)))
        assertNull(frase(null))
    }
}
