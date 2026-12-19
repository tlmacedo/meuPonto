package br.com.tlmacedo.meuponto.presentation.theme.icones

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Padrão de ícones (C-86): todo ícone do catálogo monta e nenhum desenho se repete (um ícone por conceito). */
class IconesAppTest {

    private val icones: Map<String, ImageVector> = IconesApp::class.java.methods
        .filter { it.parameterCount == 0 && it.returnType == ImageVector::class.java && it.name.startsWith("get") }
        .associate { it.name.removePrefix("get") to it.invoke(IconesApp) as ImageVector }

    @Test
    fun catalogoTemIcones_eTodosMontam() {
        assertTrue("catálogo vazio", icones.size >= 39)
        icones.forEach { (nome, icone) ->
            val caminho = icone.root.firstOrNull() as? VectorPath
            assertTrue("$nome sem desenho", caminho != null && caminho.pathData.isNotEmpty())
            assertEquals("$nome: viewport do Phosphor", 256f, icone.viewportWidth)
        }
    }

    @Test
    fun umIconePorConceito_semDesenhoRepetido() {
        val porDesenho = icones.entries.groupBy { (it.value.root.first() as VectorPath).pathData }
        val repetidos = porDesenho.values.filter { it.size > 1 }.map { grupo -> grupo.map { it.key } }
        assertTrue("o mesmo ícone em conceitos diferentes: $repetidos", repetidos.isEmpty())
    }
}
