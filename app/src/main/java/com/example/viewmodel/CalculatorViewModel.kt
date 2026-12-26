package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.domain.AngleMode
import com.example.domain.CalcErrorReason
import com.example.domain.CalculatorEngine
import com.example.domain.EvaluationResult
import com.example.domain.HistoryItemUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class CalculatorUiState(
    val expression: String = "",
    val previewResult: String = "",
    val errorReason: CalcErrorReason? = null,
    val justEvaluated: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val isScientificExpanded: Boolean = false,
    val isInverseMode: Boolean = false,
    val lastEvaluatedExpression: String? = null,
    val sessionHistory: List<HistoryItemUi> = emptyList(),
)

data class EvaluatedCalculation(
    val expression: String,
    val result: String,
    val angleMode: AngleMode,
)

class CalculatorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    val displayExpression: String
        get() = CalculatorEngine.formatExpressionForDisplay(_uiState.value.expression)

    fun onDigit(digit: String) {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            if (digit == ".") {
                if (currentNumberHasDecimal(base)) return@updateExpression base
                val prefix = if (base.isEmpty() || isBoundaryBeforeDecimal(base.last())) "0" else ""
                base + prefix + "."
            } else {
                base + digit
            }
        }
    }

    fun onOperator(op: String) {
        _uiState.update { state ->
            val current = state.expression
            val nextExpr = when {
                state.errorReason != null -> return@update state
                current.isEmpty() -> if (op == "−") "−" else ""
                op == "−" && (current.last() == '(' || current.last() == '×' || current.last() == '÷' || current.last() == '^') -> {
                    current + op
                }
                CalculatorEngine.isOperatorChar(current.last()) -> {
                    if (current.length == 1 && current == "−" && op != "−") "" else current.dropLast(1) + op
                }
                else -> current + op
            }
            recompute(
                state.copy(
                    expression = nextExpr.take(500),
                    justEvaluated = false,
                    errorReason = null,
                )
            )
        }
    }

    fun onParenthesis() {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            base + CalculatorEngine.nextParenthesis(base)
        }
    }

    fun onPercent() {
        _uiState.update { state ->
            if (state.expression.isEmpty() || state.errorReason != null) return@update state
            val last = state.expression.last()
            if (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!' || last == '²') {
                recompute(
                    state.copy(
                        expression = (state.expression + "%").take(500),
                        justEvaluated = false,
                    )
                )
            } else {
                state
            }
        }
    }

    fun onConstant(constant: String) {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            base + constant
        }
    }

    fun onFunction(token: String) {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            base + token
        }
    }

    fun onFactorial() {
        _uiState.update { state ->
            if (state.expression.isEmpty() || state.errorReason != null) return@update state
            val last = state.expression.last()
            if (last.isDigit() || last == ')' || last == 'π' || last == 'e') {
                recompute(
                    state.copy(
                        expression = (state.expression + "!").take(500),
                        justEvaluated = false,
                    )
                )
            } else {
                state
            }
        }
    }

    fun onSquare() {
        _uiState.update { state ->
            if (state.expression.isEmpty() || state.errorReason != null) return@update state
            val last = state.expression.last()
            if (last.isDigit() || last == ')' || last == 'π' || last == 'e') {
                recompute(
                    state.copy(
                        expression = (state.expression + "²").take(500),
                        justEvaluated = false,
                    )
                )
            } else {
                state
            }
        }
    }

    fun onPower() {
        onOperator("^")
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.errorReason != null) {
                return@update state.copy(errorReason = null, previewResult = "")
            }
            if (state.expression.isEmpty()) return@update state
            val trimmed = removeLastLogicalToken(state.expression)
            recompute(
                state.copy(
                    expression = trimmed,
                    justEvaluated = false,
                    errorReason = null,
                )
            )
        }
    }

    fun onClear() {
        _uiState.update { state ->
            state.copy(
                expression = "",
                previewResult = "",
                errorReason = null,
                justEvaluated = false,
                lastEvaluatedExpression = null,
            )
        }
    }

    fun toggleAngleMode(): AngleMode {
        var next = AngleMode.DEG
        _uiState.update { state ->
            next = if (state.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
            recompute(state.copy(angleMode = next))
        }
        return next
    }

    fun setAngleMode(mode: AngleMode) {
        _uiState.update { state ->
            if (state.angleMode == mode) state else recompute(state.copy(angleMode = mode))
        }
    }

    fun toggleScientificExpanded() {
        _uiState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
    }

    fun toggleInverseMode() {
        _uiState.update { it.copy(isInverseMode = !it.isInverseMode) }
    }

    fun onEquals(): EvaluatedCalculation? {
        var evaluated: EvaluatedCalculation? = null
        _uiState.update { state ->
            if (state.expression.isBlank()) return@update state
            val formattedExpr = CalculatorEngine.formatExpressionForDisplay(state.expression)
            when (val res = CalculatorEngine.evaluate(state.expression, state.angleMode, isPreview = false)) {
                is EvaluationResult.Success -> {
                    val rawNormalized = res.formatted.replace(",", "")
                    if (CalculatorEngine.hasEvaluableOperation(state.expression)) {
                        val calc = EvaluatedCalculation(
                            expression = formattedExpr,
                            result = res.formatted,
                            angleMode = state.angleMode,
                        )
                        evaluated = calc
                        val localEntry = HistoryItemUi(
                            id = UUID.randomUUID().toString(),
                            expression = formattedExpr,
                            result = res.formatted,
                            angleMode = state.angleMode,
                            timestampMillis = System.currentTimeMillis(),
                            isSynced = false,
                        )
                        state.copy(
                            expression = rawNormalized,
                            previewResult = "",
                            errorReason = null,
                            justEvaluated = true,
                            lastEvaluatedExpression = formattedExpr,
                            sessionHistory = listOf(localEntry) + state.sessionHistory,
                        )
                    } else {
                        state.copy(
                            expression = rawNormalized,
                            previewResult = "",
                            errorReason = null,
                            justEvaluated = true,
                        )
                    }
                }
                is EvaluationResult.Error -> {
                    state.copy(
                        previewResult = "",
                        errorReason = res.reason,
                        justEvaluated = false,
                    )
                }
                EvaluationResult.Empty -> state
            }
        }
        return evaluated
    }

    fun recallExpression(expression: String) {
        val cleaned = expression.replace(",", "").trim().take(500)
        _uiState.update { state ->
            recompute(
                state.copy(
                    expression = cleaned,
                    justEvaluated = false,
                    errorReason = null,
                )
            )
        }
    }

    fun recallResult(result: String) {
        val cleaned = result.replace(",", "").trim().take(500)
        _uiState.update { state ->
            state.copy(
                expression = cleaned,
                previewResult = "",
                justEvaluated = true,
                errorReason = null,
            )
        }
    }

    fun deleteSessionHistoryItem(id: String) {
        _uiState.update { state ->
            state.copy(sessionHistory = state.sessionHistory.filterNot { it.id == id })
        }
    }

    fun updateSessionHistoryNote(id: String, note: String) {
        _uiState.update { state ->
            state.copy(
                sessionHistory = state.sessionHistory.map {
                    if (it.id == id) it.copy(note = note.trim().take(120).ifEmpty { null }) else it
                }
            )
        }
    }

    fun clearSessionHistory() {
        _uiState.update { it.copy(sessionHistory = emptyList()) }
    }

    private fun updateExpression(transform: (CalculatorUiState) -> String) {
        _uiState.update { state ->
            val next = transform(state).take(500)
            recompute(
                state.copy(
                    expression = next,
                    justEvaluated = false,
                    errorReason = null,
                )
            )
        }
    }

    private fun recompute(state: CalculatorUiState): CalculatorUiState {
        if (state.expression.isBlank()) {
            return state.copy(previewResult = "", errorReason = null)
        }
        return when (val preview = CalculatorEngine.evaluate(state.expression, state.angleMode, isPreview = true)) {
            is EvaluationResult.Success -> state.copy(previewResult = preview.formatted, errorReason = null)
            is EvaluationResult.Error -> state.copy(previewResult = "")
            EvaluationResult.Empty -> state.copy(previewResult = "")
        }
    }

    private fun currentNumberHasDecimal(expr: String): Boolean {
        var i = expr.length - 1
        while (i >= 0) {
            val c = expr[i]
            if (c == '.') return true
            if (!c.isDigit()) return false
            i--
        }
        return false
    }

    private fun isBoundaryBeforeDecimal(c: Char): Boolean =
        CalculatorEngine.isOperatorChar(c) || c == '(' || c == '√'

    private fun removeLastLogicalToken(expr: String): String {
        val suffixes = listOf("sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sin(", "cos(", "tan(", "log(", "ln(", "10^(", "e^(")
        for (suffix in suffixes) {
            if (expr.endsWith(suffix)) {
                return expr.dropLast(suffix.length)
            }
        }
        return expr.dropLast(1)
    }
}
