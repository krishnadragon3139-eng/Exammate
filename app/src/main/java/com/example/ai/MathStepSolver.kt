package com.example.ai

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
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Safe, recursive-descent on-device math solver that produces step-by-step
 * Markdown derivations for arithmetic, scientific expressions, linear
 * equations (ax + b = c), and quadratic equations (ax^2 + bx + c = 0).
 */
object MathStepSolver {

    private val PREFIX_CLEANUP = Regex(
        "^(?:please\\s+)?(?:solve|calculate|compute|evaluate|find|what\\s+is|what's|simplify)\\s+",
        RegexOption.IGNORE_CASE
    )
    private val PERCENT_OF_REGEX = Regex(
        "^\\s*(-?\\d+(?:\\.\\d+)?)\\s*%\\s+of\\s+(-?\\d+(?:\\.\\d+)?)\\s*$",
        RegexOption.IGNORE_CASE
    )
    private val EQUATION_CHARS = Regex("^[0-9xX+\\-*/^().=\\s]+$")
    private val EXPR_CHARS = Regex("^[0-9+\\-*/^().!\\sA-Za-zπ]+$")

    fun trySolve(rawInput: String): String? {
        val cleaned = rawInput.trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("√", "sqrt")
            .removeSuffix("?")
            .trim()
            .replace(PREFIX_CLEANUP, "")
            .trim()
            .removePrefix("for x:")
            .removePrefix("for x")
            .trim()

        if (cleaned.isBlank()) return null

        // 1. Percentage query: "15% of 240"
        PERCENT_OF_REGEX.matchEntire(cleaned)?.let { m ->
            val pct = m.groupValues[1].toDoubleOrNull() ?: return null
            val base = m.groupValues[2].toDoubleOrNull() ?: return null
            val dec = pct / 100.0
            val ans = dec * base
            return buildString {
                appendLine("# Step-by-Step Percentage Solution")
                appendLine()
                appendLine("**Problem:** ${formatNum(pct)}% of ${formatNum(base)}")
                appendLine()
                appendLine("### Steps")
                appendLine("1. Convert the percentage to a decimal: `${formatNum(pct)} ÷ 100 = ${formatNum(dec)}`")
                appendLine("2. Multiply by the base value: `${formatNum(dec)} × ${formatNum(base)} = ${formatNum(ans)}`")
                appendLine()
                appendLine("### Final Answer")
                appendLine("**${formatNum(ans)}**")
            }.trim()
        }

        // 2. Single-variable equation in x (linear or quadratic)
        if ('=' in cleaned && ('x' in cleaned || 'X' in cleaned) && EQUATION_CHARS.matches(cleaned)) {
            solveEquationInX(cleaned)?.let { return it }
        }

        // 3. Direct mathematical expression (must contain at least one digit and an operator/func)
        val looksLikeMath = cleaned.any { it.isDigit() } &&
            (cleaned.any { it in "+-*/^!" } ||
                Regex("\\b(sin|cos|tan|asin|acos|atan|sqrt|log|ln|abs|exp)\\s*\\(", RegexOption.IGNORE_CASE)
                    .containsMatchIn(cleaned)) &&
            !cleaned.contains('=') &&
            EXPR_CHARS.matches(cleaned)

        if (looksLikeMath) {
            val value = runCatching { ExpressionParser(cleaned).parse() }.getOrNull()
            if (value != null && value.isFinite()) {
                return buildString {
                    appendLine("# Step-by-Step Calculation")
                    appendLine()
                    appendLine("**Expression:** `$cleaned`")
                    appendLine()
                    appendLine("### Evaluation")
                    appendLine("- Applied standard order of operations (brackets → exponents → multiplication/division → addition/subtraction).")
                    if (Regex("\\b(sin|cos|tan)\\s*\\(", RegexOption.IGNORE_CASE).containsMatchIn(cleaned)) {
                        appendLine("- Trigonometric functions are evaluated in **degrees**.")
                    }
                    appendLine()
                    appendLine("### Final Answer")
                    appendLine("**${formatNum(value)}**")
                }.trim()
            }
        }

        return null
    }

