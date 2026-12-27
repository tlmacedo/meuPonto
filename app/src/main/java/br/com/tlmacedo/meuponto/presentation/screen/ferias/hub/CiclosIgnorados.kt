package br.com.tlmacedo.meuponto.presentation.screen.ferias.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import br.com.tlmacedo.meuponto.presentation.components.DivisorDeGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.components.ItemDeGrupo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import java.time.LocalDate

/** Grupo "Ciclos ignorados" do hub: um cartão neutro, como os dos demais ciclos, com uma linha por ciclo. */
@Composable
internal fun GrupoCiclosIgnorados(
    ciclos: List<CicloComSaldo>,
    expandido: Boolean,
    onAlternar: () -> Unit,
    onAbrirCiclo: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    CartaoDeGrupos(modifier = modifier, entreCartoesNeutros = true) {
        GrupoRecolhivel(
            titulo = stringResource(R.string.ferias_ciclos_ignorados),
            icone = IconesApp.Ocultar,
            expandido = expandido,
            onAlternar = onAlternar,
            resumo = pluralStringResource(R.plurals.ferias_ciclos_fora_do_calculo, formaPlural(ciclos.size), ciclos.size),
            resumoQuandoAberto = true
        ) {
            ciclos.forEachIndexed { indice, ciclo ->
                if (indice > 0) DivisorDeGrupo()
                LinhaCicloIgnorado(ciclo = ciclo, onClick = { onAbrirCiclo(ciclo.ciclo.inicioAquisitivo) })
            }
        }
    }
}

/**
 * Linha de um ciclo ignorado: título, números do saldo e prazo. Sem selo nem barra de progresso, porque o grupo
 * já diz que o ciclo está fora do cálculo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinhaCicloIgnorado(ciclo: CicloComSaldo, onClick: () -> Unit) {
    val saldo = ciclo.saldo
    val c = ciclo.ciclo
    val prazo = stringResource(R.string.ferias_concessivo_ate, c.fimConcessivo.format(FORMATO_DATA))
    // Mesma descrição do cartão de ciclo: o TalkBack continua anunciando o estado "Ignorado".
    val descricao = stringResource(
        R.string.ferias_cartao_descricao,
        c.numero,
        c.inicioAquisitivo.format(FORMATO_DATA),
        c.fimAquisitivo.format(FORMATO_DATA),
        stringResource(ciclo.estado.rotulo()),
        saldo.gozados + saldo.marcados,
        saldo.vendidos,
        saldo.restante,
        prazo
    )
    ItemDeGrupo(
        titulo = stringResource(
            R.string.ferias_cartao_titulo,
            c.numero,
            c.inicioAquisitivo.format(FORMATO_DATA),
            c.fimAquisitivo.format(FORMATO_DATA)
        ),
        onClick = onClick,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = descricao },
        abaixo = {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumeroDoSaldo(stringResource(R.string.ferias_gozados), saldo.gozados + saldo.marcados)
                NumeroDoSaldo(stringResource(R.string.ferias_vendidos), saldo.vendidos)
                NumeroDoSaldo(stringResource(R.string.ferias_restante), saldo.restante)
            }
            Text(
                text = prazo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        fim = {
            Icon(
                imageVector = IconesApp.Avancar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}
