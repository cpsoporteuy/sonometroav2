package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SonometerRepository(private val sessionDao: SessionDao) {
    val sessions: Flow<List<SavedSession>> = sessionDao.getAllSessions()
        .map { entities -> entities.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    suspend fun saveSession(session: SavedSession) {
        withContext(Dispatchers.IO) {
            sessionDao.insertSession(session.toEntity())
        }
    }

    suspend fun deleteSession(id: String) {
        withContext(Dispatchers.IO) {
            sessionDao.deleteSessionById(id)
        }
    }

    suspend fun clearAllSessions() {
        withContext(Dispatchers.IO) {
            sessionDao.clearAllSessions()
        }
    }
}
