package com.example

import com.example.domain.AngleMode
import com.example.domain.CalcErrorReason
import com.example.domain.CalculatorEngine
import com.example.domain.EvaluationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    private fun evalOk(expr: String, mode: AngleMode = AngleMode.DEG): String {
        val res = CalculatorEngine.evaluate(expr, mode, isPreview = false)
        assertTrue("Expected success for '$expr', got $res", res is EvaluationResult.Success)
        return (res as EvaluationResult.Success).formatted
    }

    private fun evalErr(expr: String, mode: AngleMode = AngleMode.DEG): CalcErrorReason {
        val res = CalculatorEngine.evaluate(expr, mode, isPreview = false)
        assertTrue("Expected error for '$expr', got $res", res is EvaluationResult.Error)
        return (res as EvaluationResult.Error).reason
    }

    @Test
    fun basicArithmeticAndPrecedence() {
        assertEquals("14", evalOk("2+3×4"))
        assertEquals("20", evalOk("(2+3)×4"))
        assertEquals("1,000", evalOk("125×8"))
        assertEquals("−5", evalOk("3−8"))
        assertEquals("2.5", evalOk("5÷2"))
    }

    @Test
    fun googleStylePercentages() {
        assertEquals("0.5", evalOk("50%"))
        assertEquals("220", evalOk("200+10%"))
        assertEquals("180", evalOk("200−10%"))
        assertEquals("20", evalOk("200×10%"))
    }

    @Test
    fun scientificAndTrigFunctions() {
        assertEquals("0.5", evalOk("sin(30)", AngleMode.DEG))
        assertEquals("1", evalOk("sin(90)", AngleMode.DEG))
        assertEquals("0.5", evalOk("cos(60)", AngleMode.DEG))
        assertEquals("1", evalOk("tan(45)", AngleMode.DEG))
        assertEquals("30", evalOk("sin⁻¹(0.5)", AngleMode.DEG))
        assertEquals("1", evalOk("sin(π÷2)", AngleMode.RAD))
        assertEquals("120", evalOk("5!"))
        assertEquals("16", evalOk("2^4"))
        assertEquals("9", evalOk("√81"))
        assertEquals("2", evalOk("log(100)"))
        assertEquals("25", evalOk("5²"))
    }

    @Test
    fun implicitMultiplicationAndAutoClose() {
        assertEquals("18", evalOk("3(2+4)"))
        assertEquals("6", evalOk("2√9"))
        assertEquals("0.5", evalOk("sin(30", AngleMode.DEG))
        assertEquals("10", evalOk("(2+3)(1+1)"))
    }

    @Test
    fun errorsHandledCleanly() {
        assertEquals(CalcErrorReason.DIVIDE_BY_ZERO, evalErr("10÷0"))
        assertEquals(CalcErrorReason.DOMAIN_ERROR, evalErr("√(−4)"))
        assertEquals(CalcErrorReason.DOMAIN_ERROR, evalErr("ln(0)"))
        assertEquals(CalcErrorReason.DOMAIN_ERROR, evalErr("tan(90)", AngleMode.DEG))
    }

    @Test
    fun previewSkipsPlainLiteral() {
        assertFalse(CalculatorEngine.hasEvaluableOperation("12345"))
        assertEquals(
            EvaluationResult.Empty,
            CalculatorEngine.evaluate("12345", AngleMode.DEG, isPreview = true),
        )
        assertEquals(
            EvaluationResult.Success("14", 14.0),
            CalculatorEngine.evaluate("2+3×4", AngleMode.DEG, isPreview = true),
        )
        assertEquals(
            EvaluationResult.Success("5", 5.0),
            CalculatorEngine.evaluate("2+3+", AngleMode.DEG, isPreview = true),
        )
    }

    @Test
    fun displayFormattingAddsGroupingCommas() {
        assertEquals("1,234,567+8,900.1234", CalculatorEngine.formatExpressionForDisplay("1234567+8900.1234"))
    }
}
