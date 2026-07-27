package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "analysis_history")
data class AnalysisEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val villeNom: String,
    val zoneAgroecologique: String,
    val superficieHa: Double,
    val typeSol: String,
    val phSol: Double,
    val top3Cultures: String,
    val resultJson: String
)
