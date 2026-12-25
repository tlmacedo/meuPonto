package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/* Peças visuais da folha de resolução (cartões neutros, aviso com faixa e campos); sem regra de negócio. */

/** Cartão neutro da folha: fundo `surfaceContainerHigh`, borda fina e forma `large` (sem cor por tipo). */
@Composable
internal fun CartaoFolha(conteudo: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = conteudo,
        )
    }
}

/** Aviso de validação: cartão neutro com faixa lateral e ícone na cor de aviso (nunca verde); o texto fica legível. */
@Composable
internal fun AvisoFolha(texto: String) {
    val corAviso = MaterialTheme.appColors.warning
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(corAviso))
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(IconesApp.Alerta, contentDescription = null, tint = corAviso, modifier = Modifier.size(20.dp))
                Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/** Campo de observação padrão, repetido em várias abas. */
@Composable
internal fun CampoObservacao(valor: String, onValorChange: (String) -> Unit) {
    CampoTexto(
        valor = valor,
        onValorChange = onValorChange,
        rotulo = stringResource(R.string.importar_observacao_3),
        modifier = Modifier.fillMaxWidth(),
        maxLinhas = 3,
    )
}

@Composable
internal fun SeletorTipoAusencia(
    valorAtual: TipoAusencia,
    onSelecionar: (TipoAusencia) -> Unit,
) {
    val tipos = remember {
        listOf(
            TipoAusencia.Declaracao,
            TipoAusencia.Atestado,
            TipoAusencia.Falta.Justificada,
            TipoAusencia.CompensacaoBanco,
        )
    }
    CampoSelecao(
        valorExibido = valorAtual.descricao,
        opcoes = tipos,
        rotuloDaOpcao = { it.descricao },
        onSelecionar = onSelecionar,
        rotulo = stringResource(R.string.importar_tipo_de_ausencia),
        modifier = Modifier.fillMaxWidth(),
    )
}
