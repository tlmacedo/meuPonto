package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchIndexTest {
    @Test
    fun `normaliza acentos e prioriza titulo antes de palavra chave`() {
        val titleMatch = result(id = "title", title = "Configuração de Jornada")
        val keywordMatch =
            result(id = "keyword", title = "Opções", keywords = listOf("configuracao"))

        val ranked = rankSettingsSearchResults(listOf(keywordMatch, titleMatch), "configuracao")

        assertEquals(listOf("title", "keyword"), ranked.map { it.id })
    }

    @Test
    fun `categoria nao faz todos os irmaos aparecerem`() {
        val auditoria = result(
            id = "audit",
            title = "Auditoria",
            group = "Backups e Dados",
            subtitle = "Logs e rastreio",
        )
        val backup = result(
            id = "backup",
            title = "Backup em Nuvem",
            group = "Backups e Dados",
            keywords = listOf("backup"),
        )

        val ranked = rankSettingsSearchResults(listOf(auditoria, backup), "back")

        assertEquals(listOf("backup"), ranked.map { it.id })
    }

    @Test
    fun `deduplica por id e monta caminho hierarquico`() {
        val first = result(
            id = "cloud",
            title = "Backup em Nuvem",
            group = "Backups e Dados",
            screen = "Gerenciar Dados",
            section = "Backup em Nuvem",
        )
        val duplicate = first.copy(subtitle = "duplicado")

        val ranked = rankSettingsSearchResults(listOf(first, duplicate), "backup")

        assertEquals(1, ranked.size)
        assertEquals(
            "Backups e Dados › Gerenciar Dados › Backup em Nuvem",
            ranked.single().breadcrumb
        )
    }

    @Test
    fun `consulta vazia nao retorna resultados`() {
        assertTrue(rankSettingsSearchResults(listOf(result()), "  ").isEmpty())
        assertFalse(result(title = "Notificações").relevanceScore("notifica") == 0)
    }

    @Test
    fun `busca por valor preenchido pelo usuario encontra o item mesmo sem bater no titulo`() {
        val comLimite = result(
            id = "limite",
            title = "Comentário em Hora Extra",
            value = "20 min"
        )
        val semValor = result(id = "outro", title = "Outra Configuração")

        val ranked = rankSettingsSearchResults(listOf(semValor, comLimite), "20 min")

        assertEquals(listOf("limite"), ranked.map { it.id })
    }

    @Test
    fun `match por titulo tem prioridade sobre match por valor`() {
        val porValor = result(id = "valor", title = "Outra Configuração", value = "extra")
        val porTitulo = result(id = "titulo", title = "Hora Extra")

        val ranked = rankSettingsSearchResults(listOf(porValor, porTitulo), "extra")

        assertEquals(listOf("titulo", "valor"), ranked.map { it.id })
    }

    private fun result(
        id: String = "id",
        title: String = "Resultado",
        subtitle: String = "Descrição",
        group: String = "Categoria",
        screen: String = title,
        section: String? = null,
        keywords: List<String> = emptyList(),
        value: String? = null,
    ) = SettingsSearchResult(
        id = id,
        title = title,
        subtitle = subtitle,
        group = group,
        screen = screen,
        section = section,
        icon = Icons.Outlined.Info,
        keywords = keywords,
        value = value,
        onClick = {},
    )
}
