package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.UnitStepperSlider
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun LocalizacaoTrabalhoScreen(
    onNavigateBack: () -> Unit,
    onConfirmSelection: (Double, Double, Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LocalizacaoTrabalhoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is LocalizacaoTrabalhoEvent.Confirmado -> {
                    onConfirmSelection(evento.latitude, evento.longitude, evento.raio)
                }

                LocalizacaoTrabalhoEvent.Voltar -> onNavigateBack()

                is LocalizacaoTrabalhoEvent.LocalizacaoAtualObtida -> Unit
            }
        }
    }

    val topBarState = rememberEmpregoTopBarState()

    var mostrarDialogoSalvarAntesDeSair by remember { mutableStateOf(false) }

    fun solicitarVoltar() {
        if (uiState.houveMudanca) {
            mostrarDialogoSalvarAntesDeSair = true
        } else {
            viewModel.onAction(LocalizacaoTrabalhoAction.Voltar)
        }
    }

    BackHandler(onBack = ::solicitarVoltar)

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Local de Trabalho",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = ::solicitarVoltar,
                actions = {
                    Button(
                        onClick = { viewModel.onAction(LocalizacaoTrabalhoAction.Confirmar) },
                        enabled = uiState.houveMudanca,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.5f
                            )
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Confirmar")
                    }
                }
            )
        },
        modifier = modifier
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LocalizacaoTrabalhoContent(
                uiState = uiState,
                onAction = viewModel::onAction,
                eventos = viewModel.eventos,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }

    if (mostrarDialogoSalvarAntesDeSair) {
        ThemedAlertDialog(
            onDismissRequest = { mostrarDialogoSalvarAntesDeSair = false },
            title = { Text("Salvar alterações?") },
            text = { Text("Você alterou o local de trabalho ou o raio do geofencing. Deseja salvar antes de sair?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarDialogoSalvarAntesDeSair = false
                        viewModel.onAction(LocalizacaoTrabalhoAction.Confirmar)
                    }
                ) { Text("Salvar") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { mostrarDialogoSalvarAntesDeSair = false }) {
                        Text("Cancelar")
                    }
                    TextButton(
                        onClick = {
                            mostrarDialogoSalvarAntesDeSair = false
                            viewModel.onAction(LocalizacaoTrabalhoAction.Voltar)
                        }
                    ) { Text("Não salvar") }
                }
            }
        )
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun LocalizacaoTrabalhoContent(
    uiState: LocalizacaoTrabalhoUiState,
    onAction: (LocalizacaoTrabalhoAction) -> Unit,
    eventos: SharedFlow<LocalizacaoTrabalhoEvent>,
    modifier: Modifier = Modifier
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            uiState.localizacaoInicial ?: LatLng(-15.793889, -47.882778), // Brasília como fallback
            15f
        )
    }

    val locationPermissions = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    LaunchedEffect(Unit) {
        eventos.collectLatest { evento ->
            if (evento is LocalizacaoTrabalhoEvent.LocalizacaoAtualObtida) {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(evento.latLng, 17f),
                    durationMs = 500
                )
            }
        }
    }

    val uiSettings = remember {
        MapUiSettings(
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false
        )
    }

    val context = LocalContext.current
    val mapasDisponiveis = remember {
        GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    }
    var mapaCarregado by remember { mutableStateOf(false) }
    var mostrarAvisoMapa by remember { mutableStateOf(false) }
    var mostrarSheetRaio by remember { mutableStateOf(false) }

    LaunchedEffect(mapasDisponiveis) {
        if (!mapasDisponiveis) {
            mostrarAvisoMapa = true
            return@LaunchedEffect
        }

        /*
         * O Google Maps SDK pode criar a superfície do mapa, mas não renderizar
         * tiles quando há falha de Play Services, chave/restrição do Maps ou
         * indisponibilidade temporária do serviço. O timeout não altera a regra
         * de seleção do local; ele apenas evita que o usuário fique diante de
         * uma tela cinza sem explicação.
         */
        delay(4_000)
        if (!mapaCarregado) {
            mostrarAvisoMapa = true
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (mapasDisponiveis) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    mapType = MapType.NORMAL,
                    isMyLocationEnabled = locationPermissions.allPermissionsGranted,
                    mapStyleOptions = br.com.tlmacedo.meuponto.presentation.components.rememberEstiloMapa()
                ),
                uiSettings = uiSettings,
                onMapLoaded = {
                    mapaCarregado = true
                    mostrarAvisoMapa = false
                },
                onMapClick = { onAction(LocalizacaoTrabalhoAction.SelecionarLocalizacao(it)) }
            ) {
                uiState.localizacaoSelecionada?.let { loc ->
                    Marker(
                        state = remember(loc) { MarkerState(position = loc) },
                        title = "Local de Trabalho",
                        draggable = true
                    )
                    Circle(
                        center = loc,
                        radius = uiState.raioMetros.toDouble(),
                        fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        strokeColor = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2f
                    )
                }
            }
        }

        if (mostrarAvisoMapa) {
            MapaIndisponivelCard(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                mapasDisponiveis = mapasDisponiveis
            )
        }

        // Botões flutuantes no padrão Google Maps: raio (acima) e localização atual (abaixo)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SmallFloatingActionButton(
                onClick = { mostrarSheetRaio = true },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Default.Adjust, contentDescription = "Ajustar raio do geofencing")
            }
            SmallFloatingActionButton(
                onClick = {
                    if (locationPermissions.allPermissionsGranted) {
                        onAction(LocalizacaoTrabalhoAction.SolicitarLocalizacaoAtual)
                    } else {
                        locationPermissions.launchMultiplePermissionRequest()
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Usar localização atual")
            }
        }

        if (!locationPermissions.allPermissionsGranted) {
            PermissaoLocalizacaoBanner(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp),
                onSolicitarPermissao = { locationPermissions.launchMultiplePermissionRequest() }
            )
        } else if (uiState.localizacaoSelecionada == null) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f))
            ) {
                Text(
                    text = "Toque no mapa para selecionar o local",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    if (mostrarSheetRaio) {
        RaioGeofencingBottomSheet(
            raioMetros = uiState.raioMetros,
            onRaioChange = { onAction(LocalizacaoTrabalhoAction.AlterarRaio(it)) },
            onDismissRequest = { mostrarSheetRaio = false }
        )
    }
}

@Composable
private fun RaioGeofencingBottomSheet(
    raioMetros: Int,
    onRaioChange: (Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    ThemedModalBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Raio do Geofencing: $raioMetros metros",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            UnitStepperSlider(
                value = raioMetros.toFloat(),
                onValueChange = { onRaioChange(it.toInt()) },
                valueRange = 50f..1000f,
                steps = 18,
                unitStep = 50f
            )
            Text(
                text = "O registro automático/validação ocorrerá dentro deste círculo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onDismissRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 12.dp)
            ) {
                Text("Concluído")
            }
        }
    }
}

@Composable
private fun PermissaoLocalizacaoBanner(
    onSolicitarPermissao: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Column(modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)) {
                Text(
                    text = "Permissão de localização",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "Conceda permissão para centralizar o mapa na sua posição atual",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }
            TextButton(onClick = onSolicitarPermissao) {
                Text("Permitir localização")
            }
        }
    }
}

@Composable
private fun MapaIndisponivelCard(
    mapasDisponiveis: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (mapasDisponiveis) {
                    "Mapa demorando para carregar"
                } else {
                    "Mapa indisponível neste dispositivo"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = if (mapasDisponiveis) {
                    "Verifique a conexão e tente novamente. Se continuar em branco, a chave do Google Maps pode estar bloqueada para este app/dispositivo."
                } else {
                    "Atualize ou habilite o Google Play Services para configurar o local pelo mapa."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
