package br.com.tlmacedo.meuponto.data.local.database.entity

import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AjusteSalarialEntityTest {

    private val data = LocalDate.of(2026, 3, 1)

    @Test
    fun `mapeamento de ida e volta preserva tipo percentual e observacao`() {
        val ajuste = AjusteSalarial(
            id = 7, historicoCargoId = 3, dataAjuste = data, novoSalario = 5775.0,
            observacao = "Acordo coletivo", tipo = TipoAjusteSalarial.DISSIDIO, percentual = 10.0
        )

        val entity = ajuste.toEntity()
        assertEquals("DISSIDIO", entity.tipo)
        assertEquals(10.0, entity.percentual!!, 0.0)

        assertEquals(ajuste, entity.toDomain())
    }

    @Test
    fun `tipo desconhecido no banco vira ajuste`() {
        val entity = AjusteSalarialEntity(
            id = 1, historicoCargoId = 1, dataAjuste = data, novoSalario = 100.0,
            tipo = "TIPO_DO_FUTURO"
        )
        assertEquals(TipoAjusteSalarial.AJUSTE, entity.toDomain().tipo)
    }

    @Test
    fun `entidade criada sem tipo e ajuste sem percentual`() {
        val entity = AjusteSalarialEntity(
            id = 1, historicoCargoId = 1, dataAjuste = data, novoSalario = 100.0
        )
        assertEquals("AJUSTE", entity.tipo)
        assertNull(entity.toDomain().percentual)
    }
}
