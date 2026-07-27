package com.example.data.model

import androidx.annotation.Keep

@Keep
data class TogoCity(
    val ville: String,
    val lat: Double,
    val lon: Double,
    val zone: String
)

@Keep
data class AgroZone(
    val id: String,
    val nom: String,
    val principalVilles: List<String>,
    val descriptionSol: String,
    val pluviometrie: String,
    val saisonsPluies: String,
    val culturesPrincipales: List<String>
)

@Keep
data class CropData(
    val id: String,
    val nom: String,
    val nomScientifique: String = "",
    val categorie: String, // Vivrier, Rente, Maraîchage, Industriel
    val zonesOptimales: List<String>,
    val solsPreferes: List<String>,
    val texturesTolerees: List<String>,
    val phMin: Double = 5.0,
    val phMax: Double = 8.0,
    val phOptimal: Double = 6.5,
    val drainagesAcceptes: List<String>, // Bon, Moyen, Mauvais
    val besoinsEau: List<String>, // Irrigué, Pluvial, Mixte
    val saisonsAdaptées: List<String>, // Saison des pluies, Saison sèche, Harmattan
    val objectifsAdaptes: List<String>, // Subsistance, Commerce, Mixte
    val justificationBase: String,
    val debouche: String, // local, regional, export
    val saisonSemis: String,
    val saisonRecolte: String,
    val conseilsSol: String,
    val conseilsFertilisation: String,
    val alertePhytosanitaire: String,
    val raisonSiAEviter: String = ""
)

data class PlotInput(
    val villeNom: String = "Lomé",
    val zoneAgroecologique: String = "Maritime",
    val lat: Double? = null,
    val lon: Double? = null,
    val superficieHa: Double = 1.0,
    val typeSol: String = "Limoneux", // Argileux, Limoneux, Sableux, Argilo-limoneux, Argilo-sableux
    val textureSol: String = "Moyenne", // Fine, Moyenne, Grossière
    val phSol: Double = 6.5,
    val drainage: String = "Bon", // Bon, Moyen, Mauvais
    val eau: String = "Pluvial", // Irrigué, Pluvial, Mixte
    val saison: String = "Saison des pluies", // Saison sèche, Saison des pluies, Harmattan
    val objectif: String = "Mixte", // Subsistance, Commerce, Mixte
    val commentaires: String = ""
)

@Keep
data class CropRecommendation(
    val nom: String,
    val compatibilite: String, // Excellent, Bon, Moyen
    val scorePercentage: Int, // 0 to 100
    val justification: String,
    val debouche: String, // local, regional, export
    val saison_semis: String,
    val saison_recolte: String,
    val conseilsFertilisation: String = "",
    val conseilsSol: String = "",
    val alertePhytosanitaire: String = ""
)

@Keep
data class CropAvoided(
    val nom: String,
    val raison: String
)

@Keep
data class AnalysisResult(
    val zone_agroecologique: String,
    val ville_detectee: String = "",
    val hypothesisFlag: String = "",
    val statusIndicateurs: Map<String, String> = emptyMap(), // "Sol": "Vert", "pH": "Orange", "Eau": "Vert"
    val cultures_recommandees: List<CropRecommendation>,
    val cultures_a_eviter: List<CropAvoided>,
    val top_3: List<String>,
    val action_immediate: String,
    val conseilsGeneraux: List<String> = emptyList()
)
