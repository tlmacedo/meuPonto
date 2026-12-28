// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/sobre/HistoricoAlteracoesData.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.screen.settings.sobre.HistoricoAlteracoesData.versoes


/**
 * Uma nota de uma versão no Histórico de alterações.
 *
 * @param guiaRecursoId quando informado, a nota vira um item clicável que abre direto o
 *   [GuiaRecurso] correspondente (por [GuiaRecurso.id]) em vez de só texto — usar quando a
 *   funcionalidade descrita tiver um guia visual disponível.
 */
data class NotaVersao(
    @StringRes val texto: Int,
    val guiaRecursoId: String? = null
)

/**
 * Uma versão publicada do app e suas notas de lançamento.
 */
data class VersaoHistorico(
    val versionName: String,
    val data: String,
    val notas: List<NotaVersao>
)

/**
 * Fonte de dados do histórico de alterações exibido em [HistoricoAlteracoesScreen].
 *
 * Lista mantida manualmente: a cada nova versão publicada, adicione uma nova entrada no topo
 * de [versoes] com as notas reais daquela versão (o texto de cada nota vai em
 * `res/values/strings_historico_alteracoes.xml`). As notas são curadas a partir do `git log`
 * de cada release (só itens relevantes para o usuário final — não é um espelho de commits),
 * não geradas automaticamente. Se a funcionalidade tiver um guia em [GuiaRecursosData], marque
 * a nota com o [NotaVersao.guiaRecursoId] correspondente.
 */
object HistoricoAlteracoesData {
    val versoes: List<VersaoHistorico> = listOf(
        VersaoHistorico(
            versionName = "1.2.40",
            data = "15/11/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_40_01
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_02
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_03
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_04
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_05
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_06
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_07
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_08
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_09,
                    guiaRecursoId = "wearos_registro_ponto"
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_10
                ),
                NotaVersao(
                    R.string.config_nota_1_2_40_11
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.38",
            data = "11/10/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_38_01
                ),
                NotaVersao(
                    R.string.config_nota_1_2_38_02
                ),
                NotaVersao(
                    R.string.config_nota_1_2_38_03
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.35",
            data = "25/08/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_35_01
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.34",
            data = "23/08/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_34_01
                ),
                NotaVersao(R.string.config_nota_1_2_34_02)
            )
        ),
        VersaoHistorico(
            versionName = "1.2.33",
            data = "23/08/2026",
            notas = listOf(
                NotaVersao(
                    texto = R.string.config_nota_1_2_33_01,
                    guiaRecursoId = "widget_registro_rapido"
                ),
                NotaVersao(
                    texto = R.string.config_nota_1_2_33_02,
                    guiaRecursoId = "wearos_registro_ponto"
                ),
                NotaVersao(
                    R.string.config_nota_1_2_33_03
                ),
                NotaVersao(
                    R.string.config_nota_1_2_33_04
                ),
                NotaVersao(R.string.config_nota_1_2_33_05)
            )
        ),
        VersaoHistorico(
            versionName = "1.2.32",
            data = "18/08/2026",
            notas = listOf(
                NotaVersao(R.string.config_nota_1_2_32_01),
                NotaVersao(
                    R.string.config_nota_1_2_32_02
                ),
                NotaVersao(R.string.config_nota_1_2_32_03),
                NotaVersao(
                    R.string.config_nota_1_2_32_04
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.31",
            data = "17/08/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_31_01
                ),
                NotaVersao(
                    R.string.config_nota_1_2_31_02
                ),
                NotaVersao(
                    R.string.config_nota_1_2_31_03
                ),
                NotaVersao(R.string.config_nota_1_2_31_04)
            )
        ),
        VersaoHistorico(
            versionName = "1.2.30",
            data = "12/08/2026",
            notas = listOf(
                NotaVersao(
                    texto = R.string.config_nota_1_2_30_01,
                    guiaRecursoId = "aparencia_turnos"
                ),
                NotaVersao(
                    R.string.config_nota_1_2_30_02
                ),
                NotaVersao(R.string.config_nota_1_2_30_03),
                NotaVersao(
                    R.string.config_nota_1_2_30_04
                ),
                NotaVersao(
                    R.string.config_nota_1_2_30_05
                ),
                NotaVersao(
                    R.string.config_nota_1_2_30_06
                ),
                NotaVersao(R.string.config_nota_1_2_30_07)
            )
        ),
        VersaoHistorico(
            versionName = "1.2.29",
            data = "26/07/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_29_01
                ),
                NotaVersao(
                    R.string.config_nota_1_2_29_02
                ),
                NotaVersao(
                    R.string.config_nota_1_2_29_03
                ),
                NotaVersao(R.string.config_nota_1_2_29_04),
                NotaVersao(R.string.config_nota_1_2_29_05),
                NotaVersao(R.string.config_nota_1_2_29_06)
            )
        ),
        VersaoHistorico(
            versionName = "1.2.28",
            data = "22/07/2026",
            notas = listOf(
                NotaVersao(R.string.config_nota_1_2_28_01),
                NotaVersao(
                    R.string.config_nota_1_2_28_02
                ),
                NotaVersao(
                    R.string.config_nota_1_2_28_03
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.27",
            data = "21/07/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_27_01
                ),
                NotaVersao(
                    R.string.config_nota_1_2_27_02
                ),
                NotaVersao(R.string.config_nota_1_2_27_03),
                NotaVersao(R.string.config_nota_1_2_27_04),
                NotaVersao(R.string.config_nota_1_2_27_05)
            )
        ),
        VersaoHistorico(
            versionName = "1.2.26",
            data = "19/07/2026",
            notas = listOf(
                NotaVersao(
                    R.string.config_nota_1_2_26_01
                ),
                NotaVersao(R.string.config_nota_1_2_26_02)
            )
        )
    )
}
