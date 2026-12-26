package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario

/*
 * Peças visuais de "Nova/Editar ausência" no padrão do app (C-80): um cartão por assunto, seções separadas por linha
 * fina, aviso neutro e campos padrão lado a lado. Sem cor de marca nas peças: o verde fica só na barra de salvar/criar.
 */

/** Máximo de dias de uma ausência por quantidade (a ação do ViewModel também limita a 1..365). */
private const val MAXIMO_DIAS = 365

/** Valor GRAVADO do [campo] como o campo padrão o exibe ("antes X"); nulo se não foi alterado. */
@Composable
internal fun AusenciaFormUiState.anterior(campo: CampoAusencia): String? =
    valorAnterior(LocalContext.current.resources, campo, localeDosCampos())

/** Cartão do formulário: um assunto por cartão, no mesmo estilo das seções de Editar emprego. */
@Composable
internal fun CartaoFormulario(modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        // Borda fina: no Escuro 1 o fundo do cartão quase não se distingue do fundo da tela.
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp).animateContentSize(),
            content = conteudo,
        )
    }
}

/** Título de seção dentro do cartão: ícone em `acentoSecundario()` (Pergaminho no Escuro 1) e texto em destaque. */
@Composable
internal fun TituloDeSecao(icone: ImageVector, texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.semantics { heading() },
    ) {
        Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
        Text(text = texto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

/** Linha fina que separa as seções de um mesmo cartão. */
@Composable
internal fun DivisorDeSecao() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Aviso informativo neutro (ícone + texto), no lugar dos cartões coloridos de impacto e de explicação. */
@Composable
internal fun AvisoNeutro(
    icone: ImageVector,
    texto: String,
    titulo: String? = null,
    descricaoAcessivel: String? = null,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.semantics(mergeDescendants = true) { descricaoAcessivel?.let { contentDescription = it } },
    ) {
        Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
        Column {
            if (titulo != null) {
                Text(text = titulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Linha de resumo "rótulo ... valor" (total de dias, intervalo e abono). O valor fica em destaque. */
@Composable
internal fun LinhaDeResumo(rotulo: String, valor: String, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = rotulo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(text = valor, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

/**
 * Dois campos padrão um embaixo do outro, cada um na largura toda. Lado a lado não cabe: a 360dp meia largura deixa
 * ~65dp para o valor e a data "01/12/2026" quebra no meio (visto nas capturas); com fonte grande é pior.
 */
@Composable
internal fun CamposEmpilhados(
    primeiro: @Composable (Modifier) -> Unit,
    segundo: @Composable (Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        primeiro(Modifier.fillMaxWidth())
        segundo(Modifier.fillMaxWidth())
    }
}

/**
 * Quantidade de dias (1 a 365) no campo numérico padrão. O texto digitado fica local: assim dá para apagar tudo e
 * redigitar (o valor do estado nunca fica vazio, então não pode ser a fonte do texto). Só valores de 1 a 365 chegam
 * ao ViewModel; acima de 365 o campo volta para 365; vazio ou 0 mostram o erro e não alteram a ausência.
 */
@Composable
internal fun CampoQuantidadeDias(
    quantidade: Int,
    onQuantidadeChange: (Int) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    valorAnterior: String? = null,
) {
    var texto by remember { mutableStateOf(quantidade.toString()) }
    // Mudança vinda de fora (trocar de modo, descartar): o texto acompanha; o que o usuário digita não é sobrescrito.
    LaunchedEffect(quantidade) {
        if (texto.toIntOrNull() != quantidade) texto = quantidade.toString()
    }
    val dias = texto.toIntOrNull()
    CampoNumero(
        valor = texto,
        onValorChange = { novo ->
            val n = novo.toIntOrNull()
            when {
                n == null || n == 0 -> texto = novo
                n > MAXIMO_DIAS -> {
                    texto = MAXIMO_DIAS.toString()
                    onQuantidadeChange(MAXIMO_DIAS)
                }
                else -> {
                    texto = n.toString()
                    onQuantidadeChange(n)
                }
            }
        },
        rotulo = rotulo,
        maxDigitos = 3,
        ajuda = stringResource(R.string.ausencia_dias_intervalo, MAXIMO_DIAS),
        erro = if (dias == null || dias < 1) stringResource(R.string.ausencia_informe_dias, MAXIMO_DIAS) else null,
        valorAnterior = valorAnterior,
        modifier = modifier,
    )
}
