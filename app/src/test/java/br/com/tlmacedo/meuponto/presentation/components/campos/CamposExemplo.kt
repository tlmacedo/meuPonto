package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/** Moldura de tema para as capturas: fundo do tema e 16dp de margem, como numa tela real. */
@Composable
internal fun TemaDeCaptura(tema: String, conteudo: @Composable () -> Unit) {
    MeuPontoTheme(temaForcado = tema) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(16.dp)) { conteudo() }
        }
    }
}

/** Formulário de exemplo com toda a família de campos (o mesmo do mockup aprovado). */
@Composable
internal fun FormularioDeExemplo(locale: Locale) {
    val en = FormatoCampos.ehEnUs(locale)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        CampoTexto(
            valor = if (en) "Systems Analyst" else "Analista de Sistemas",
            onValorChange = {},
            rotulo = if (en) "Job title" else "Nome do cargo",
        )
        CampoMoeda(
            centavos = 425000, onCentavosChange = {}, locale = locale,
            rotulo = if (en) "Monthly salary" else "Salário mensal",
            ajuda = if (en) "Type only digits: 4 2 5 0 0 0" else "Digite só os números: 4 2 5 0 0 0",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoHora(LocalTime.of(8, 0), {}, if (en) "Clock in" else "Entrada", Modifier.weight(1f), locale = locale)
            CampoDuracao(492, {}, if (en) "Workday" else "Jornada", Modifier.weight(1f))
        }
        CampoData(
            LocalDate.of(2026, 3, 1), {}, if (en) "Start date" else "Início do cargo", locale = locale,
        )
        CampoPeriodo(
            LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31), { _, _ -> },
            if (en) "Period" else "Período", locale = locale,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoNumero("22", {}, if (en) "Workdays" else "Dias úteis", Modifier.weight(1f), ajuda = "Só números")
            CampoSelecao<String>(
                valorExibido = if (en) "Monthly" else "Mensalista", opcoes = emptyList(),
                rotuloDaOpcao = { it }, onSelecionar = {}, rotulo = if (en) "Type" else "Tipo",
                modifier = Modifier.weight(1f),
            )
        }
        CampoNumero("000123", {}, "NSR", erro = if (en) null else "Informe um NSR válido")
    }
}
