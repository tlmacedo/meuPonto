package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.comparar

import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Linha de comparação: rótulo e os valores da versão anterior e da nova. */
data class ComparacaoLinhaData(
    val label: String,
    val v1: String,
    val v2: String
) {
    /** Diferença derivada dos próprios valores; nenhum dado novo. */
    val alterado: Boolean get() = v1 != v2
}

/** Seção da comparação (título, ícone e linhas). */
internal data class ComparacaoSecaoData(
    val titulo: String,
    val icone: ImageVector,
    val itens: List<ComparacaoLinhaData>
) {
    val diferencas: Int get() = itens.count { it.alterado }
}

/** Monta as duas seções a partir das versões (mesmas linhas de antes). */
internal fun montarSecoesComparacao(resources: Resources, v1: VersaoJornada, v2: VersaoJornada): List<ComparacaoSecaoData> = listOf(
    ComparacaoSecaoData(
        titulo = resources.getString(R.string.config_dados_basicos),
        icone = IconesApp.Documento,
        itens = listOf(
            ComparacaoLinhaData(resources.getString(R.string.config_titulo), v1.titulo, v2.titulo),
            ComparacaoLinhaData(resources.getString(R.string.config_periodo), v1.periodoFormatado, v2.periodoFormatado),
            ComparacaoLinhaData(resources.getString(R.string.config_vigente_2), if (v1.vigente) resources.getString(R.string.config_sim) else resources.getString(R.string.config_nao), if (v2.vigente) resources.getString(R.string.config_sim) else resources.getString(R.string.config_nao))
        )
    ),
    ComparacaoSecaoData(
        titulo = resources.getString(R.string.config_regras_de_jornada),
        icone = IconesApp.HorasExtras,
        itens = listOf(
            ComparacaoLinhaData(resources.getString(R.string.config_jornada_maxima), v1.jornadaMaximaFormatada, v2.jornadaMaximaFormatada),
            ComparacaoLinhaData(resources.getString(R.string.config_interjornada), v1.intervaloInterjornadaFormatado, v2.intervaloInterjornadaFormatado),
            ComparacaoLinhaData(resources.getString(R.string.config_carga_horaria), v1.cargaHorariaDiariaFormatada, v2.cargaHorariaDiariaFormatada)
        )
    )
)

/** Texto de contagem: "3 diferenças", "1 diferença" ou "Sem diferenças". */
internal fun textoDiferencas(resources: Resources, n: Int): String =
    if (n == 0) resources.getString(R.string.config_sem_diferencas)
    else resources.getQuantityString(R.plurals.config_diferencas, formaPlural(n), n)

/** Cartão neutro (mesmo padrão do CartaoDoAno): superfície elevada com borda fina. */
@Composable
internal fun CartaoNeutroComparar(
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
        content = conteudo
    )
}

/** Cabeçalho: "Versão N → Versão M" e, abaixo, o total de diferenças. */
@Composable
internal fun CabecalhoComparacao(v1: VersaoJornada, v2: VersaoJornada, totalDiferencas: Int) {
    CartaoNeutroComparar {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ResumoVersao(versao = v1, modifier = Modifier.weight(1f))
                Icon(
                    imageVector = IconesApp.Avancar,
                    contentDescription = stringResource(R.string.config_para),
                    modifier = Modifier.padding(horizontal = 8.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                ResumoVersao(versao = v2, modifier = Modifier.weight(1f))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = IconesApp.Informacao,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(
                        R.string.config_entre_as_versoes,
                        textoDiferencas(LocalContext.current.resources, totalDiferencas),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ResumoVersao(versao: VersaoJornada, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.config_versao, versao.numeroVersao),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = versao.descricao ?: versao.titulo,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Seção recolhível dentro do cartão: ícone, título, resumo (só fechada) e seta. */
@Composable
internal fun SecaoComparacao(
    secao: ComparacaoSecaoData,
    expandida: Boolean,
    onAlternar: () -> Unit
) {
    val estadoDaSecao = stringResource(if (expandida) R.string.config_expandida else R.string.config_recolhida)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onAlternar)
                .semantics { stateDescription = estadoDaSecao }
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = secao.icone,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = secao.titulo.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!expandida) {
                    Text(
                        text = textoDiferencas(LocalContext.current.resources, secao.diferencas),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (expandida) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        if (expandida) {
            secao.itens.forEach { item ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LinhaComparacao(item)
            }
        }
    }
}

/**
 * Linha de comparação. Diferença marcada por ponto, valor novo em negrito e valor antigo riscado e
 * apagado (sem vermelho/azul). Com fonte grande (>= 1,3x) os valores empilham em coluna.
 */
@Composable
internal fun LinhaComparacao(item: ComparacaoLinhaData) {
    val empilhar = LocalConfiguration.current.fontScale >= 1.3f
    val alterado = item.alterado
    val descricaoAlterado = stringResource(R.string.config_alterado)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                if (alterado) stateDescription = descricaoAlterado
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (alterado) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(acentoSecundario(), CircleShape)
                )
            }
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (empilhar) {
            Column(modifier = Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ValorAntigo(item, alterado)
                if (alterado) {
                    Icon(
                        imageVector = IconesApp.SetaBaixo,
                        contentDescription = stringResource(R.string.config_para),
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
                ValorNovo(item, alterado)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ValorAntigo(item, alterado, Modifier.weight(1f))
                Icon(
                    imageVector = IconesApp.Avancar,
                    contentDescription = stringResource(R.string.config_para),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                ValorNovo(item, alterado, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ValorAntigo(item: ComparacaoLinhaData, alterado: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = item.v1,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        textDecoration = if (alterado) TextDecoration.LineThrough else null,
        color = if (alterado) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun ValorNovo(item: ComparacaoLinhaData, alterado: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = item.v2,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (alterado) FontWeight.Bold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/** Mensagem de erro em cartão neutro com ícone (texto na cor de erro, como a ViewModel entrega). */
@Composable
internal fun CartaoErroComparacao(mensagem: String, modifier: Modifier = Modifier) {
    CartaoNeutroComparar(modifier) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = IconesApp.Erro,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = mensagem,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
