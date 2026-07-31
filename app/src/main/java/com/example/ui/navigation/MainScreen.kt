package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.screens.FormScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileHistoryScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroSuccess
import com.example.ui.theme.AgroWarning
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsState()
    val plotInput by viewModel.plotInput.collectAsState()
    val isLocating by viewModel.isLocating.collectAsState()
    val locationResult by viewModel.locationResult.collectAsState()
    val analysisResult by viewModel.analysisResult.collectAsState()
    val aiAuditResult by viewModel.aiAuditResult.collectAsState()
    val isAiAuditing by viewModel.isAiAuditing.collectAsState()
    val parcelScanResult by viewModel.parcelScanResult.collectAsState()
    val isScanningParcel by viewModel.isScanningParcel.collectAsState()
    val historyList by viewModel.historyState.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()

    val isSettingsOpen by viewModel.isSettingsDialogOpen.collectAsState()
    val hasValidKey by viewModel.hasValidApiKey.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    // Location permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
                permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)
        if (granted) {
            viewModel.detectLocation()
        } else {
            Toast.makeText(context, "Permission GPS refusée. Saisie manuelle activée.", Toast.LENGTH_SHORT).show()
        }
    }

    fun checkAndRequestLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            viewModel.detectLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearToastMessage()
        }
    }

    if (isSettingsOpen) {
        SettingsDialog(
            onDismissRequest = { viewModel.closeSettingsDialog() },
            onApiKeySaved = { viewModel.refreshApiKeyStatus() }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "AgroConseil Togo",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                },
                actions = {
                    // API key badge button
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (hasValidKey) AgroSuccess.copy(alpha = 0.15f) else AgroWarning.copy(alpha = 0.2f),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clickable { viewModel.openSettingsDialog() }
                            .testTag("topbar_api_key_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (hasValidKey) Icons.Default.AutoAwesome else Icons.Default.Key,
                                contentDescription = "Clé Gemini",
                                tint = if (hasValidKey) AgroSuccess else AgroWarning,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (hasValidKey) "IA Actives" else "Clé API",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasValidKey) AgroGreen else AgroWarning,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.openSettingsDialog() },
                        modifier = Modifier.testTag("btn_topbar_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Paramètres Clé API",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { viewModel.setTab(0) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Accueil") },
                    label = { Text("Accueil") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )

                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { viewModel.setTab(1) },
                    icon = { Icon(Icons.Default.Agriculture, contentDescription = "Formulaire") },
                    label = { Text("Parcelle") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )

                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { viewModel.setTab(4) },
                    icon = { Icon(Icons.Default.CameraAlt, contentDescription = "Scan Visuel") },
                    label = { Text("Scan IA") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )

                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { viewModel.setTab(2) },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = "Résultats") },
                    label = { Text("Résultats") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )

                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { viewModel.setTab(3) },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profil & Historique") },
                    label = { Text("Profil") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> HomeScreen(
                    onStartForm = { viewModel.setTab(1) },
                    onStartScan = { viewModel.setTab(4) },
                    onSelectZone = { zone ->
                        viewModel.updatePlotInput(plotInput.copy(zoneAgroecologique = zone))
                        viewModel.setTab(1)
                    },
                    hasValidApiKey = hasValidKey,
                    onOpenSettings = { viewModel.openSettingsDialog() }
                )
                1 -> FormScreen(
                    plotInput = plotInput,
                    isLocating = isLocating,
                    locationResult = locationResult,
                    onUpdateInput = { viewModel.updatePlotInput(it) },
                    onDetectLocation = { checkAndRequestLocation() },
                    onRunAnalysis = { viewModel.runAnalysis() }
                )
                2 -> ResultsScreen(
                    result = analysisResult,
                    aiAuditResult = aiAuditResult,
                    isAiAuditing = isAiAuditing,
                    onRunAiAudit = { viewModel.runAiAudit() },
                    onSaveToHistory = { viewModel.saveCurrentAnalysisToHistory() },
                    onBackToForm = { viewModel.setTab(1) }
                )
                3 -> ProfileHistoryScreen(
                    historyList = historyList,
                    onDeleteHistoryItem = { viewModel.deleteHistoryItem(it) },
                    onViewDetail = { entity ->
                        // Could navigate or reload entity json
                    },
                    hasValidApiKey = hasValidKey,
                    onOpenSettings = { viewModel.openSettingsDialog() }
                )
                4 -> ScanScreen(
                    scanResult = parcelScanResult,
                    isScanning = isScanningParcel,
                    onScanImageBase64 = { base64 -> viewModel.scanParcelImage(base64) },
                    onApplyToForm = { viewModel.applyScanToForm() }
                )
            }
        }
    }
}

