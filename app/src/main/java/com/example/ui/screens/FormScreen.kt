package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TogoData
import com.example.data.model.PlotInput
import com.example.services.LocationDetectionResult
import com.example.ui.theme.AgroAccent
import com.example.ui.theme.AgroEarth
import com.example.ui.theme.AgroError
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenDark
import com.example.ui.theme.AgroSuccess
import com.example.ui.theme.AgroWarning
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(
    plotInput: PlotInput,
    isLocating: Boolean,
    locationResult: LocationDetectionResult?,
    onUpdateInput: (PlotInput) -> Unit,
    onDetectLocation: () -> Unit,
    onRunAnalysis: () -> Unit
) {
    val soilTypes = listOf("Argileux", "Limoneux", "Sableux", "Argilo-limoneux", "Argilo-sableux")
    val textures = listOf("Fine", "Moyenne", "Grossière")
    val drainages = listOf("Bon", "Moyen", "Mauvais")
    val waters = listOf("Irrigué", "Pluvial", "Mixte")
    val seasons = listOf("Saison sèche", "Saison des pluies", "Harmattan")
    val objectives = listOf("Subsistance", "Commerce", "Mixte")

    val citiesList = TogoData.TOGO_CITIES.map { it.ville }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header GPS Detection Button
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gps_header_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = AgroGreen.copy(alpha = 0.08f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, AgroGreen.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "📍 Géolocalisation GPS",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = "Détectez automatiquement votre commune et votre zone agroécologique au Togo.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = onDetectLocation,
                            enabled = !isLocating,
                            modifier = Modifier.testTag("btn_detect_gps"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AgroGreen,
                                contentColor = Color.White
                            )
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "GPS",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Ma position", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    locationResult?.let { res ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (res.isOutsideTogo) AgroWarning.copy(alpha = 0.15f) else AgroSuccess.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Position",
                                    tint = if (res.isOutsideTogo) AgroWarning else AgroSuccess,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = res.message,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (res.isOutsideTogo) AgroError else AgroGreenDark
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Form Section Title
        item {
            Text(
                text = "Formulaire de la Parcelle",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
        }

        // Field 1: Localisation (Dropdown)
        item {
            FormFieldDropdown(
                label = "1. Localisation (Ville / Commune)",
                selectedOption = plotInput.villeNom,
                options = citiesList,
                onOptionSelected = { selectedCity ->
                    val cityObj = TogoData.TOGO_CITIES.find { it.ville == selectedCity }
                    val zone = cityObj?.zone ?: plotInput.zoneAgroecologique
                    onUpdateInput(plotInput.copy(villeNom = selectedCity, zoneAgroecologique = zone))
                },
                testTag = "dropdown_location"
            )
        }

        // Field 2: Superficie (Numeric)
        item {
            OutlinedTextField(
                value = if (plotInput.superficieHa > 0) plotInput.superficieHa.toString() else "",
                onValueChange = { newVal ->
                    val d = newVal.toDoubleOrNull() ?: 0.0
                    onUpdateInput(plotInput.copy(superficieHa = d))
                },
                label = { Text("2. Superficie de la parcelle (hectares)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_superficie"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Field 3: Type de sol (Dropdown)
        item {
            FormFieldDropdown(
                label = "3. Type de sol",
                selectedOption = plotInput.typeSol,
                options = soilTypes,
                onOptionSelected = { onUpdateInput(plotInput.copy(typeSol = it)) },
                testTag = "dropdown_soil_type"
            )
        }

        // Field 4: Texture (Dropdown)
        item {
            FormFieldDropdown(
                label = "4. Texture du sol",
                selectedOption = plotInput.textureSol,
                options = textures,
                onOptionSelected = { onUpdateInput(plotInput.copy(textureSol = it)) },
                testTag = "dropdown_texture"
            )
        }

        // Field 5: pH (Slider)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "5. pH du sol",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        val formattedPh = String.format(Locale.US, "%.1f", plotInput.phSol)
                        val phCategory = when {
                            plotInput.phSol < 5.5 -> "Acide (Fort)"
                            plotInput.phSol in 5.5..6.2 -> "Légèrement Acide"
                            plotInput.phSol in 6.3..7.2 -> "Idéal / Neutre"
                            else -> "Alcalin"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                plotInput.phSol in 6.0..7.2 -> AgroSuccess.copy(alpha = 0.15f)
                                else -> AgroWarning.copy(alpha = 0.15f)
                            }
                        ) {
                            Text(
                                text = "pH $formattedPh - $phCategory",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (plotInput.phSol in 6.0..7.2) AgroSuccess else AgroWarning
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Slider(
                        value = plotInput.phSol.toFloat(),
                        onValueChange = { onUpdateInput(plotInput.copy(phSol = it.toDouble())) },
                        valueRange = 4.0f..9.0f,
                        steps = 50,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .testTag("slider_ph"),
                        colors = SliderDefaults.colors(
                            thumbColor = AgroGreen,
                            activeTrackColor = AgroGreen,
                            inactiveTrackColor = Color.LightGray
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("4.0 (Acide)", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        Text("6.5 (Idéal)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("9.0 (Alcalin)", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
        }

        // Field 6: Drainage (Dropdown)
        item {
            FormFieldDropdown(
                label = "6. Drainage du sol",
                selectedOption = plotInput.drainage,
                options = drainages,
                onOptionSelected = { onUpdateInput(plotInput.copy(drainage = it)) },
                testTag = "dropdown_drainage"
            )
        }

        // Field 7: Source d'Eau (Dropdown)
        item {
            FormFieldDropdown(
                label = "7. Source d'eau & Irrigation",
                selectedOption = plotInput.eau,
                options = waters,
                onOptionSelected = { onUpdateInput(plotInput.copy(eau = it)) },
                testTag = "dropdown_water"
            )
        }

        // Field 8: Saison (Dropdown)
        item {
            FormFieldDropdown(
                label = "8. Saison actuelle",
                selectedOption = plotInput.saison,
                options = seasons,
                onOptionSelected = { onUpdateInput(plotInput.copy(saison = it)) },
                testTag = "dropdown_season"
            )
        }

        // Field 9: Objectif (Dropdown)
        item {
            FormFieldDropdown(
                label = "9. Objectif de production",
                selectedOption = plotInput.objectif,
                options = objectives,
                onOptionSelected = { onUpdateInput(plotInput.copy(objectif = it)) },
                testTag = "dropdown_objective"
            )
        }

        // Field 10: Commentaires (TextField)
        item {
            OutlinedTextField(
                value = plotInput.commentaires,
                onValueChange = { onUpdateInput(plotInput.copy(commentaires = it)) },
                label = { Text("10. Remarques / Observations spécifiques") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_comments"),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Analyze CTA Button
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRunAnalysis,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("btn_analyze"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AgroGreen,
                    contentColor = Color.White
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = "Analyser"
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Analyser les cultures adaptées",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormFieldDropdown(
    label: String,
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
