// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasSecoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.corConcluido
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/** Ícone da seção (22dp) + espaço (14dp): os dias começam onde começa o título, como em Configurações. */
private val RECUO_DIA = 52.dp
private val RECUO_DIA_SEM_ICONE = 32.dp

/**
 * Um só cartão neutro com uma seção recolhível por situação (Bloqueados, Pendentes, Em andamento, Informativos).
 * Seções vazias não aparecem. O estado de abertura vem de fora ([secoesAbertas], [diasAbertos]) para sobreviver
 * à recarga (que troca o cartão por "carregando") e à rotação de tela.
 */
@Composable
internal fun PendenciasSecoesCard(
    secoes: List<Pair<SecaoPendencias, List<PendenciaDia>>>,
    secoesAbertas: Set<SecaoPendencias>,
    diasAbertos: Set<LocalDate>,
    onAlternarSecao: (SecaoPendencias) -> Unit,
    onAlternarDia: (LocalDate) -> Unit,
    onDiaClick: (LocalDate) -> Unit,
    onJustificar: (PendenciaDia) -> Unit,
    modifier: Modifier = Modifier
) {
    CartaoNeutro(modifier = modifier) {
        Column(modifier = Modifier.weight(1f)) {
            secoes.forEachIndexed { indice, (secao, dias) ->
                if (indice > 0) DivisorFino()
                SecaoBloco(
                    secao = secao,
                    dias = dias,
                    aberta = secao in secoesAbertas,
                    onAlternar = { onAlternarSecao(secao) },
                    diaAberto = { it in diasAbertos },
                    onAlternarDia = onAlternarDia,
                    onDiaClick = onDiaClick,
                    onJustificar = onJustificar
                )
            }
        }
    }
}

/** Seções abertas ao entrar na tela: só as que pedem ação (Bloqueados e Pendentes). */
internal val SECOES_ABERTAS_INICIAIS: Set<String> = setOf(SecaoPendencias.BLOQUEADOS.name, SecaoPendencias.PENDENTES.name)

/** Alterna [item] no conjunto salvo (nomes/datas em texto, para o `rememberSaveable` guardar sem Saver próprio). */
internal fun Set<String>.alternar(item: String): Set<String> = if (item in this) this - item else this + item

@Composable
private fun SecaoBloco(
    secao: SecaoPendencias,
    dias: List<PendenciaDia>,
    aberta: Boolean,
    onAlternar: () -> Unit,
    diaAberto: (LocalDate) -> Boolean,
    onAlternarDia: (LocalDate) -> Unit,
    onDiaClick: (LocalDate) -> Unit,
    onJustificar: (PendenciaDia) -> Unit
) {
    val muitoGrande = LocalAdaptiveInfo.current.isVeryLargeFont
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onAlternar)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (!muitoGrande) {
                Icon(
                    imageVector = iconeDaSecao(secao),
                    contentDescription = null,
                    tint = corDaSecao(secao),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(14.dp))
            }
            Text(
                text = stringResource(secao.labelRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            ContadorPilula(dias.size.toString())
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (aberta) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = stringResource(
                    if (aberta) R.string.pend_recolher else R.string.pend_expandir,
                    stringResource(secao.labelRes)
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TAMANHO_SETA_PENDENCIAS)
            )
        }

        AnimatedVisibility(
            visible = aberta,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val recuo = if (muitoGrande) RECUO_DIA_SEM_ICONE else RECUO_DIA
            Column(modifier = Modifier.fillMaxWidth()) {
                dias.forEach { dia ->
                    DivisorFino(Modifier.padding(start = recuo))
                    PendenciaLinhaDia(
                        dia = dia,
                        expandido = diaAberto(dia.data),
                        recuo = recuo,
                        onToggleExpand = { onAlternarDia(dia.data) },
                        onDiaClick = { onDiaClick(dia.data) },
                        onJustificar = { onJustificar(dia) }
                    )
                }
            }
        }
    }
}

/** Contador em pílula com contorno fino (neutro: é só informação). */
@Composable
private fun ContadorPilula(texto: String) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun DivisorFino(modifier: Modifier = Modifier) {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        modifier = modifier.fillMaxWidth()
    )
}

private fun iconeDaSecao(secao: SecaoPendencias): ImageVector = when (secao) {
    SecaoPendencias.BLOQUEADOS -> IconesApp.Erro
    SecaoPendencias.PENDENTES -> IconesApp.Alerta
    SecaoPendencias.EM_ANDAMENTO -> IconesApp.Ponto
    SecaoPendencias.INFORMATIVOS -> IconesApp.Informacao
}

/** Cores semânticas da situação; o verde de destaque fica só no botão principal (Escuro 1: Pergaminho/verde-água). */
@Composable
private fun corDaSecao(secao: SecaoPendencias): Color = when (secao) {
    SecaoPendencias.BLOQUEADOS -> MaterialTheme.colorScheme.error
    SecaoPendencias.PENDENTES -> warningColor()
    SecaoPendencias.EM_ANDAMENTO -> acentoSecundario()
    SecaoPendencias.INFORMATIVOS -> corConcluido()
}
