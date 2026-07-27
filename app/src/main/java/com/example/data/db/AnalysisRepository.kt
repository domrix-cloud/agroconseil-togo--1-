package com.example.data.db

import kotlinx.coroutines.flow.Flow

class AnalysisRepository(private val dao: AnalysisDao) {
    val history: Flow<List<AnalysisEntity>> = dao.getAllHistory()

    suspend fun insert(analysis: AnalysisEntity) = dao.insertAnalysis(analysis)

    suspend fun delete(id: Int) = dao.deleteById(id)

    suspend fun clear() = dao.clearHistory()
}
