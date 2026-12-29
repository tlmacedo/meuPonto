package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.fraseDaFalha
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ConciliacaoMapperTest {
    private fun entidade(categoria: String = "DIURNA", tipo: String = "PAGO", minutos: Int = 10) = ConciliacaoMovimentoEntity(
        id = 1, empregoId = 1, dataReferencia = LocalDate.of(2026, 10, 15), categoria = categoria, tipo = tipo,
        minutos = minutos, chaveIdempotencia = "k", extratoEventoId = null, competencia = null, justificativa = "j",
        ajusteSaldoId = null, criadoEm = LocalDateTime.of(2026, 10, 15, 8, 0), revertidoEm = null
    )

    @Test fun enums_conhecidos_sao_convertidos() {
        val m = entidade().toDomainOrNull()
        assertNotNull(m)
        assertEquals(CategoriaHora.DIURNA, m!!.categoria)
        assertEquals(TipoMovimentoConciliacao.PAGO, m.tipo)
    }

    @Test fun categoria_desconhecida_devolve_nulo_sem_lancar() {
        assertNull(entidade(categoria = "FUTURA").toDomainOrNull())
    }

    @Test fun tipo_desconhecido_devolve_nulo_sem_lancar() {
        assertNull(entidade(tipo = "NOVO_TIPO").toDomainOrNull())
    }

    @Test fun linha_corrompida_com_minutos_nao_positivos_conta_como_desconhecida() {
        assertNull(entidade(minutos = 0).toDomainOrNull())
        assertNull(entidade(minutos = -5).toDomainOrNull())
        org.junit.Assert.assertThrows(MovimentoConciliacaoDesconhecidoException::class.java) {
            entidade(minutos = 0).toDomainEstrito()
        }
    }

    @Test fun tolerancia_revertida_fora_da_categoria_tolerancia_conta_como_desconhecida() {
        assertNull(entidade(categoria = "DIURNA", tipo = "TOLERANCIA_REVERTIDA").toDomainOrNull())
        assertNotNull(entidade(categoria = "TOLERANCIA", tipo = "TOLERANCIA_REVERTIDA").toDomainOrNull())
    }

    @Test fun lista_pula_movimento_desconhecido() {
        val lista = listOf(entidade(), entidade(tipo = "NOVO_TIPO"), entidade(categoria = "NOTURNA"))
        assertEquals(2, lista.toDomainSeguro().size)
    }

    @Test fun estrito_converte_enums_conhecidos() {
        assertEquals(CategoriaHora.DIURNA, entidade().toDomainEstrito().categoria)
    }

    @Test fun estrito_lanca_excecao_em_pt_br_para_enum_desconhecido() {
        val ex = org.junit.Assert.assertThrows(MovimentoConciliacaoDesconhecidoException::class.java) {
            entidade(tipo = "NOVO_TIPO").toDomainEstrito()
        }
        assertEquals(true, ex.comoFalha().fraseDaFalha()!!.contains("versão mais nova do app"))
        org.junit.Assert.assertThrows(MovimentoConciliacaoDesconhecidoException::class.java) {
            listOf(entidade(), entidade(categoria = "FUTURA")).toDomainEstrito()
        }
    }
}
