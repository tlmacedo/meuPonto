// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/sobre/GuiaRecursosData.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R

/**
 * Um passo do guia visual: uma captura de tela real do app com uma legenda explicando o que ela mostra.
 */
data class GuiaPasso(
    @DrawableRes val imagem: Int,
    @StringRes val legenda: Int
)

/**
 * Um recurso do app explicado passo a passo com capturas de tela reais.
 *
 * @param id identificador estável usado para abrir este guia diretamente por deep-link
 *   (ex.: a partir de uma nota do Histórico de alterações) — não reaproveitar/alterar um id
 *   já publicado, senão links antigos deixam de apontar para o guia certo.
 */
data class GuiaRecurso(
    val id: String,
    @StringRes val titulo: Int,
    @StringRes val descricao: Int,
    val passos: List<GuiaPasso>
)

/**
 * Fonte de dados do Guia de Recursos exibido em [GuiaRecursosScreen].
 *
 * Cada [GuiaRecurso] é mantido manualmente: ao adicionar um novo guia, capture telas reais
 * do app (não mockups) e adicione-as em res/drawable-nodpi seguindo o padrão de nome
 * guia_<recurso>_<estado>.png — e **oculte/mascare a logo do emprego** que aparecer no canto
 * superior esquerdo da TopBar antes de adicionar a imagem (é a logo do emprego de
 * desenvolvimento, não deve vazar em material de ajuda).
 */
object GuiaRecursosData {
    val recursos: List<GuiaRecurso> = listOf(
        GuiaRecurso(
            id = "widget_registro_rapido",
            titulo = R.string.config_guia_widget_titulo,
            descricao = R.string.config_guia_widget_descricao,
            passos = listOf(
                GuiaPasso(
                    imagem = R.drawable.guia_widget_registro_menu,
                    legenda = R.string.config_guia_widget_passo_1
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_widget_registro_home,
                    legenda = R.string.config_guia_widget_passo_2
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_widget_registro_confirmado,
                    legenda = R.string.config_guia_widget_passo_3
                )
            )
        ),
        GuiaRecurso(
            id = "wearos_registro_ponto",
            titulo = R.string.config_guia_relogio_titulo,
            descricao = R.string.config_guia_relogio_descricao,
            passos = listOf(
                GuiaPasso(
                    imagem = R.drawable.guia_wearos_tela_inicial,
                    legenda = R.string.config_guia_relogio_passo_1
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_wearos_registrado,
                    legenda = R.string.config_guia_relogio_passo_2
                )
            )
        ),
        GuiaRecurso(
            id = "aparencia_turnos",
            titulo = R.string.config_guia_aparencia_titulo,
            descricao = R.string.config_guia_aparencia_descricao,
            passos = listOf(
                GuiaPasso(
                    imagem = R.drawable.guia_aparencia_caminho,
                    legenda = R.string.config_guia_aparencia_passo_1
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_aparencia_timeline,
                    legenda = R.string.config_guia_aparencia_passo_2
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_aparencia_blocos,
                    legenda = R.string.config_guia_aparencia_passo_3
                )
            )
        )
    )
}
