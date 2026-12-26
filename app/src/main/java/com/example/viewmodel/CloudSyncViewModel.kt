package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculationRepository
import com.example.domain.AngleMode
import com.example.domain.HistoryItemUi
import com.example.domain.ThemeMode
import com.example.domain.UiState
import com.example.domain.UserPreferencesRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CloudSyncViewModel(
    private val repository: CalculationRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val historyState: StateFlow<UiState<List<HistoryItemUi>>> =
        repository.observeCalculations(currentUserId)
            .map<_, UiState<List<HistoryItemUi>>> { records ->
                UiState.Success(
                    records.map { record ->
                        HistoryItemUi(
                            id = record.id,
                            expression = record.expression,
                            result = record.result,
                            angleMode = record.parsedAngleMode,
                            note = record.note,
                            timestampMillis = record.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            isSynced = true,
                        )
                    }
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing calculations", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load calculation history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val preferencesState: StateFlow<UserPreferencesRecord?> =
        repository.observePreferences(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing preferences", firestoreError ?: error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

    fun recordCalculation(expression: String, result: String, angleMode: AngleMode) {
        viewModelScope.launch {
            repository.saveCalculation(
                userId = currentUserId,
                expression = expression,
                result = result,
                angleMode = angleMode,
            ).onFailure {
                _messages.tryEmit("Couldn't sync calculation to cloud")
            }
        }
    }

    fun updateNote(calcId: String, note: String) {
        viewModelScope.launch {
            repository.updateNote(currentUserId, calcId, note)
                .onFailure {
                    _messages.tryEmit("Couldn't save label")
                }
        }
    }

    fun deleteCalculation(calcId: String) {
        viewModelScope.launch {
            repository.deleteCalculation(currentUserId, calcId)
                .onFailure {
                    _messages.tryEmit("Couldn't delete calculation")
                }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllCalculations(currentUserId)
                .onFailure {
                    _messages.tryEmit("Couldn't clear history")
                }
        }
    }

    fun savePreferences(themeMode: ThemeMode, angleMode: AngleMode) {
        viewModelScope.launch {
            repository.savePreferences(currentUserId, themeMode, angleMode)
                .onFailure {
                    _messages.tryEmit("Couldn't save preferences")
                }
        }
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
