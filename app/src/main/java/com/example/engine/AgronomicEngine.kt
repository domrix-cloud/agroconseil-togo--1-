package com.example.engine

import com.example.data.local.TogoData
import com.example.data.model.AnalysisResult
import com.example.data.model.CropAvoided
import com.example.data.model.CropData
import com.example.data.model.CropRecommendation
import com.example.data.model.PlotInput
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object AgronomicEngine {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    fun analyzePlot(input: PlotInput): AnalysisResult {
        val hypotheses = mutableListOf<String>()

        // 1. Resolve Agroecological Zone
        val zone = input.zoneAgroecologique.ifBlank {
            val city = TogoData.TOGO_CITIES.find { it.ville.equals(input.villeNom, ignoreCase = true) }
            if (city != null) {
                city.zone
            } else {
                hypotheses.add("Hypothèse : Zone 'Maritime' retenue par défaut pour la parcelle.")
                "Maritime"
            }
        }

        // 2. Validate & Evaluate Soil & pH
        val ph = input.phSol
        val soilType = input.typeSol
        val drainage = input.drainage
        val water = input.eau
        val season = input.saison
        val objective = input.objectif

        if (input.superficieHa <= 0) {
            hypotheses.add("Hypothèse : Superficie estimée à 1.0 hectare par défaut.")
        }

        val recommendedList = mutableListOf<CropRecommendation>()
        val avoidedList = mutableListOf<CropAvoided>()
        val statusMap = mutableMapOf<String, String>()

        // Evaluate status indicators
        statusMap["Sol"] = if (soilType in listOf("Limoneux", "Argilo-limoneux", "Argilo-sableux")) "Vert" else "Orange"
        statusMap["pH"] = when {
            ph in 6.0..7.0 -> "Vert"
            ph in 5.5..7.5 -> "Orange"
            else -> "Rouge"
        }
        statusMap["Drainage"] = if (drainage == "Bon") "Vert" else if (drainage == "Moyen") "Orange" else "Rouge"
        statusMap["Saison/Eau"] = if (season == "Saison des pluies" || water == "Irrigué") "Vert" else "Orange"

        // 3. Score crops based on rules
        TogoData.CROPS.forEach { crop ->
            val scoreResult = evaluateCrop(crop, zone, soilType, input.textureSol, ph, drainage, water, season, objective)
            
            if (scoreResult.score >= 50) {
                val compat = when {
                    scoreResult.score >= 82 -> "Excellent"
                    scoreResult.score >= 68 -> "Bon"
                    else -> "Moyen"
                }

                var justification = crop.justificationBase
                if (scoreResult.specificNotes.isNotEmpty()) {
                    justification += " " + scoreResult.specificNotes.joinToString(" ")
                }

                // Add prudent anti-hallucination note
                justification += " Données indicatives à valider sur le terrain avec un agent ICAT/ITRA local."

                recommendedList.add(
                    CropRecommendation(
                        nom = crop.nom,
                        compatibilite = compat,
                        scorePercentage = scoreResult.score,
                        justification = justification,
                        debouche = crop.debouche,
                        saison_semis = crop.saisonSemis,
                        saison_recolte = crop.saisonRecolte,
                        conseilsFertilisation = crop.conseilsFertilisation,
                        conseilsSol = crop.conseilsSol,
                        alertePhytosanitaire = crop.alertePhytosanitaire
                    )
                )
            } else {
                avoidedList.add(
                    CropAvoided(
                        nom = crop.nom,
                        raison = scoreResult.avoidReason
                    )
                )
            }
        }

        // Sort recommended by highest score
        recommendedList.sortByDescending { it.scorePercentage }

        // Determine Top 3
        val top3Names = recommendedList.take(3).map { it.nom }

        // Formulate Immediate Action
        val actionImmediate = buildImmediateAction(ph, soilType, drainage, season, water, top3Names)

        val generalTips = listOf(
            "Consulter le technicien d'appui de l'ICAT (Institut Conseil et Appui Technique) pour l'approvisionnement en semences certifiées ITRA.",
            "Effectuer un test de germination 10 jours avant les premiers semis.",
            "Respecter le calendrier des pluies local et éviter les semis trop tardifs."
        )

        val result = AnalysisResult(
            zone_agroecologique = zone,
            ville_detectee = input.villeNom,
            hypothesisFlag = hypotheses.joinToString("\n"),
            statusIndicateurs = statusMap,
            cultures_recommandees = recommendedList,
            cultures_a_eviter = avoidedList,
            top_3 = top3Names,
            action_immediate = actionImmediate,
            conseilsGeneraux = generalTips
        )

        return result
    }

    private data class EvaluationResult(
        val score: Int,
        val specificNotes: List<String>,
        val avoidReason: String
    )

    private fun evaluateCrop(
        crop: CropData,
        zone: String,
        soilType: String,
        texture: String,
        ph: Double,
        drainage: String,
        water: String,
        season: String,
        objective: String
    ): EvaluationResult {
        var score = 70
        val notes = mutableListOf<String>()
        var avoidReason = crop.raisonSiAEviter.ifBlank { "Incompatibilité globale avec le sol ou le climat actuel." }

        // 1. Zone suitability
        if (zone in crop.zonesOptimales) {
            score += 15
            notes.add("Adaptation climatique optimale en zone $zone.")
        } else {
            score -= 15
        }

        // 2. Soil Type & Texture priorities
        if (soilType in crop.solsPreferes) {
            score += 10
        } else if (soilType == "Sableux" && crop.id in listOf("manioc", "arachide", "niebe", "ananas")) {
            score += 12
            notes.add("Excellente adéquation du sol sableux avec le système racinaire.")
        } else if (soilType == "Argileux" && crop.id in listOf("riz_basfond")) {
            score += 18
            notes.add("Le sol argileux retient l'eau favorablement.")
        } else {
            score -= 10
        }

        // 3. Drainage priority rules
        if (drainage == "Mauvais") {
            if (crop.id == "riz_basfond") {
                score += 15
                notes.add("Supporte parfaitement les zones inondables.")
            } else {
                score -= 35
                avoidReason = "Risque d'asphyxie racinaire et pourriture dû à un drainage insuffisant ($drainage)."
            }
        } else if (drainage == "Bon" && crop.id in listOf("igname", "arachide", "niebe", "ananas", "mais")) {
            score += 10
        }

        // 4. pH rules & Liming
        if (ph in crop.phMin..crop.phMax) {
            score += 8
        } else if (ph < 5.5) {
            if (crop.id in listOf("ananas", "manioc", "riz_basfond")) {
                score += 5 // Tolerates acidity
                notes.add("Tolère bien l'acidité actuelle du sol (pH $ph).")
            } else {
                score -= 25
                avoidReason = "Sol trop acide (pH $ph). Nécessite un amendement calcique (chaulage)."
            }
        } else if (ph > 7.5) {
            if (crop.id == "ananas") {
                score -= 30
                avoidReason = "Sensible à la chlorose ferrique en sol alcalin (pH $ph)."
            } else {
                score -= 10
            }
        }

        // 5. Water & Seasonality check
        if (season in listOf("Saison sèche", "Harmattan") && water != "Irrigué") {
            if (crop.id in listOf("maraichage_piment", "mais", "riz_basfond")) {
                score -= 30
                notes.add("Période hors-saison pluviale : nécessite impérativement une irrigation.")
                if (water == "Pluvial") {
                    avoidReason = "Incapable de boucler son cycle en saison sèche sans source d'eau irriguée."
                }
            } else if (crop.id == "manioc") {
                score += 5 // Highly drought tolerant
                notes.add("Résiste bien au stress hydrique de la saison sèche.")
            }
        }

        // 6. Objective alignment
        if (objective == "Commerce" && crop.categorie in listOf("Rente", "Maraîchage", "Vivrier & Rente")) {
            score += 10
            notes.add("Très fort potentiel de commercialisation locale ou d'exportation.")
        } else if (objective == "Subsistance" && crop.categorie in listOf("Vivrier", "Vivrier & Commerce")) {
            score += 10
            notes.add("Assure la sécurité alimentaire du ménage.")
        }

        score = score.coerceIn(0, 100)
        return EvaluationResult(score, notes, avoidReason)
    }

    private fun buildImmediateAction(
        ph: Double,
        soilType: String,
        drainage: String,
        season: String,
        water: String,
        topCrops: List<String>
    ): String {
        val topStr = if (topCrops.isNotEmpty()) topCrops.joinToString(", ") else "la culture retenue"
        
        return when {
            ph < 5.5 -> "Étape 1 : Effectuer un chaulage immédiat (1.5 t/ha de chaux agricole ou cendre de bois) pour neutraliser l'acidité avant de semer $topStr."
            drainage == "Mauvais" -> "Étape 1 : Aménager des canaux de drainage ou confectionner des ados/buttes hautes pour éviter le détrempage du sol."
            season == "Saison sèche" && water != "Irrigué" -> "Étape 1 : Préparer l'équipement d'irrigation au goutte-à-goutte ou attendre les premières pluies de mars/avril pour semer $topStr."
            soilType == "Sableux" -> "Étape 1 : Apporter 5 à 10 tonnes/ha de fumier composté pour améliorer la rétention d'eau du sol sableux."
            else -> "Étape 1 : Procéder au labour profond (20-25 cm) et à la confection des billons pour accueillir les semis de $topStr."
        }
    }

    fun toJson(result: AnalysisResult): String {
        val adapter = moshi.adapter(AnalysisResult::class.java)
        return adapter.toJson(result)
    }
}