    private fun solveEquationInX(equation: String): String? {
        val parts = equation.split('=')
        if (parts.size != 2) return null
        val lhsStr = parts[0].trim()
        val rhsStr = parts[1].trim()
        if (lhsStr.isBlank() || rhsStr.isBlank()) return null

        // Evaluate f(x) = LHS - RHS at x = -1, 0, 1, 2 to extract exact polynomial coefficients
        // for any linear or quadratic equation (including parentheses like 2(x - 3) = 10).
        val f0 = evalPoly(lhsStr, rhsStr, 0.0) ?: return null
        val f1 = evalPoly(lhsStr, rhsStr, 1.0) ?: return null
        val fm1 = evalPoly(lhsStr, rhsStr, -1.0) ?: return null
        val f2 = evalPoly(lhsStr, rhsStr, 2.0) ?: return null

        val c = f0
        val a = (f1 + fm1 - 2.0 * f0) / 2.0
        val b = (f1 - fm1) / 2.0

        // Verify degree <= 2 using f(2)
        val expectedF2 = 4.0 * a + 2.0 * b + c
        if (abs(expectedF2 - f2) > 1e-6) return null

        // Linear equation: bx + c = 0
        if (abs(a) < 1e-9) {
            if (abs(b) < 1e-9) return null
            val root = -c / b
            return buildString {
                appendLine("# Step-by-Step Linear Equation Solution")
                appendLine()
                appendLine("**Given:** `$equation`")
                appendLine()
                appendLine("### Steps")
                appendLine("1. Move all terms to one side (`LHS - RHS = 0`) to write in standard form `ax + b = 0`:")
                appendLine("   `${formatLinear(b, c)} = 0`")
                appendLine("2. Isolate the `x` term: `${formatNum(b)}x = ${formatNum(-c)}`")
                appendLine("3. Divide both sides by `${formatNum(b)}`: `x = ${formatNum(-c)} / ${formatNum(b)}`")
                appendLine()
                appendLine("### Final Answer")
                appendLine("**x = ${formatNum(root)}**")
                appendLine()
                appendLine("*Check:* Substituting `x = ${formatNum(root)}` gives `LHS - RHS = 0`.")
            }.trim()
        }

        // Quadratic equation: ax^2 + bx + c = 0
        val discriminant = b * b - 4.0 * a * c
        return buildString {
            appendLine("# Step-by-Step Quadratic Equation Solution")
            appendLine()
            appendLine("**Given:** `$equation`")
            appendLine()
            appendLine("### Steps")
            appendLine("1. Write in standard form `ax² + bx + c = 0`:")
            appendLine("   `${formatQuadratic(a, b, c)} = 0`")
            appendLine("   Here `a = ${formatNum(a)}`, `b = ${formatNum(b)}`, `c = ${formatNum(c)}`.")
            appendLine("2. Compute the discriminant `D = b² - 4ac`:")
            appendLine("   `D = (${formatNum(b)})² - 4(${formatNum(a)})(${formatNum(c)}) = ${formatNum(discriminant)}`")
            appendLine("3. Apply the quadratic formula `x = (-b ± √D) / (2a)`:")
            when {
                discriminant > 1e-9 -> {
                    val sd = sqrt(discriminant)
                    val x1 = (-b + sd) / (2.0 * a)
                    val x2 = (-b - sd) / (2.0 * a)
                    appendLine("   Since `D > 0`, there are **two distinct real roots**:")
                    appendLine("   - `x₁ = (${formatNum(-b)} + ${formatNum(sd)}) / ${formatNum(2 * a)} = ${formatNum(x1)}`")
                    appendLine("   - `x₂ = (${formatNum(-b)} - ${formatNum(sd)}) / ${formatNum(2 * a)} = ${formatNum(x2)}`")
                    appendLine()
                    appendLine("### Final Answer")
                    appendLine("**x = ${formatNum(x1)}** or **x = ${formatNum(x2)}**")
                }
                abs(discriminant) <= 1e-9 -> {
                    val x0 = -b / (2.0 * a)
                    appendLine("   Since `D = 0`, there is **one repeated real root**:")
                    appendLine("   - `x = ${formatNum(-b)} / ${formatNum(2 * a)} = ${formatNum(x0)}`")
                    appendLine()
                    appendLine("### Final Answer")
                    appendLine("**x = ${formatNum(x0)}** (repeated root)")
                }
                else -> {
                    val real = -b / (2.0 * a)
                    val imag = sqrt(abs(discriminant)) / abs(2.0 * a)
                    appendLine("   Since `D < 0`, the roots are **complex conjugates**:")
                    appendLine("   - `x = ${formatNum(real)} ± ${formatNum(imag)}i`")
                    appendLine()
                    appendLine("### Final Answer")
                    appendLine("**x = ${formatNum(real)} + ${formatNum(imag)}i** and **x = ${formatNum(real)} - ${formatNum(imag)}i**")
                }
            }
        }.trim()
    }

