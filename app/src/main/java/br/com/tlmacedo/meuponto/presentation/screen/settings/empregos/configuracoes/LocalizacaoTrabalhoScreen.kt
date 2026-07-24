package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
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
            }
        }
    }

    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Local de Trabalho",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = { viewModel.onAction(LocalizacaoTrabalhoAction.Voltar) }
            )
        },
        floatingActionButton = {
            if (uiState.localizacaoSelecionada != null) {
                FloatingActionButton(
                    onClick = { viewModel.onAction(LocalizacaoTrabalhoAction.Confirmar) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Confirmar")
                }
            }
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
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun LocalizacaoTrabalhoContent(
    uiState: LocalizacaoTrabalhoUiState,
    onAction: (LocalizacaoTrabalhoAction) -> Unit,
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

    val uiSettings = remember {
        MapUiSettings(
            myLocationButtonEnabled = true,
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
                    isMyLocationEnabled = locationPermissions.allPermissionsGranted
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
                    state = MarkerState(position = loc),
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

        // Card de controle do Raio
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Raio do Geofencing: ${uiState.raioMetros} metros",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                UnitStepperSlider(
                    value = uiState.raioMetros.toFloat(),
                    onValueChange = { onAction(LocalizacaoTrabalhoAction.AlterarRaio(it.toInt())) },
                    valueRange = 50f..1000f,
                    steps = 18,
                    unitStep = 50f
                )
                Text(
                    text = "O registro automático/validação ocorrerá dentro deste círculo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                Text("Permitir")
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
