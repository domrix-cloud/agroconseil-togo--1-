package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AnalysisEntity
import com.example.data.db.AnalysisRepository
import com.example.data.db.AppDatabase
import com.example.data.local.TogoData
import com.example.data.model.AgroZone
import com.example.data.model.AnalysisResult
import com.example.data.model.PlotInput
import com.example.engine.AgronomicEngine
import com.example.services.AiVeracityAudit
import com.example.services.GeminiService
import com.example.services.ParcelScanResult
import com.example.services.LocationDetectionResult
import com.example.services.LocationService
import com.example.util.ApiKeyManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AnalysisRepository
    private val locationService: LocationService = LocationService(application)

    val historyState: StateFlow<List<AnalysisEntity>>

    private val _plotInput = MutableStateFlow(PlotInput())
    val plotInput: StateFlow<PlotInput> = _plotInput.asStateFlow()

    private val _locationResult = MutableStateFlow<LocationDetectionResult?>(null)
    val locationResult: StateFlow<LocationDetectionResult?> = _locationResult.asStateFlow()

    private val _isLocating = MutableStateFlow(false)
    val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()

    private val _analysisResult = MutableStateFlow<AnalysisResult?>(null)
    val analysisResult: StateFlow<AnalysisResult?> = _analysisResult.asStateFlow()

    private val _aiAuditResult = MutableStateFlow<AiVeracityAudit?>(null)
    val aiAuditResult: StateFlow<AiVeracityAudit?> = _aiAuditResult.asStateFlow()

    private val _isAiAuditing = MutableStateFlow(false)
    val isAiAuditing: StateFlow<Boolean> = _isAiAuditing.asStateFlow()

    private val _parcelScanResult = MutableStateFlow<ParcelScanResult?>(null)
    val parcelScanResult: StateFlow<ParcelScanResult?> = _parcelScanResult.asStateFlow()

    private val _isScanningParcel = MutableStateFlow(false)
    val isScanningParcel: StateFlow<Boolean> = _isScanningParcel.asStateFlow()

    private val _currentTab = MutableStateFlow(0) // 0: Home, 1: Form, 2: Results, 3: Profile/History, 4: Scan
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isSettingsDialogOpen = MutableStateFlow(false)
    val isSettingsDialogOpen: StateFlow<Boolean> = _isSettingsDialogOpen.asStateFlow()

    private val _hasValidApiKey = MutableStateFlow(false)
    val hasValidApiKey: StateFlow<Boolean> = _hasValidApiKey.asStateFlow()

    init {
        val dao = AppDatabase.getDatabase(application).analysisDao()
        repository = AnalysisRepository(dao)
        historyState = repository.history.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        refreshApiKeyStatus()
    }

    fun refreshApiKeyStatus() {
        _hasValidApiKey.value = ApiKeyManager.hasValidApiKey(getApplication())
    }

    fun openSettingsDialog() {
        _isSettingsDialogOpen.value = true
    }

    fun closeSettingsDialog() {
        _isSettingsDialogOpen.value = false
        refreshApiKeyStatus()
    }

    fun setTab(index: Int) {
        _currentTab.value = index
    }

    fun updatePlotInput(newInput: PlotInput) {
        _plotInput.value = newInput
    }

    fun updateCitySelection(cityName: String) {
        val city = TogoData.TOGO_CITIES.find { it.ville.equals(cityName, ignoreCase = true) }
        val zoneName = city?.zone ?: _plotInput.value.zoneAgroecologique
        _plotInput.value = _plotInput.value.copy(
            villeNom = cityName,
            zoneAgroecologique = zoneName
        )
    }

    fun detectLocation() {
        viewModelScope.launch {
            _isLocating.value = true
            val locRes = locationService.getCurrentTogoLocation()
            _isLocating.value = false
            if (locRes != null) {
                _locationResult.value = locRes
                _plotInput.value = _plotInput.value.copy(
                    villeNom = locRes.ville,
                    zoneAgroecologique = locRes.zone,
                    lat = locRes.lat,
                    lon = locRes.lon
                )
                _toastMessage.value = locRes.message
            } else {
                _toastMessage.value = "Impossible d'obtenir la position GPS. Saisie manuelle activée."
            }
        }
    }

    fun runAnalysis() {
        viewModelScope.launch {
            val input = _plotInput.value
            val result = AgronomicEngine.analyzePlot(input)
            _analysisResult.value = result
            _currentTab.value = 2 // Move to Results Screen
            runAiAudit()
        }
    }

    fun runAiAudit() {
        val result = _analysisResult.value ?: return
        val input = _plotInput.value
        viewModelScope.launch {
            if (!ApiKeyManager.hasValidApiKey(getApplication())) {
                _toastMessage.value = "Conseil : Configurez votre clé API Gemini dans les Paramètres pour activer le contrôle de véracité par IA."
            }
            _isAiAuditing.value = true
            val audit = GeminiService.auditParcelData(getApplication(), input, result)
            _aiAuditResult.value = audit
            _isAiAuditing.value = false
        }
    }

    fun scanParcelImage(base64Image: String) {
        viewModelScope.launch {
            if (!ApiKeyManager.hasValidApiKey(getApplication())) {
                _toastMessage.value = "Conseil : Configurez votre clé API Gemini dans les Paramètres pour débloquer l'analyse visuelle par IA."
            }
            _isScanningParcel.value = true
            val scanRes = GeminiService.scanParcelImage(getApplication(), base64Image)
            _parcelScanResult.value = scanRes
            _isScanningParcel.value = false
        }
    }

    fun applyScanToForm() {
        val scan = _parcelScanResult.value ?: return
        val matchedType = when {
            scan.detectedSoilType.contains("Ferallitique", ignoreCase = true) || scan.detectedSoilType.contains("barre", ignoreCase = true) -> "Ferallitique (Terre de Barre)"
            scan.detectedSoilType.contains("Argil", ignoreCase = true) -> "Hydromorphe / Argileux"
            scan.detectedSoilType.contains("Sabl", ignoreCase = true) -> "Sableux / Littoral"
            scan.detectedSoilType.contains("Skelet", ignoreCase = true) -> "LITHOSOL / Gravillonnaire"
            else -> "Tropical Structuré"
        }

        val matchedTexture = when {
            scan.detectedTexture.contains("Limono", ignoreCase = true) -> "Limono-Argileuse"
            scan.detectedTexture.contains("Sabl", ignoreCase = true) -> "Sableuse"
            scan.detectedTexture.contains("Argil", ignoreCase = true) -> "Argileuse Lourde"
            else -> "Franche"
        }

        _plotInput.value = _plotInput.value.copy(
            typeSol = matchedType,
            textureSol = matchedTexture
        )
        _toastMessage.value = "Données du scan appliquées au formulaire de parcelle !"
        _currentTab.value = 1 // Move to Form
    }

    fun saveCurrentAnalysisToHistory() {
        val result = _analysisResult.value ?: return
        val input = _plotInput.value
        viewModelScope.launch {
            val entity = AnalysisEntity(
                villeNom = input.villeNom,
                zoneAgroecologique = result.zone_agroecologique,
                superficieHa = input.superficieHa,
                typeSol = input.typeSol,
                phSol = input.phSol,
                top3Cultures = result.top_3.joinToString(", "),
                resultJson = AgronomicEngine.toJson(result)
            )
            repository.insert(entity)
            _toastMessage.value = "Analyse sauvegardée dans votre historique avec succès !"
        }
    }

    fun deleteHistoryItem(id: Int) {
        viewModelScope.launch {
            repository.delete(id)
            _toastMessage.value = "Analyse supprimée de l'historique."
        }
    }

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    fun getZoneInfo(zoneName: String): AgroZone? {
        return TogoData.AGRO_ZONES.find { it.id.equals(zoneName, ignoreCase = true) }
    }
}
