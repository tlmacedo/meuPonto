// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/theme/AppVisualStyle.kt
package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.luminance

/**
 * O "visual" do app: a linguagem de componentes (tipografia, formas, motivos)
 * usada nas telas — independente do [AppTheme], que só resolve claro/escuro/cores.
 * Um usuário pode estar no tema Escuro com o visual Material 3 Moderno, ou no
 * tema Claro com o visual Painel de Embarque, por exemplo.
 */
enum class AppVisualStyle(
    val key: String,
    val titulo: String,
    val subtitulo: String
) {
    MATERIAL3(
        key = "material3",
        titulo = "Material 3 Moderno",
        subtitulo = "Padrão do MeuPonto: hierarquia clara, tipografia do sistema, sem tema visual"
    ),

    PAINEL_AEROPORTO(
        key = "painel_aeroporto",
        titulo = "Painel de Embarque",
        subtitulo = "Inspirado em painéis de partidas: dígitos mecânicos, âmbar sobre grafite"
    ),

    EXTRATO_BANCARIO(
        key = "extrato_bancario",
        titulo = "Extrato Bancário",
        subtitulo = "Cada batida é um lançamento — reforça o 'banco de horas' com visual de recibo"
    ),

    CARTEIRA_TRABALHO(
        key = "carteira_trabalho",
        titulo = "Carteira de Trabalho",
        subtitulo = "Registro oficial e permanente, como uma página carimbada da CTPS"
    );

    companion object {
        val todos get() = entries

        fun fromKey(key: String?): AppVisualStyle =
            entries.firstOrNull { it.key == key } ?: MATERIAL3
    }
}

val LocalVisualStyle = compositionLocalOf { AppVisualStyle.MATERIAL3 }

/**
 * Os visuais Extrato Bancário e Carteira de Trabalho adaptam claro/escuro
 * (ao contrário do Painel de Embarque, sempre escuro). Usa a luminosidade do
 * fundo do tema ativo para decidir qual conjunto de tokens usar — mesmo
 * critério já usado em [br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard].
 */
val isDarkSurface: Boolean
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background.luminance() < 0.35f
