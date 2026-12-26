package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AngleMode {
    DEG,
    RAD;

    companion object {
        fun fromRaw(raw: String?): AngleMode =
            entries.firstOrNull { it.name == raw } ?: DEG
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class CalculationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val expression: String = "",
    val result: String = "",
    val angleMode: String = AngleMode.DEG.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedAngleMode: AngleMode
        get() = AngleMode.fromRaw(angleMode)
}

@Keep
@IgnoreExtraProperties
data class UserPreferencesRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val angleMode: String = AngleMode.DEG.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedThemeMode: ThemeMode
        get() = ThemeMode.fromRaw(themeMode)

    val parsedAngleMode: AngleMode
        get() = AngleMode.fromRaw(angleMode)
}

data class HistoryItemUi(
    val id: String,
    val expression: String,
    val result: String,
    val angleMode: AngleMode,
    val note: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
)

enum class CalcKeyRole {
    DIGIT,
    OPERATOR,
    CLEAR,
    EQUALS,
    SCIENTIFIC,
}

sealed interface EvaluationResult {
    data class Success(val formatted: String, val rawValue: Double) : EvaluationResult
    data object Empty : EvaluationResult
    data class Error(val reason: CalcErrorReason) : EvaluationResult
}

enum class CalcErrorReason {
    DIVIDE_BY_ZERO,
    FORMAT_ERROR,
    DOMAIN_ERROR,
    OVERFLOW,
}
