package com.example.util

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

enum class CalculatorMode(
    val id: String,
    val label: String,
    val shortBadge: String,
    val description: String
) {
    BASIC(
        id = "basic",
        label = "Máy tính Cơ bản",
        shortBadge = "Cơ bản",
        description = "Phép tính + − × ÷ % √ với phím bấm lớn gọn gàng, phù hợp tính nhanh các câu trắc nghiệm."
    ),
    SCIENTIFIC(
        id = "scientific",
        label = "Khoa học 580VN (Toán & Lý)",
        shortBadge = "Khoa học",
        description = "Đầy đủ lượng giác sin/cos/tan/cot, logₐb, ln, log₂, tổng Sigma Σ, tích Π, tích phân ∫, đạo hàm d/dx, tổ hợp nCr/nPr cho Toán – Lý 11–12."
    ),
    CHEM_UNIT(
        id = "chem_unit",
        label = "Hoá Học & Hằng số Lý–Hoá",
        shortBadge = "Hoá & Hằng số",
        description = "Đầy đủ hàm khoa học cùng hằng số Nₐ, R, g, c, h, F, công thức nhanh pH, pOH và quy đổi mol n = V/24.79."
    );

    companion object {
        fun fromId(id: String?): CalculatorMode =
            entries.firstOrNull { it.id == id } ?: SCIENTIFIC
    }
}

object CalculatorEngine {

    private val CONSTANTS = mapOf(
        "π" to PI,
        "pi" to PI,
        "e" to Math.E,
        "Na" to 6.022e23,
        "NA" to 6.022e23,
        "R" to 8.314,
        "g" to 9.8,
        "c" to 3.0e8,
        "h" to 6.626e-34,
        "F" to 96485.33,
        "qe" to 1.602176634e-19,
        "me" to 9.1093837e-31
    )

    // Small fast AST cache so repeated evaluations / live previews do minimal allocations.
    private var cachedExprKey: String? = null
    private var cachedAst: ExprNode? = null

    fun evaluate(
        rawExpression: String,
        isDegree: Boolean = true,
        ansValue: Double = 0.0
    ): Result<Double> {
        val normalized = normalizeExpression(rawExpression)
        if (normalized.isEmpty()) {
            return Result.failure(IllegalArgumentException("Biểu thức trống"))
        }

        return runCatching {
            val ast = if (cachedExprKey == normalized && cachedAst != null) {
                cachedAst!!
            } else {
                val parser = Parser(normalized)
                val parsed = parser.parseExpression()
                if (!parser.isAtEnd()) {
                    throw IllegalArgumentException("Ký tự không hợp lệ tại vị trí ${parser.pos + 1}")
                }
                cachedExprKey = normalized
                cachedAst = parsed
                parsed
            }

            val ctx = EvalContext(isDegree = isDegree, ansValue = ansValue)
            val value = ast.eval(ctx)
            if (value.isNaN() || value.isInfinite()) {
                throw ArithmeticException("Phép tính không xác định")
            }
            value
        }
    }

    private fun normalizeExpression(raw: String): String {
        val sb = StringBuilder(raw.length + 8)
        var i = 0
        val trimmed = raw.trim()
        while (i < trimmed.length) {
            val ch = trimmed[i]
            when {
                ch.isWhitespace() -> i++
                ch == '×' -> { sb.append('*'); i++ }
                ch == '÷' -> { sb.append('/'); i++ }
                ch == '−' -> { sb.append('-'); i++ }
                ch == ';' -> { sb.append(','); i++ }
                ch == 'Σ' -> { sb.append("sigma"); i++ }
                ch == 'Π' -> { sb.append("prod"); i++ }
                ch == '∫' -> { sb.append("int"); i++ }
                ch == '∛' -> { sb.append("cbrt"); i++ }
                trimmed.startsWith("d/dx(", i, ignoreCase = true) -> {
                    sb.append("der(")
                    i += 5
                }
                trimmed.startsWith("log₂(", i) -> {
                    sb.append("log2(")
                    i += 5
                }
                trimmed.startsWith("log₁₀(", i) -> {
                    sb.append("log10(")
                    i += 6
                }
                trimmed.startsWith("logₐ(", i) -> {
                    sb.append("log(")
                    i += 5
                }
                else -> { sb.append(ch); i++ }
            }
        }
        val base = sb.toString()
        if (base.isEmpty()) return base

        // Auto-balance trailing unclosed '(' for smooth live calculation while typing
        var balance = 0
        for (idx in base.indices) {
            if (base[idx] == '(') balance++
            else if (base[idx] == ')') balance--
        }
        val last = base.last()
        return if (balance > 0 && last != '(' && last != ',' && last != '+' && last != '-' && last != '*' && last != '/' && last != '^') {
            base + ")".repeat(balance)
        } else {
            base
        }
    }

    fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Lỗi"
        val cleanZero = if (abs(value) < 1e-12) 0.0 else value
        if (cleanZero == 0.0) return "0"
        val absVal = abs(cleanZero)
        if (absVal >= 1e10 || (absVal > 0 && absVal < 1e-5)) {
            val formatted = String.format(Locale.US, "%.6e", cleanZero)
            return formatted.replace(Regex("0+e"), "e").replace(".e", "e")
        }
        val roundedLong = cleanZero.toLong()
        if (abs(cleanZero - roundedLong.toDouble()) < 1e-10) {
            return roundedLong.toString()
        }
        return String.format(Locale.US, "%.9f", cleanZero)
            .trimEnd('0')
            .trimEnd('.')
    }

    /**
     * Converts non-integer decimals into exact fraction form a/b (Casio S<=>D feel) when a clean fraction exists.
     */
    fun toFractionHint(value: Double): String? {
        if (value.isNaN() || value.isInfinite()) return null
        val absVal = abs(value)
        if (absVal < 1e-9 || absVal > 1e6) return null
        if (abs(value - value.roundToLong().toDouble()) < 1e-9) return null

        val sign = if (value < 0) "-" else ""
        var x = absVal
        var h1 = 1L; var h0 = 0L
        var k1 = 0L; var k0 = 1L
        val maxDenom = 1000L

        for (step in 0 until 18) {
            val a = floor(x).toLong()
            val h2 = a * h1 + h0
            val k2 = a * k1 + k0
            if (k2 > maxDenom) break
            h0 = h1; h1 = h2
            k0 = k1; k1 = k2
            val approx = h1.toDouble() / k1.toDouble()
            if (abs(absVal - approx) < 1e-9 && k1 > 1L) {
                return "$sign$h1/$k1"
            }
            val frac = x - a
            if (frac < 1e-12) break
            x = 1.0 / frac
        }
        return null
    }

    private class EvalContext(
        val isDegree: Boolean,
        val ansValue: Double
    ) {
        val vars: HashMap<String, Double> = HashMap(4)
    }

    private sealed interface ExprNode {
        fun eval(ctx: EvalContext): Double
    }

    private class ConstNode(private val value: Double) : ExprNode {
        override fun eval(ctx: EvalContext): Double = value
    }

    private class AnsNode : ExprNode {
        override fun eval(ctx: EvalContext): Double = ctx.ansValue
    }

    private class VarNode(private val name: String) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            return ctx.vars[name]
                ?: CONSTANTS[name]
                ?: CONSTANTS[name.lowercase()]
                ?: throw IllegalArgumentException("Biến '$name' chỉ dùng trong Σ, Π, ∫ hoặc d/dx")
        }
    }

    private class NegNode(private val inner: ExprNode) : ExprNode {
        override fun eval(ctx: EvalContext): Double = -inner.eval(ctx)
    }

    private class FactorialNode(private val inner: ExprNode) : ExprNode {
        override fun eval(ctx: EvalContext): Double = factorial(inner.eval(ctx))
    }

    private class PercentNode(private val inner: ExprNode) : ExprNode {
        override fun eval(ctx: EvalContext): Double = inner.eval(ctx) / 100.0
    }

    private class DegreeSuffixNode(private val inner: ExprNode) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            val v = inner.eval(ctx)
            return if (ctx.isDegree) v else Math.toRadians(v)
        }
    }

    private class PowIntNode(private val inner: ExprNode, private val power: Int) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            val v = inner.eval(ctx)
            return if (power == 2) v * v else v * v * v
        }
    }

    private class BinaryNode(
        private val op: Char,
        private val left: ExprNode,
        private val right: ExprNode
    ) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            val a = left.eval(ctx)
            val b = right.eval(ctx)
            return when (op) {
                '+' -> a + b
                '-' -> a - b
                '*' -> a * b
                '/' -> {
                    if (b == 0.0) throw ArithmeticException("Chia cho 0")
                    a / b
                }
                '^' -> a.pow(b)
                else -> throw IllegalArgumentException("Toán tử không hỗ trợ: $op")
            }
        }
    }

    private class FuncNode(
        private val name: String,
        private val args: List<ExprNode>
    ) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            return when (name) {
                "sin" -> {
                    requireArgs(1)
                    val a = args[0].eval(ctx)
                    sin(if (ctx.isDegree) Math.toRadians(a) else a)
                }
                "cos" -> {
                    requireArgs(1)
                    val a = args[0].eval(ctx)
                    cos(if (ctx.isDegree) Math.toRadians(a) else a)
                }
                "tan" -> {
                    requireArgs(1)
                    val a = args[0].eval(ctx)
                    tan(if (ctx.isDegree) Math.toRadians(a) else a)
                }
                "cot" -> {
                    requireArgs(1)
                    val a = args[0].eval(ctx)
                    val t = tan(if (ctx.isDegree) Math.toRadians(a) else a)
                    if (abs(t) < 1e-14) throw ArithmeticException("cot không xác định")
                    1.0 / t
                }
                "asin" -> {
                    requireArgs(1)
                    val r = asin(args[0].eval(ctx))
                    if (ctx.isDegree) Math.toDegrees(r) else r
                }
                "acos" -> {
                    requireArgs(1)
                    val r = acos(args[0].eval(ctx))
                    if (ctx.isDegree) Math.toDegrees(r) else r
                }
                "atan" -> {
                    requireArgs(1)
                    val r = atan(args[0].eval(ctx))
                    if (ctx.isDegree) Math.toDegrees(r) else r
                }
                "sinh" -> { requireArgs(1); sinh(args[0].eval(ctx)) }
                "cosh" -> { requireArgs(1); cosh(args[0].eval(ctx)) }
                "tanh" -> { requireArgs(1); tanh(args[0].eval(ctx)) }
                "ln" -> {
                    requireArgs(1)
                    val x = args[0].eval(ctx)
                    if (x <= 0.0) throw ArithmeticException("ln(x) yêu cầu x > 0")
                    ln(x)
                }
                "log10" -> {
                    requireArgs(1)
                    val x = args[0].eval(ctx)
                    if (x <= 0.0) throw ArithmeticException("log₁₀(x) yêu cầu x > 0")
                    log10(x)
                }
                "log2" -> {
                    requireArgs(1)
                    val x = args[0].eval(ctx)
                    if (x <= 0.0) throw ArithmeticException("log₂(x) yêu cầu x > 0")
                    log2(x)
                }
                "log" -> {
                    if (args.size == 1) {
                        val x = args[0].eval(ctx)
                        if (x <= 0.0) throw ArithmeticException("log(x) yêu cầu x > 0")
                        log10(x)
                    } else if (args.size == 2) {
                        val base = args[0].eval(ctx)
                        val x = args[1].eval(ctx)
                        if (base <= 0.0 || base == 1.0 || x <= 0.0) {
                            throw ArithmeticException("logₐ(b) yêu cầu 0 < a ≠ 1 và b > 0")
                        }
                        ln(x) / ln(base)
                    } else {
                        throw IllegalArgumentException("Dùng log(x) hoặc log(cơ số, x)")
                    }
                }
                "exp" -> { requireArgs(1); exp(args[0].eval(ctx)) }
                "sqrt" -> {
                    requireArgs(1)
                    val x = args[0].eval(ctx)
                    if (x < 0.0) throw ArithmeticException("Căn bậc hai số âm")
                    sqrt(x)
                }
                "cbrt" -> { requireArgs(1); cbrt(args[0].eval(ctx)) }
                "root" -> {
                    requireArgs(2)
                    val n = args[0].eval(ctx)
                    val x = args[1].eval(ctx)
                    if (n == 0.0) throw ArithmeticException("Bậc căn khác 0")
                    if (x < 0.0) {
                        val intN = n.roundToLong()
                        if (abs(n - intN) < 1e-9 && abs(intN % 2L) == 1L) {
                            -((-x).pow(1.0 / n))
                        } else {
                            throw ArithmeticException("Căn bậc chẵn số âm")
                        }
                    } else {
                        x.pow(1.0 / n)
                    }
                }
                "abs" -> { requireArgs(1); abs(args[0].eval(ctx)) }
                "floor" -> { requireArgs(1); floor(args[0].eval(ctx)) }
                "ceil" -> { requireArgs(1); ceil(args[0].eval(ctx)) }
                "round" -> { requireArgs(1); args[0].eval(ctx).roundToLong().toDouble() }
                "ph" -> {
                    requireArgs(1)
                    val x = args[0].eval(ctx)
                    if (x <= 0.0) throw ArithmeticException("[H⁺] phải > 0")
                    -log10(x)
                }
                "poh" -> {
                    requireArgs(1)
                    val x = args[0].eval(ctx)
                    if (x <= 0.0) throw ArithmeticException("[OH⁻] phải > 0")
                    -log10(x)
                }
                "ncr", "c" -> {
                    requireArgs(2)
                    val n = args[0].eval(ctx).toIntChecked("n")
                    val r = args[1].eval(ctx).toIntChecked("r")
                    if (r < 0 || n < 0 || r > n) throw ArithmeticException("nCr cần 0 ≤ r ≤ n")
                    combinations(n, r)
                }
                "npr", "p", "a" -> {
                    requireArgs(2)
                    val n = args[0].eval(ctx).toIntChecked("n")
                    val r = args[1].eval(ctx).toIntChecked("r")
                    if (r < 0 || n < 0 || r > n) throw ArithmeticException("nPr cần 0 ≤ r ≤ n")
                    permutations(n, r)
                }
                "gcd" -> {
                    requireArgs(2)
                    val a = abs(args[0].eval(ctx).toLongChecked())
                    val b = abs(args[1].eval(ctx).toLongChecked())
                    gcd(a, b).toDouble()
                }
                "lcm" -> {
                    requireArgs(2)
                    val a = abs(args[0].eval(ctx).toLongChecked())
                    val b = abs(args[1].eval(ctx).toLongChecked())
                    if (a == 0L || b == 0L) 0.0 else (a / gcd(a, b) * b).toDouble()
                }
                "min" -> {
                    if (args.isEmpty()) throw IllegalArgumentException("Thiếu đối số min")
                    args.minOf { it.eval(ctx) }
                }
                "max" -> {
                    if (args.isEmpty()) throw IllegalArgumentException("Thiếu đối số max")
                    args.maxOf { it.eval(ctx) }
                }
                else -> throw IllegalArgumentException("Hàm '$name' không hỗ trợ")
            }
        }

        private fun requireArgs(count: Int) {
            if (args.size != count) {
                throw IllegalArgumentException("Hàm $name cần $count tham số")
            }
        }
    }

    private class SigmaNode(
        private val varName: String,
        private val body: ExprNode,
        private val startNode: ExprNode,
        private val endNode: ExprNode
    ) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            val start = startNode.eval(ctx).toIntChecked("cận dưới")
            val end = endNode.eval(ctx).toIntChecked("cận trên")
            if (end < start) return 0.0
            if (end - start > 100_000) {
                throw IllegalArgumentException("Tổng Σ giới hạn tối đa 100.000 bước")
            }
            val prev = ctx.vars[varName]
            var sum = 0.0
            try {
                for (i in start..end) {
                    ctx.vars[varName] = i.toDouble()
                    sum += body.eval(ctx)
                }
            } finally {
                if (prev == null) ctx.vars.remove(varName) else ctx.vars[varName] = prev
            }
            return sum
        }
    }

    private class ProdNode(
        private val varName: String,
        private val body: ExprNode,
        private val startNode: ExprNode,
        private val endNode: ExprNode
    ) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            val start = startNode.eval(ctx).toIntChecked("cận dưới")
            val end = endNode.eval(ctx).toIntChecked("cận trên")
            if (end < start) return 1.0
            if (end - start > 10_000) {
                throw IllegalArgumentException("Tích Π giới hạn tối đa 10.000 bước")
            }
            val prev = ctx.vars[varName]
            var prod = 1.0
            try {
                for (i in start..end) {
                    ctx.vars[varName] = i.toDouble()
                    prod *= body.eval(ctx)
                }
            } finally {
                if (prev == null) ctx.vars.remove(varName) else ctx.vars[varName] = prev
            }
            return prod
        }
    }

    private class IntegralNode(
        private val varName: String,
        private val body: ExprNode,
        private val aNode: ExprNode,
        private val bNode: ExprNode
    ) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            val a = aNode.eval(ctx)
            val b = bNode.eval(ctx)
            if (a == b) return 0.0
            val n = 200 // Even step count for Composite Simpson's 1/3 rule
            val h = (b - a) / n
            val prev = ctx.vars[varName]
            try {
                ctx.vars[varName] = a
                var sum = body.eval(ctx)
                ctx.vars[varName] = b
                sum += body.eval(ctx)

                for (i in 1 until n) {
                    ctx.vars[varName] = a + i * h
                    val coeff = if (i % 2 == 0) 2.0 else 4.0
                    sum += coeff * body.eval(ctx)
                }
                return sum * h / 3.0
            } finally {
                if (prev == null) ctx.vars.remove(varName) else ctx.vars[varName] = prev
            }
        }
    }

    private class DerivNode(
        private val varName: String,
        private val body: ExprNode,
        private val x0Node: ExprNode
    ) : ExprNode {
        override fun eval(ctx: EvalContext): Double {
            val x0 = x0Node.eval(ctx)
            val h = 1e-4 * kotlin.math.max(1.0, abs(x0))
            val prev = ctx.vars[varName]
            try {
                ctx.vars[varName] = x0 - 2 * h
                val fm2 = body.eval(ctx)
                ctx.vars[varName] = x0 - h
                val fm1 = body.eval(ctx)
                ctx.vars[varName] = x0 + h
                val fp1 = body.eval(ctx)
                ctx.vars[varName] = x0 + 2 * h
                val fp2 = body.eval(ctx)
                return (fm2 - 8.0 * fm1 + 8.0 * fp1 - fp2) / (12.0 * h)
            } finally {
                if (prev == null) ctx.vars.remove(varName) else ctx.vars[varName] = prev
            }
        }
    }

    private class Parser(private val input: String) {
        var pos: Int = 0
            private set

        fun isAtEnd(): Boolean = pos >= input.length

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun consume(): Char = input[pos++]

        private fun match(ch: Char): Boolean {
            if (peek() == ch) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): ExprNode {
            var node = parseTerm()
            while (true) {
                node = when {
                    match('+') -> BinaryNode('+', node, parseTerm())
                    match('-') -> BinaryNode('-', node, parseTerm())
                    else -> return node
                }
            }
        }

        private fun parseTerm(): ExprNode {
            var node = parsePower()
            while (true) {
                node = when {
                    match('*') -> BinaryNode('*', node, parsePower())
                    match('/') -> BinaryNode('/', node, parsePower())
                    // Implicit multiplication: 2x, 2(x+1), 2π, 2sin(x), 2Σ(...)
                    peek() == '(' || peek() == 'π' || peek() == '√' || peek()?.isLetter() == true -> {
                        BinaryNode('*', node, parsePower())
                    }
                    else -> return node
                }
            }
        }

        private fun parsePower(): ExprNode {
            val base = parseUnary()
            return if (match('^')) {
                BinaryNode('^', base, parsePower())
            } else {
                base
            }
        }

        private fun parseUnary(): ExprNode {
            if (match('+')) return parseUnary()
            if (match('-')) return NegNode(parseUnary())
            return parsePostfix()
        }

        private fun parsePostfix(): ExprNode {
            var node = parsePrimary()
            while (true) {
                node = when {
                    match('!') -> FactorialNode(node)
                    match('%') -> PercentNode(node)
                    match('°') -> DegreeSuffixNode(node)
                    match('²') -> PowIntNode(node, 2)
                    match('³') -> PowIntNode(node, 3)
                    else -> return node
                }
            }
        }

        private fun parsePrimary(): ExprNode {
            val ch = peek() ?: throw IllegalArgumentException("Thiếu toán hạng")
            if (ch == '(') {
                consume()
                val inner = parseExpression()
                if (!match(')')) throw IllegalArgumentException("Thiếu dấu ')'")
                return inner
            }
            if (ch == '√') {
                consume()
                val arg = if (peek() == '(') {
                    consume()
                    val v = parseExpression()
                    if (!match(')')) throw IllegalArgumentException("Thiếu dấu ')'")
                    v
                } else {
                    parseUnary()
                }
                return FuncNode("sqrt", listOf(arg))
            }
            if (ch == 'π') {
                consume()
                return ConstNode(PI)
            }
            if (ch.isDigit() || ch == '.') {
                val start = pos
                while (peek()?.let { it.isDigit() || it == '.' } == true) {
                    consume()
                }
                if ((peek() == 'E' || peek() == 'e') &&
                    pos + 1 < input.length &&
                    (input[pos + 1].isDigit() || input[pos + 1] == '+' || input[pos + 1] == '-')
                ) {
                    consume()
                    if (peek() == '+' || peek() == '-') consume()
                    while (peek()?.isDigit() == true) consume()
                }
                val num = input.substring(start, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Số không hợp lệ")
                return ConstNode(num)
            }
            if (ch.isLetter()) {
                val start = pos
                while (peek()?.let { it.isLetterOrDigit() || it == '_' } == true) {
                    consume()
                }
                val ident = input.substring(start, pos)
                if (peek() == '(') {
                    consume()
                    val args = mutableListOf<ExprNode>()
                    if (peek() != ')') {
                        args.add(parseExpression())
                        while (match(',')) {
                            args.add(parseExpression())
                        }
                    }
                    if (!match(')')) throw IllegalArgumentException("Thiếu dấu ')' cho $ident")
                    return buildFunctionNode(ident.lowercase(Locale.ROOT), args)
                }
                if (ident.equals("ANS", ignoreCase = true)) {
                    return AnsNode()
                }
                CONSTANTS[ident]?.let { return ConstNode(it) }
                CONSTANTS[ident.lowercase(Locale.ROOT)]?.let { return ConstNode(it) }

                // Bound loop variable (like x, k, i, n, t) or e.g. constant lookup at eval time
                return VarNode(ident)
            }
            throw IllegalArgumentException("Ký tự không hợp lệ '$ch'")
        }

        private fun buildFunctionNode(name: String, args: List<ExprNode>): ExprNode {
            return when (name) {
                "sigma", "sum" -> {
                    when (args.size) {
                        3 -> SigmaNode("x", args[0], args[1], args[2])
                        4 -> {
                            val varNode = args[0] as? VarNode
                                ?: throw IllegalArgumentException("Tham số biến ở Σ phải là chữ (vd: k)")
                            // Check if SigmaNode(var, start, end, expr)
                            SigmaNode(varNode.nameSafe(), args[3], args[1], args[2])
                        }
                        else -> throw IllegalArgumentException("Dùng Σ(biểu thức x, đầu, cuối)")
                    }
                }
                "prod" -> {
                    if (args.size != 3) throw IllegalArgumentException("Dùng Π(biểu thức x, đầu, cuối)")
                    ProdNode("x", args[0], args[1], args[2])
                }
                "int" -> {
                    if (args.size != 3) throw IllegalArgumentException("Dùng ∫(biểu thức x, cận a, cận b)")
                    IntegralNode("x", args[0], args[1], args[2])
                }
                "der" -> {
                    if (args.size != 2) throw IllegalArgumentException("Dùng d/dx(biểu thức x, tại x₀)")
                    DerivNode("x", args[0], args[1])
                }
                else -> FuncNode(name, args)
            }
        }

        private fun VarNode.nameSafe(): String {
            val field = VarNode::class.java.getDeclaredField("name")
            field.isAccessible = true
            return field.get(this) as String
        }
    }

    private fun Double.toIntChecked(label: String): Int {
        val r = this.roundToLong()
        if (abs(this - r) > 1e-6 || r > Int.MAX_VALUE || r < Int.MIN_VALUE) {
            throw ArithmeticException("$label phải là số nguyên")
        }
        return r.toInt()
    }

    private fun Double.toLongChecked(): Long {
        val r = this.roundToLong()
        if (abs(this - r) > 1e-6) {
            throw ArithmeticException("Tham số phải là số nguyên")
        }
        return r
    }

    private fun factorial(n: Double): Double {
        val intVal = n.toInt()
        if (n < 0 || abs(n - intVal) > 1e-9 || intVal > 170) {
            throw ArithmeticException("Giai thừa 0..170")
        }
        var res = 1.0
        for (i in 2..intVal) res *= i
        return res
    }

    private fun combinations(n: Int, r: Int): Double {
        if (n > 1000) throw ArithmeticException("n quá lớn")
        val k = kotlin.math.min(r, n - r)
        var res = 1.0
        for (i in 1..k) {
            res = res * (n - k + i) / i
        }
        return res.roundToLong().toDouble()
    }

    private fun permutations(n: Int, r: Int): Double {
        if (n > 170) throw ArithmeticException("n quá lớn")
        var res = 1.0
        for (i in 0 until r) {
            res *= (n - i)
        }
        return res
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = a
        var y = b
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }
}
