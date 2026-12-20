package br.com.tlmacedo.meuponto.presentation.screen.settings.global

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.settings.SettingsSectionCard
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState

@Composable
fun GlobalSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Configurações Globais",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            contentPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            item {
                SettingsSectionCard(
                    title = "Aparência",
                    subtitle = "Tema, cores, densidade visual e preferências de interface.",
                    icon = IconesApp.Noturno,
                    onClick = { },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                SettingsSectionCard(
                    title = "Notificações",
                    subtitle = "Lembretes, alertas de ponto e avisos importantes.",
                    icon = IconesApp.Notificacoes,
                    onClick = { },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                SettingsSectionCard(
                    title = "Backup e dados",
                    subtitle = "Exportação, importação e manutenção local de dados.",
                    icon = IconesApp.Salvar,
                    onClick = { },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                SettingsSectionCard(
                    title = "Privacidade e segurança",
                    subtitle = "Proteção do app, biometria e controle de acesso.",
                    icon = IconesApp.Seguranca,
                    onClick = { },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
