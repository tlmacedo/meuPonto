// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/sobre/GuiaRecursosData.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.annotation.DrawableRes
import br.com.tlmacedo.meuponto.R

/**
 * Um passo do guia visual: uma captura de tela real do app com uma legenda explicando o que ela mostra.
 */
data class GuiaPasso(
    @DrawableRes val imagem: Int,
    val legenda: String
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
    val titulo: String,
    val descricao: String,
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
            titulo = "Registro rápido pelo widget",
            descricao = "Marque o ponto instantaneamente direto da tela inicial do celular, " +
                    "sem precisar abrir o app.",
            passos = listOf(
                GuiaPasso(
                    imagem = R.drawable.guia_widget_registro_menu,
                    legenda = "Toque e segure uma área vazia da tela inicial do celular e " +
                            "escolha \"Widgets\"."
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_widget_registro_home,
                    legenda = "Adicione o widget \"Registro de ponto\" (1x1) do Meu Ponto — ele " +
                            "fica pronto na tela inicial, ao lado dos seus outros apps."
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_widget_registro_confirmado,
                    legenda = "Um toque no widget já registra o ponto na hora. Se seu emprego " +
                            "exigir foto ou NSR, o app confirma com você na primeira vez antes " +
                            "de continuar."
                )
            )
        ),
        GuiaRecurso(
            id = "wearos_registro_ponto",
            titulo = "Registrar ponto pelo relógio (Wear OS)",
            descricao = "Acompanhe horas trabalhadas, saldo do dia e banco de horas e registre " +
                    "o ponto direto do seu relógio Wear OS.",
            passos = listOf(
                GuiaPasso(
                    imagem = R.drawable.guia_wearos_tela_inicial,
                    legenda = "Abra o Meu Ponto no relógio para ver horas trabalhadas, saldo do " +
                            "dia e banco de horas atualizados em tempo real, com o botão de " +
                            "registro logo abaixo."
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_wearos_registrado,
                    legenda = "Toque no botão para registrar — o relógio mostra o horário do " +
                            "registro e muda o botão para a próxima ação (Entrada vira Saída, " +
                            "e assim por diante)."
                )
            )
        ),
        GuiaRecurso(
            id = "aparencia_turnos",
            titulo = "Aparência dos turnos: linha do tempo ou blocos",
            descricao = "Escolha como os registros de entrada e saída do dia são exibidos na tela inicial.",
            passos = listOf(
                GuiaPasso(
                    imagem = R.drawable.guia_aparencia_caminho,
                    legenda = "Acesse Configurações > Configurações Gerais > Aparência e vá até " +
                            "\"Visualização de turnos\"."
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_aparencia_timeline,
                    legenda = "Com \"Linha do tempo\" selecionada, os turnos aparecem conectados " +
                            "por uma linha contínua na tela inicial."
                ),
                GuiaPasso(
                    imagem = R.drawable.guia_aparencia_blocos,
                    legenda = "Com \"Blocos\" selecionada, cada turno vira um card separado, com " +
                            "entrada acima e saída abaixo."
                )
            )
        )
    )
}
