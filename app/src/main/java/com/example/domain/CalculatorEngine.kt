package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object CalculatorEngine {

    private const val MAX_EXPR_LENGTH = 500
    private val MATH_CONTEXT = MathContext(12, RoundingMode.HALF_UP)

    fun isOperatorChar(c: Char): Boolean = c == '+' || c == '−' || c == '×' || c == '÷' || c == '^'

    fun sanitizeForPreview(raw: String): String {
        var s = raw.trim()
        while (s.isNotEmpty() && isOperatorChar(s.last())) {
            s = s.dropLast(1)
        }
        return autoCloseParentheses(s)
    }

    fun autoCloseParentheses(expr: String): String {
        var open = 0
        for (c in expr) {
            if (c == '(') open++
            else if (c == ')' && open > 0) open--
        }
        return if (open > 0) expr + ")".repeat(open) else expr
    }

    fun nextParenthesis(expr: String): String {
        if (expr.isEmpty()) return "("
        var openCount = 0
        for (c in expr) {
            if (c == '(') openCount++
            else if (c == ')' && openCount > 0) openCount--
        }
        val last = expr.last()
        return if (openCount > 0 && (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%' || last == '²')) {
            ")"
        } else {
            "("
        }
    }

    /**
     * Returns whether the expression contains any operation, function, or constant
     * so we avoid echoing a plain literal number in the live preview line.
     */
    fun hasEvaluableOperation(expr: String): Boolean {
        if (expr.isBlank()) return false
        val stripped = expr.replace(",", "").trim()
        if (stripped.startsWith("−") || stripped.startsWith("-")) {
            val rest = stripped.substring(1)
            if (rest.all { it.isDigit() || it == '.' }) return false
        }
        return stripped.any {
            it == '+' || it == '−' || it == '-' || it == '×' || it == '*' ||
                it == '÷' || it == '/' || it == '^' || it == '%' || it == '!' ||
                it == '√' || it == 'π' || it == 'e' || it == '(' || it == ')' ||
                it == '²' || it.isLetter()
        }
    }

    fun evaluate(expression: String, angleMode: AngleMode, isPreview: Boolean = false): EvaluationResult {
        val cleaned = expression.replace(",", "").replace(" ", "").trim()
        if (cleaned.isEmpty()) return EvaluationResult.Empty
        if (cleaned.length > MAX_EXPR_LENGTH) return EvaluationResult.Error(CalcErrorReason.FORMAT_ERROR)

        if (isPreview) {
            if (!hasEvaluableOperation(cleaned)) return EvaluationResult.Empty
            val candidate = sanitizeForPreview(cleaned)
            if (candidate.isEmpty() || !hasEvaluableOperation(candidate)) return EvaluationResult.Empty
            return tryEvaluate(candidate, angleMode)
        }

        val closed = autoCloseParentheses(cleaned)
        return tryEvaluate(closed, angleMode)
    }

    private fun tryEvaluate(expr: String, angleMode: AngleMode): EvaluationResult {
        return try {
            val tokens = tokenize(expr)
            if (tokens.isEmpty()) return EvaluationResult.Empty
            val parser = Parser(tokens, angleMode)
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvaluationResult.Error(CalcErrorReason.FORMAT_ERROR)
            }
            if (value.isNaN()) {
                return EvaluationResult.Error(CalcErrorReason.DOMAIN_ERROR)
            }
            if (value.isInfinite()) {
                return EvaluationResult.Error(CalcErrorReason.OVERFLOW)
            }
            EvaluationResult.Success(formatResult(value), value)
        } catch (e: DivideByZeroException) {
            EvaluationResult.Error(CalcErrorReason.DIVIDE_BY_ZERO)
        } catch (e: DomainException) {
            EvaluationResult.Error(CalcErrorReason.DOMAIN_ERROR)
        } catch (e: OverflowException) {
            EvaluationResult.Error(CalcErrorReason.OVERFLOW)
        } catch (e: Exception) {
            EvaluationResult.Error(CalcErrorReason.FORMAT_ERROR)
        }
    }

    fun formatResult(value: Double): String {
        val normalized = if (abs(value) < 1e-13) 0.0 else value
        if (normalized == 0.0) return "0"

        val absVal = abs(normalized)
        if (absVal >= 1e12 || absVal < 1e-7) {
            val bd = BigDecimal.valueOf(normalized).round(MathContext(9, RoundingMode.HALF_UP)).stripTrailingZeros()
            val formatted = bd.toString()
            return formatted.replace("-", "−")
        }

        val bd = BigDecimal.valueOf(normalized)
            .round(MATH_CONTEXT)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val plain = bd.toPlainString()
        val isNegative = plain.startsWith("-")
        val unsigned = if (isNegative) plain.substring(1) else plain
        val parts = unsigned.split(".")
        val intWithCommas = addGroupingCommas(parts[0])
        val result = if (parts.size > 1) "$intWithCommas.${parts[1]}" else intWithCommas
        return if (isNegative) "−$result" else result
    }

    fun formatExpressionForDisplay(raw: String): String {
        val noCommas = raw.replace(",", "")
        val sb = StringBuilder(noCommas.length + 8)
        var i = 0
        while (i < noCommas.length) {
            val ch = noCommas[i]
            if (ch.isDigit()) {
                val start = i
                var hasDot = false
                while (i < noCommas.length && (noCommas[i].isDigit() || noCommas[i] == '.')) {
                    if (noCommas[i] == '.') hasDot = true
                    i++
                }
                val num = noCommas.substring(start, i)
                if (hasDot) {
                    val dotIdx = num.indexOf('.')
                    val intPart = num.substring(0, dotIdx)
                    val fracPart = num.substring(dotIdx)
                    sb.append(addGroupingCommas(intPart)).append(fracPart)
                } else {
                    sb.append(addGroupingCommas(num))
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun addGroupingCommas(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        var count = 0
        for (idx in digits.length - 1 downTo 0) {
            if (count == 3) {
                sb.append(',')
                count = 0
            }
            sb.append(digits[idx])
            count++
        }
        return sb.reverse().toString()
    }

    private sealed interface Token {
        data class NumberLiteral(val value: Double) : Token
        data class Operator(val symbol: Char) : Token
        data class FunctionName(val name: String) : Token
        data class Constant(val symbol: Char, val value: Double) : Token
        data object LParen : Token
        data object RParen : Token
        data object Percent : Token
        data object Factorial : Token
        data object Square : Token
        data object Sqrt : Token
    }

    private class DivideByZeroException : RuntimeException()
    private class DomainException : RuntimeException()
    private class OverflowException : RuntimeException()
    private class FormatException : RuntimeException()

    private fun tokenize(input: String): List<Token> {
        val raw = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    var dotSeen = false
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') {
                            if (dotSeen) throw FormatException()
                            dotSeen = true
                        }
                        i++
                    }
                    // Support scientific notation literals inside recalled results (e.g. 1.2E+12 or 3.4E-8)
                    if (i < input.length && input[i] == 'E') {
                        val eIdx = i
                        i++
                        if (i < input.length && (input[i] == '+' || input[i] == '-' || input[i] == '−')) i++
                        val expStart = i
                        while (i < input.length && input[i].isDigit()) i++
                        if (i == expStart) {
                            i = eIdx
                        }
                    }
                    val numStr = input.substring(start, i).replace('−', '-')
                    val parsed = if (numStr == ".") throw FormatException() else numStr.toDoubleOrNull()
                        ?: throw FormatException()
                    raw.add(Token.NumberLiteral(parsed))
                }
                c == '(' -> {
                    raw.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    raw.add(Token.RParen)
                    i++
                }
                c == '+' -> {
                    raw.add(Token.Operator('+'))
                    i++
                }
                c == '−' || c == '-' -> {
                    raw.add(Token.Operator('-'))
                    i++
                }
                c == '×' || c == '*' -> {
                    raw.add(Token.Operator('*'))
                    i++
                }
                c == '÷' || c == '/' -> {
                    raw.add(Token.Operator('/'))
                    i++
                }
                c == '^' -> {
                    raw.add(Token.Operator('^'))
                    i++
                }
                c == '%' -> {
                    raw.add(Token.Percent)
                    i++
                }
                c == '!' -> {
                    raw.add(Token.Factorial)
                    i++
                }
                c == '²' -> {
                    raw.add(Token.Square)
                    i++
                }
                c == '√' -> {
                    raw.add(Token.Sqrt)
                    i++
                }
                c == 'π' -> {
                    raw.add(Token.Constant('π', PI))
                    i++
                }
                c == 'e' -> {
                    raw.add(Token.Constant('e', Math.E))
                    i++
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && (input[i].isLetter() || input[i] == '⁻' || input[i] == '¹')) {
                        i++
                    }
                    val fn = input.substring(start, i)
                    when (fn) {
                        "sin", "cos", "tan", "ln", "log", "asin", "acos", "atan",
                        "sin⁻¹", "cos⁻¹", "tan⁻¹", "exp" -> raw.add(Token.FunctionName(fn))
                        else -> throw FormatException()
                    }
                }
                else -> throw FormatException()
            }
        }

        // Insert implicit multiplication tokens (e.g., 2π, 2(3), (2)(3), 3√9, 2sin(30))
        val out = mutableListOf<Token>()
        for (idx in raw.indices) {
            val curr = raw[idx]
            if (out.isNotEmpty()) {
                val prev = out.last()
                val prevEndsValue = prev is Token.NumberLiteral ||
                    prev is Token.Constant ||
                    prev is Token.RParen ||
                    prev is Token.Percent ||
                    prev is Token.Factorial ||
                    prev is Token.Square
                val currStartsValue = curr is Token.NumberLiteral ||
                    curr is Token.Constant ||
                    curr is Token.LParen ||
                    curr is Token.FunctionName ||
                    curr is Token.Sqrt
                if (prevEndsValue && currStartsValue) {
                    out.add(Token.Operator('*'))
                }
            }
            out.add(curr)
        }
        return out
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode,
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun advance(): Token = tokens[pos++]

        fun parseExpression(): Double = parseAddSub()

        private fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (true) {
                val tok = peek()
                if (tok is Token.Operator && (tok.symbol == '+' || tok.symbol == '-')) {
                    val op = tok.symbol
                    advance()
                    val mark = pos
                    val rightTerm = parseMulDiv()
                    val endsWithPercent = pos > mark && tokens[pos - 1] is Token.Percent && isSimplePercentTerm(mark, pos)
                    val adjustedRight = if (endsWithPercent) left * rightTerm else rightTerm
                    left = if (op == '+') left + adjustedRight else left - adjustedRight
                } else {
                    break
                }
            }
            return left
        }

        private fun isSimplePercentTerm(start: Int, end: Int): Boolean {
            if (end - start < 2) return false
            for (k in start until end - 1) {
                val t = tokens[k]
                if (t is Token.Operator && (t.symbol == '*' || t.symbol == '/' || t.symbol == '^')) {
                    return false
                }
            }
            return tokens[end - 1] is Token.Percent
        }

        private fun parseMulDiv(): Double {
            var left = parseUnary()
            while (true) {
                val tok = peek()
                if (tok is Token.Operator && (tok.symbol == '*' || tok.symbol == '/')) {
                    val op = tok.symbol
                    advance()
                    val right = parseUnary()
                    if (op == '*') {
                        left *= right
                    } else {
                        if (abs(right) == 0.0) throw DivideByZeroException()
                        left /= right
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            val tok = peek()
            if (tok is Token.Operator && tok.symbol == '+') {
                advance()
                return parseUnary()
            }
            if (tok is Token.Operator && tok.symbol == '-') {
                advance()
                return -parseUnary()
            }
            if (tok is Token.Sqrt) {
                advance()
                val inner = parseUnary()
                if (inner < 0.0) throw DomainException()
                return sqrt(inner)
            }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            val tok = peek()
            return if (tok is Token.Operator && tok.symbol == '^') {
                advance()
                val exponent = parseUnary()
                val res = base.pow(exponent)
                if (res.isNaN()) throw DomainException()
                if (res.isInfinite()) throw OverflowException()
                res
            } else {
                base
            }
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    is Token.Percent -> {
                        advance()
                        value /= 100.0
                    }
                    is Token.Factorial -> {
                        advance()
                        value = computeFactorial(value)
                    }
                    is Token.Square -> {
                        advance()
                        value = value * value
                        if (value.isInfinite()) throw OverflowException()
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            val tok = peek() ?: throw FormatException()
            return when (tok) {
                is Token.NumberLiteral -> {
                    advance()
                    tok.value
                }
                is Token.Constant -> {
                    advance()
                    tok.value
                }
                is Token.LParen -> {
                    advance()
                    val v = parseExpression()
                    val close = peek()
                    if (close !is Token.RParen) throw FormatException()
                    advance()
                    v
                }
                is Token.FunctionName -> {
                    advance()
                    val arg = if (peek() is Token.LParen) {
                        advance()
                        val v = parseExpression()
                        if (peek() !is Token.RParen) throw FormatException()
                        advance()
                        v
                    } else {
                        parseUnary()
                    }
                    applyFunction(tok.name, arg)
                }
                else -> throw FormatException()
            }
        }

        private fun applyFunction(name: String, arg: Double): Double {
            val rad = if (angleMode == AngleMode.DEG) arg * PI / 180.0 else arg
            val res = when (name) {
                "sin" -> snapZero(sin(rad))
                "cos" -> snapZero(cos(rad))
                "tan" -> {
                    val c = cos(rad)
                    if (abs(c) < 1e-12) throw DomainException()
                    snapZero(tan(rad))
                }
                "asin", "sin⁻¹" -> {
                    if (arg < -1.0 || arg > 1.0) throw DomainException()
                    val r = asin(arg)
                    if (angleMode == AngleMode.DEG) r * 180.0 / PI else r
                }
                "acos", "cos⁻¹" -> {
                    if (arg < -1.0 || arg > 1.0) throw DomainException()
                    val r = acos(arg)
                    if (angleMode == AngleMode.DEG) r * 180.0 / PI else r
                }
                "atan", "tan⁻¹" -> {
                    val r = atan(arg)
                    if (angleMode == AngleMode.DEG) r * 180.0 / PI else r
                }
                "ln" -> {
                    if (arg <= 0.0) throw DomainException()
                    ln(arg)
                }
                "log" -> {
                    if (arg <= 0.0) throw DomainException()
                    log10(arg)
                }
                "exp" -> exp(arg)
                else -> throw FormatException()
            }
            if (res.isNaN()) throw DomainException()
            if (res.isInfinite()) throw OverflowException()
            return res
        }

        private fun snapZero(value: Double): Double = if (abs(value) < 1e-12) 0.0 else value

        private fun computeFactorial(n: Double): Double {
            if (n < 0.0 || n != floor(n)) throw DomainException()
            if (n > 170.0) throw OverflowException()
            val intN = n.toInt()
            var acc = 1.0
            for (k in 2..intN) {
                acc *= k
            }
            return acc
        }
    }
}
