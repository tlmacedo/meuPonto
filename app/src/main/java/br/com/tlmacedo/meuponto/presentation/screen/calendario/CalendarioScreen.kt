// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/calendario/CalendarioScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.calendario

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// Stub mínimo: apenas prova a navegação de ponta a ponta.
// O Task 5 substitui inteiramente o corpo deste arquivo pela tela real.
@Composable
fun CalendarioScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier) { paddingValues ->
        Text("Calendário", modifier = Modifier.padding(paddingValues))
    }
}
