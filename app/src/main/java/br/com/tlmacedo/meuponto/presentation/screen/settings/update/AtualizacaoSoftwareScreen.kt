package br.com.tlmacedo.meuponto.presentation.screen.settings.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.startup.AppUpdateViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tela de atualização de software.
 *
 * A checagem manual usa o mesmo fluxo global de update:
 * AppUpdateViewModel -> AppUpdateChecker -> Play Store / Remote Config -> AppUpdateDataStore.
 */
@Composable
fun AtualizacaoSoftwareScreen(
    onNavigateBack: () -> Unit,
    viewModel: AppUpdateViewModel = hiltViewModel()
) {
    val manualUpdateCheck = viewModel.manualUpdateCheck.collectAsStateWithLifecycle().value
    val persistedInfo     = viewModel.persistedUpdateInfo.collectAsStateWithLifecycle().value
    val context           = LocalContext.current

    // Exibe os dados da sessão atual se disponíveis; caso contrário usa o valor
    // persistido no DataStore — garante que o card "Última verificação" nunca fique
    // vazio após o primeiro check, mesmo após reiniciar o app.
    val displayCheck = if (manualUpdateCheck.checkedAtMillis != null) manualUpdateCheck
                       else persistedInfo

    manualUpdateCheck.noUpdateMessage?.let { mensagem ->
        ThemedAlertDialog(
            onDismissRequest = viewModel::limparResultadoBuscaManual,
            title = { Text("Aplicativo atualizado") },
            text = { Text("Você já está usando a versão mais recente.\n\n$mensagem") },
            confirmButton = {
                Button(onClick = viewModel::limparResultadoBuscaManual) {
                    Text("Continuar")
                }
            }
        )
    }

    manualUpdateCheck.errorMessage?.let { mensagem ->
        ThemedAlertDialog(
            onDismissRequest = viewModel::limparResultadoBuscaManual,
            title = { Text("Não foi possível verificar agora") },
            text = { Text("$mensagem\n\nVocê pode tentar novamente ou abrir a Play Store para conferir manualmente.") },
            confirmButton = {
                if (manualUpdateCheck.canOpenPlayStore) {
                    Button(onClick = {
                        abrirPlayStore(context)
                        viewModel.limparResultadoBuscaManual()
                    }) {
                        Text("Abrir Play Store")
                    }
                } else {
                    Button(onClick = viewModel::limparResultadoBuscaManual) {
                        Text("Tentar depois")
                    }
                }
            },
            dismissButton = {
                if (manualUpdateCheck.canOpenPlayStore) {
                    TextButton(onClick = viewModel::limparResultadoBuscaManual) {
                        Text("Fechar")
                    }
                }
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SoftwareVersionHalo(
                modifier = Modifier.align(Alignment.Center)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "Meu Ponto",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Versão ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Build ${BuildConfig.VERSION_CODE}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                UpdateCheckInlineStatus(
                    sourceLabel = displayCheck.sourceLabel,
                    checkedVersionName = displayCheck.checkedVersionName,
                    checkedVersionCode = displayCheck.checkedVersionCode,
                    checkedAtMillis = displayCheck.checkedAtMillis,
                    onOpenUpdate = { abrirPlayStore(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                )

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        if (!manualUpdateCheck.isChecking) {
                            viewModel.buscarAtualizacaoManual()
                        }
                    },
                    enabled = !manualUpdateCheck.isChecking,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                            alpha = 0.72f
                        ),
                        disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                            alpha = 0.82f
                        )
                    )
                ) {
                    if (manualUpdateCheck.isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Text(
                            text = "Procurar atualizações",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun UpdateCheckInlineStatus(
    sourceLabel: String?,
    checkedVersionName: String?,
    checkedVersionCode: Int?,
    checkedAtMillis: Long?,
    onOpenUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (sourceLabel.isNullOrBlank() && checkedVersionCode == null && checkedAtMillis == null) return

    val updateAvailable =
        checkedVersionCode != null && checkedVersionCode > BuildConfig.VERSION_CODE

    val versaoDetectada = if (checkedVersionCode != null) {
        val nome = checkedVersionName?.takeIf { it.isNotBlank() } ?: "versão $checkedVersionCode"
        "$nome (build $checkedVersionCode)"
    } else {
        "não informada"
    }

    val verificadoEm = checkedAtMillis?.let { millis ->
        SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.getDefault()).format(Date(millis))
    } ?: "não informado"

    Surface(
        modifier = modifier.then(
            if (updateAvailable) {
                Modifier.clickable(onClick = onOpenUpdate)
            } else {
                Modifier
            }
        ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Última verificação",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Data: $verificadoEm",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Fonte: ${sourceLabel ?: "não informada"}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Versão detectada: $versaoDetectada",
                style = MaterialTheme.typography.bodySmall
            )

            if (updateAvailable) {
                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onOpenUpdate,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.size(8.dp))

                    Text("Atualizar agora")
                }

                Text(
                    text = "Toque no card ou no botão para abrir a loja.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SoftwareVersionHalo(
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
    val tertiary = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)

    Box(
        modifier = modifier
            .size(320.dp)
            .blur(42.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary, tertiary, surface),
                    radius = size.minDimension * 0.58f
                ),
                radius = size.minDimension * 0.45f,
                center = center
            )
        }
    }
}

private fun abrirPlayStore(context: Context) {
    val packageName = context.packageName.removeSuffix(".debug")

    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=$packageName")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    runCatching {
        context.startActivity(marketIntent)
    }.onFailure {
        context.startActivity(webIntent)
    }
}