    private fun evalPoly(lhs: String, rhs: String, xVal: Double): Double? {
        val l = substituteX(lhs, xVal)
        val r = substituteX(rhs, xVal)
        val lv = runCatching { ExpressionParser(l).parse() }.getOrNull() ?: return null
        val rv = runCatching { ExpressionParser(r).parse() }.getOrNull() ?: return null
        val diff = lv - rv
        return if (diff.isFinite()) diff else null
    }

    private fun substituteX(expr: String, xVal: Double): String {
        val numStr = "(${formatNum(xVal)})"
        val withMul = expr
            .replace(Regex("(\\d|\\))\\s*([xX])"), "$1*$2")
            .replace(Regex("([xX])\\s*(\\d|\\()"), "$1*$2")
        return withMul.replace(Regex("[xX]"), numStr)
    }

    private fun formatLinear(b: Double, c: Double): String {
        val bPart = when {
            abs(b - 1.0) < 1e-9 -> "x"
            abs(b + 1.0) < 1e-9 -> "-x"
            else -> "${formatNum(b)}x"
        }
        return when {
            abs(c) < 1e-9 -> bPart
            c > 0 -> "$bPart + ${formatNum(c)}"
            else -> "$bPart - ${formatNum(abs(c))}"
        }
    }

    private fun formatQuadratic(a: Double, b: Double, c: Double): String = buildString {
        append(
            when {
                abs(a - 1.0) < 1e-9 -> "x²"
                abs(a + 1.0) < 1e-9 -> "-x²"
                else -> "${formatNum(a)}x²"
            }
        )
        if (abs(b) > 1e-9) {
            append(if (b > 0) " + " else " - ")
            val ab = abs(b)
            append(if (abs(ab - 1.0) < 1e-9) "x" else "${formatNum(ab)}x")
        }
        if (abs(c) > 1e-9) {
            append(if (c > 0) " + ${formatNum(c)}" else " - ${formatNum(abs(c))}")
        }
    }

    private fun formatNum(v: Double): String {
        if (!v.isFinite()) return v.toString()
        val rounded = round(v)
        return if (abs(v - rounded) < 1e-9 && abs(rounded) < 1e15) {
            rounded.toLong().toString()
        } else {
            val formatted = String.format(java.util.Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
            if (formatted == "-0") "0" else formatted
        }
    }

    private class ExpressionParser(raw: String) {
        private val input = raw
            .replace("π", Math.PI.toString())
            .replace(Regex("\\bpi\\b", RegexOption.IGNORE_CASE), Math.PI.toString())
            .replace(Regex("\\be\\b"), Math.E.toString())
            .replace(Regex("(\\d)\\s*\\("), "$1*(")
            .replace(Regex("\\)\\s*(\\d|\\()"), ")*$1")
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code || ch == '\t'.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            while (ch == ' '.code || ch == '\t'.code) nextChar()
            if (pos < input.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (abs(d) < 1e-15) throw ArithmeticException("Division by zero")
                        x /= d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = input.substring(startPos, pos).lowercase()
                val arg = parseFactor()
                x = when (func) {
                    "sqrt" -> sqrt(arg)
                    "sin" -> sin(Math.toRadians(arg))
                    "cos" -> cos(Math.toRadians(arg))
                    "tan" -> tan(Math.toRadians(arg))
                    "asin" -> Math.toDegrees(asin(arg))
                    "acos" -> Math.toDegrees(acos(arg))
                    "atan" -> Math.toDegrees(atan(arg))
                    "log" -> log10(arg)
                    "ln" -> ln(arg)
                    "abs" -> abs(arg)
                    "exp" -> exp(arg)
                    else -> throw IllegalArgumentException("Unknown function: $func")
                }
            } else {
                throw IllegalArgumentException("Unexpected char: ${if (ch >= 0) ch.toChar() else "EOF"}")
            }

            while (eat('!'.code)) {
                if (x < 0 || x > 20 || abs(x - floor(x)) > 1e-9) {
                    throw IllegalArgumentException("Invalid factorial")
                }
                var fact = 1.0
                for (i in 2..x.toInt()) fact *= i
                x = fact
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
