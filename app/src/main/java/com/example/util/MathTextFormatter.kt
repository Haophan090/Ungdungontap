package com.example.util

import android.util.LruCache

/**
 * Formats plain-text and LaTeX math, physics, chemistry, and biology tokens into crisp Unicode symbols.
 * Uses balanced-brace parsing so nested expressions like `\frac{1}{2\sqrt{x}}` never leak raw LaTeX.
 * Uses an LruCache so repeated Compose recompositions are virtually free.
 */
object MathTextFormatter {
    private val cache = LruCache<String, String>(512)

    private val SUPERSCRIPT_MAP = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '−' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ'
    )

    private val SUBSCRIPT_MAP = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '−' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
        'a' to 'ₐ', 'e' to 'ₑ', 'h' to 'ₕ', 'i' to 'ᵢ', 'j' to 'ⱼ', 'k' to 'ₖ',
        'l' to 'ₗ', 'm' to 'ₘ', 'n' to 'ₙ', 'o' to 'ₒ', 'p' to 'ₚ',
        'r' to 'ᵣ', 's' to 'ₛ', 't' to 'ₜ', 'u' to 'ᵤ', 'v' to 'ᵥ', 'x' to 'ₓ'
    )

    private val LATEX_INLINE_DOLLAR = Regex("""\$\$([\s\S]+?)\$\$|\$([^$\n]+)\$""")
    private val LATEX_PAREN = Regex("""\\\(([\s\S]+?)\\\)|\\\[([\s\S]+?)\\\]""")
    private val PLAIN_SQRT = Regex("""\bsqrt\s*\(([^()]+)\)""", RegexOption.IGNORE_CASE)
    private val SIMPLE_EXP = Regex("""(?<=[A-Za-z0-9ωΩαβγδΔθλμπρσφΦψΨητνμ∞π\)\]])\^(-?[0-9nxyi+\-]+)""")
    private val SIMPLE_SUB = Regex("""(?<=[A-Za-zωΩαβγδΔθλμπρσφΦψΨ\)])_([0-9]+|[a-z]{1,3})(?![A-Za-z0-9_])""")
    private val CHEM_FORMULA_DIGITS = Regex("""(?<![a-z])([A-Z][a-z]?)([2-9])(?=[A-Z\(\s,\.\)\]=+→⇌↑↓\-]|$)""")
    private val CHEM_ION_CHARGE_RIGHT = Regex("""\b([A-Za-z0-9₀-₉]+)\^\{?([0-9]?)([+\-])\}?(?=[\s,\.\)\]=+→⇌]|$)""")

    // Comprehensive LaTeX & STEM symbol rules (ordered carefully so longer commands match first)
    private val SYMBOL_RULES: List<Pair<Regex, String>> = listOf(
        // Spacing & sizing commands
        Regex("""\\(?:displaystyle|textstyle|scriptstyle|scriptscriptstyle|notag|nonumber|limits|nolimits)\b""") to "",
        Regex("""\\(?:left|right|bigl|bigr|Bigl|Bigr|biggl|biggr|Biggl|Biggr|big|Big|bigg|Bigg)\s*(?=[(\[{|.\\)\]}/])""") to "",
        Regex("""\\(?:left|right)\b""") to "",
        Regex("""\\(?:qquad|quad)""") to "  ",
        Regex("""\\[,;:!]""") to " ",
        Regex("""\\ """) to " ",
        Regex("""\\\{""") to "{",
        Regex("""\\\}""") to "}",
        Regex("""\\%""") to "%",
        Regex("""\\&""") to "&",
        Regex("""\\#""") to "#",
        Regex("""\\\$""") to "$",
        Regex("""\\_""") to "_",

        // Blackboard / special sets
        Regex("""\\mathbb\{R\}|\\R\b""") to "ℝ",
        Regex("""\\mathbb\{N\}|\\N\b""") to "ℕ",
        Regex("""\\mathbb\{Z\}|\\Z\b""") to "ℤ",
        Regex("""\\mathbb\{Q\}|\\Q\b""") to "ℚ",
        Regex("""\\mathbb\{C\}|\\C\b""") to "ℂ",
        Regex("""\\mathbb\{P\}""") to "ℙ",
        Regex("""\\mathbb\{E\}""") to "𝔼",
        Regex("""\\mathcal\{([A-Za-z])\}""") to "$1",

        // Greek letters (LaTeX + standalone math words)
        Regex("""\\varepsilon\b""") to "ε",
        Regex("""\\vartheta\b""") to "ϑ",
        Regex("""\\varkappa\b""") to "ϰ",
        Regex("""\\varrho\b""") to "ϱ",
        Regex("""\\varsigma\b""") to "ς",
        Regex("""\\varphi\b""") to "φ",
        Regex("""\\omega\b|\bomega\b""") to "ω",
        Regex("""\\Omega\b|\bOmega\b|\bOMEGA\b""") to "Ω",
        Regex("""\\alpha\b|\balpha\b""", RegexOption.IGNORE_CASE) to "α",
        Regex("""\\beta\b|\bbeta\b""", RegexOption.IGNORE_CASE) to "β",
        Regex("""\\gamma\b|\bgamma\b""") to "γ",
        Regex("""\\Gamma\b""") to "Γ",
        Regex("""\\delta\b|\bdelta\b""") to "δ",
        Regex("""\\Delta\b|\bDelta\b|\bDELTA\b""") to "Δ",
        Regex("""\\epsilon\b|\bepsilon\b""") to "ε",
        Regex("""\\zeta\b""") to "ζ",
        Regex("""\\eta\b""") to "η",
        Regex("""\\theta\b|\btheta\b""", RegexOption.IGNORE_CASE) to "θ",
        Regex("""\\Theta\b""") to "Θ",
        Regex("""\\iota\b""") to "ι",
        Regex("""\\kappa\b""") to "κ",
        Regex("""\\lambda\b|\blambda\b""", RegexOption.IGNORE_CASE) to "λ",
        Regex("""\\Lambda\b""") to "Λ",
        Regex("""\\mu\b|\bmicro\b(?=\s*[mgsAFVHΩ])""") to "μ",
        Regex("""\\nu\b""") to "ν",
        Regex("""\\xi\b""") to "ξ",
        Regex("""\\Xi\b""") to "Ξ",
        Regex("""\\pi\b|\bpi\b(?=\s*[\*/\+\-\)=,\.;²³√\d]|$)""") to "π",
        Regex("""\\Pi\b""") to "Π",
        Regex("""\\rho\b|\brho\b""") to "ρ",
        Regex("""\\sigma\b|\bsigma\b""") to "σ",
        Regex("""\\Sigma\b""") to "Σ",
        Regex("""\\tau\b|\btau\b""") to "τ",
        Regex("""\\upsilon\b""") to "υ",
        Regex("""\\Upsilon\b""") to "Υ",
        Regex("""\\phi\b|\bphi\b""") to "φ",
        Regex("""\\Phi\b|\bPhi\b""") to "Φ",
        Regex("""\\chi\b""") to "χ",
        Regex("""\\psi\b""") to "ψ",
        Regex("""\\Psi\b""") to "Ψ",
        Regex("""\\hbar\b""") to "ħ",
        Regex("""\\ell\b""") to "ℓ",
        Regex("""\\angstrom\b|\\AA\b""") to "Å",

        // Calculus, algebra, operators
        Regex("""\\iiint\b""") to "∭",
        Regex("""\\iint\b""") to "∬",
        Regex("""\\oint\b""") to "∮",
        Regex("""\\int\b""") to "∫",
        Regex("""\\sum\b""") to "∑",
        Regex("""\\prod\b""") to "∏",
        Regex("""\\coprod\b""") to "∐",
        Regex("""\\partial\b""") to "∂",
        Regex("""\\nabla\b""") to "∇",
        Regex("""\\infty\b|\+inf\b|\binfty\b""") to "∞",
        Regex("""-inf\b""") to "-∞",
        Regex("""\\cdots\b|\\ldots\b|\\dots\b|\\vdots\b""") to "…",
        Regex("""\\ddots\b""") to "⋱",
        Regex("""\\times\b""") to "×",
        Regex("""\\cdot\b|\\bullet\b""") to "·",
        Regex("""\\div\b""") to "÷",
        Regex("""\\pm\b|\+-""") to "±",
        Regex("""\\mp\b|-\+""") to "∓",
        Regex("""\\oplus\b""") to "⊕",
        Regex("""\\otimes\b""") to "⊗",
        Regex("""\\circ\b""") to "°",
        Regex("""\\degree\b|\^\\circ""") to "°",
        Regex("""\\prime\b""") to "′",
        Regex("""\\therefore\b""") to "∴",
        Regex("""\\because\b""") to "∵",
        Regex("""\\lfloor\b""") to "⌊",
        Regex("""\\rfloor\b""") to "⌋",
        Regex("""\\lceil\b""") to "⌈",
        Regex("""\\rceil\b""") to "⌉",
        Regex("""\\langle\b""") to "⟨",
        Regex("""\\rangle\b""") to "⟩",
        Regex("""\\Vert\b|\\\|""") to "‖",
        Regex("""\\vert\b""") to "|",
        Regex("""\\backslash\b""") to "\\",
        Regex("""\\setminus\b""") to "∖",

        // Relations
        Regex("""\\Longleftrightarrow\b|\\iff\b""") to "⇔",
        Regex("""\\Longrightarrow\b|\\implies\b""") to "⇒",
        Regex("""\\Longleftarrow\b""") to "⇐",
        Regex("""\\Leftrightarrow\b""") to "⇔",
        Regex("""\\Rightarrow\b|=>""") to "⇒",
        Regex("""\\Leftarrow\b""") to "⇐",
        Regex("""\\rightleftharpoons\b|\\leftrightharpoons\b|<->|<=>""") to "⇌",
        Regex("""\\longleftrightarrow\b|\\leftrightarrow\b""") to "↔",
        Regex("""\\longrightarrow\b|\\rightarrow\b|\\to\b|->""") to "→",
        Regex("""\\longleftarrow\b|\\leftarrow\b|<-""") to "←",
        Regex("""\\mapsto\b""") to "↦",
        Regex("""\\uparrow\b""") to "↑",
        Regex("""\\downarrow\b""") to "↓",
        Regex("""\\Uparrow\b""") to "⇑",
        Regex("""\\Downarrow\b""") to "⇓",
        Regex("""\\neq\b|\\ne\b|!=""") to "≠",
        Regex("""\\approx\b|~=""") to "≈",
        Regex("""\\simeq\b""") to "≃",
        Regex("""\\sim\b""") to "∼",
        Regex("""\\equiv\b""") to "≡",
        Regex("""\\cong\b""") to "≅",
        Regex("""\\propto\b""") to "∝",
        Regex("""\\leqslant\b|\\leq\b|\\le\b|<=""") to "≤",
        Regex("""\\geqslant\b|\\geq\b|\\ge\b|>=""") to "≥",
        Regex("""\\ll\b""") to "≪",
        Regex("""\\gg\b""") to "≫",
        Regex("""\\doteq\b""") to "≐",
        Regex("""\\triangleq\b""") to "≜",

        // Set theory & logic
        Regex("""\\notin\b""") to "∉",
        Regex("""\\in\b""") to "∈",
        Regex("""\\ni\b""") to "∋",
        Regex("""\\nsubseteq\b""") to "⊄",
        Regex("""\\subseteq\b""") to "⊆",
        Regex("""\\supseteq\b""") to "⊇",
        Regex("""\\subset\b""") to "⊂",
        Regex("""\\supset\b""") to "⊃",
        Regex("""\\cup\b|\\bigcup\b""") to "∪",
        Regex("""\\cap\b|\\bigcap\b""") to "∩",
        Regex("""\\emptyset\b|\\varnothing\b""") to "∅",
        Regex("""\\nexists\b""") to "∄",
        Regex("""\\exists\b""") to "∃",
        Regex("""\\forall\b""") to "∀",
        Regex("""\\neg\b|\\lnot\b""") to "¬",
        Regex("""\\land\b|\\wedge\b""") to "∧",
        Regex("""\\lor\b|\\vee\b""") to "∨",

        // Geometry
        Regex("""\\measuredangle\b""") to "∡",
        Regex("""\\angle\b""") to "∠",
        Regex("""\\perp\b""") to "⊥",
        Regex("""\\parallel\b""") to "∥",
        Regex("""\\triangle\b|\\bigtriangleup\b""") to "△",
        Regex("""\\square\b""") to "□",
        Regex("""\\diamond\b""") to "◇",

        // Biology & chemistry special symbols
        Regex("""\\male\b""") to "♂",
        Regex("""\\female\b""") to "♀",
        Regex("""\\permil\b""") to "‰",
        Regex("""\\celsius\b""") to "℃",
        Regex("""\\Delta\s*H\b""") to "ΔH",
        Regex("""\\Delta\s*G\b""") to "ΔG",
        Regex("""\\Delta\s*S\b""") to "ΔS",

        // Common functions
        Regex("""\\arcsin\b""") to "arcsin",
        Regex("""\\arccos\b""") to "arccos",
        Regex("""\\arctan\b""") to "arctan",
        Regex("""\\sinh\b""") to "sinh",
        Regex("""\\cosh\b""") to "cosh",
        Regex("""\\tanh\b""") to "tanh",
        Regex("""\\sin\b""") to "sin",
        Regex("""\\cos\b""") to "cos",
        Regex("""\\tan\b""") to "tan",
        Regex("""\\cot\b""") to "cot",
        Regex("""\\sec\b""") to "sec",
        Regex("""\\csc\b""") to "csc",
        Regex("""\\ln\b""") to "ln",
        Regex("""\\log\b""") to "log",
        Regex("""\\lg\b""") to "lg",
        Regex("""\\lim\b""") to "lim",
        Regex("""\\max\b""") to "max",
        Regex("""\\min\b""") to "min",
        Regex("""\\sup\b""") to "sup",
        Regex("""\\inf\b""") to "inf",
        Regex("""\\exp\b""") to "exp",
        Regex("""\\det\b""") to "det",
        Regex("""\\mod\b|\\bmod\b""") to "mod",
        Regex("""\\pmod\{([^{}]+)\}""") to "(mod $1)",

        // Units & common text shortcuts
        Regex("""\bohm\b|\bohms\b""", RegexOption.IGNORE_CASE) to "Ω",
        Regex("""\bdeg\b""", RegexOption.IGNORE_CASE) to "°",
        Regex("""\bomega0\b|\bomega_0\b""", RegexOption.IGNORE_CASE) to "ω₀"
    )

    private val STANDALONE_OMEGA_LOWER = Regex("""(?<![A-Za-zÀ-ỹ])omega(?![A-Za-zÀ-ỹ])""", RegexOption.IGNORE_CASE)
    private val DEGREE_UNIT_C = Regex("""(\d)\s*(?:oC|°\s*C)\b""")
    private val MULTI_SPACE_PUNCT = Regex("""\s+([,.;:])""")
    private val COMMON_CHEM_TOKENS = listOf(
        "H2O", "CO2", "SO4", "SO3", "SO2", "O2", "O3", "N2", "H2", "Cl2", "Br2", "I2", "F2",
        "NH3", "NH4", "CH4", "C2H4", "C2H2", "C2H6", "C2H5OH", "CH3COOH", "C6H12O6",
        "NO2", "NO3", "N2O", "CaCO3", "CaO", "Ca(OH)2", "H2SO4", "H2CO3", "H3PO4",
        "PO4", "CO3", "HCO3", "Fe2O3", "Fe3O4", "Al2O3", "CuSO4", "BaSO4", "AgCl",
        "MgCl2", "CaCl2", "AlCl3", "FeCl2", "FeCl3", "ZnCl2", "Na2CO3", "NaHCO3",
        "Na2SO4", "K2SO4", "KMnO4", "K2Cr2O7", "H2O2", "P2O5", "SiO2", "CuO", "ZnO",
        "MnO2", "Fe(OH)3", "Fe(OH)2", "Cu(OH)2", "Al(OH)3", "Mg(OH)2", "HNO3"
    )

    /**
     * Extracts a balanced `{...}` group starting at [openBraceIndex].
     * Returns pair of (innerContent, indexAfterClosingBrace) or null if unbalanced.
     */
    fun extractBraceGroup(s: String, openBraceIndex: Int): Pair<String, Int>? {
        if (openBraceIndex < 0 || openBraceIndex >= s.length || s[openBraceIndex] != '{') return null
        var depth = 0
        var i = openBraceIndex
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                i += 2
                continue
            }
            if (ch == '{') {
                depth++
            } else if (ch == '}') {
                depth--
                if (depth == 0) {
                    return s.substring(openBraceIndex + 1, i) to (i + 1)
                }
            }
            i++
        }
        return null
    }

    /**
     * Extracts an optional balanced `[...]` group starting at [openBracketIndex].
     */
    fun extractBracketGroup(s: String, openBracketIndex: Int): Pair<String, Int>? {
        if (openBracketIndex < 0 || openBracketIndex >= s.length || s[openBracketIndex] != '[') return null
        var depth = 0
        var i = openBracketIndex
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                i += 2
                continue
            }
            if (ch == '[') depth++
            else if (ch == ']') {
                depth--
                if (depth == 0) return s.substring(openBracketIndex + 1, i) to (i + 1)
            }
            i++
        }
        return null
    }

    private fun skipSpaces(s: String, start: Int): Int {
        var i = start
        while (i < s.length && s[i].isWhitespace()) i++
        return i
    }

    /**
     * Replaces balanced LaTeX commands recursively so nested structures like `\frac{1}{2\sqrt{x}}`
     * or `\ce{H2SO4}` convert cleanly with zero leftover backslashes or braces.
     */
    private fun expandBalancedCommands(input: String, depth: Int = 0): String {
        if (depth > 6 || input.indexOf('\\') < 0) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch != '\\' || i + 1 >= input.length) {
                sb.append(ch)
                i++
                continue
            }
            // Read command name
            var j = i + 1
            if (input[j].isLetter()) {
                while (j < input.length && input[j].isLetter()) j++
            } else {
                sb.append(ch)
                sb.append(input[j])
                i = j + 1
                continue
            }
            val cmd = input.substring(i + 1, j)
            val afterCmd = skipSpaces(input, j)

            when (cmd) {
                "frac", "dfrac", "tfrac", "cfrac" -> {
                    val numGroup = extractBraceGroup(input, afterCmd)
                    if (numGroup != null) {
                        val afterNum = skipSpaces(input, numGroup.second)
                        val denGroup = extractBraceGroup(input, afterNum)
                        if (denGroup != null) {
                            val num = expandBalancedCommands(numGroup.first.trim(), depth + 1)
                            val den = expandBalancedCommands(denGroup.first.trim(), depth + 1)
                            val nOut = if (num.length > 1 && num.any { it in "+−- " }) "($num)" else num
                            val dOut = if (den.length > 1 && den.any { it in "+−- " }) "($den)" else den
                            sb.append("$nOut/$dOut")
                            i = denGroup.second
                            continue
                        }
                    }
                    // Fallback for malformed \frac a b
                    sb.append(input.substring(i, j))
                    i = j
                }

                "sqrt" -> {
                    val optIdx = extractBracketGroup(input, afterCmd)
                    val bodyStart = if (optIdx != null) skipSpaces(input, optIdx.second) else afterCmd
                    val bodyGroup = extractBraceGroup(input, bodyStart)
                    if (bodyGroup != null) {
                        val body = expandBalancedCommands(bodyGroup.first.trim(), depth + 1)
                        val idxStr = optIdx?.first?.trim()?.let { toSuperscript(it) }.orEmpty()
                        if (body.length == 1) sb.append("${idxStr}√$body")
                        else sb.append("${idxStr}√($body)")
                        i = bodyGroup.second
                        continue
                    }
                    sb.append("√")
                    i = j
                }

                "binom", "dbinom", "tbinom" -> {
                    val nGroup = extractBraceGroup(input, afterCmd)
                    if (nGroup != null) {
                        val kGroup = extractBraceGroup(input, skipSpaces(input, nGroup.second))
                        if (kGroup != null) {
                            val n = expandBalancedCommands(nGroup.first.trim(), depth + 1)
                            val k = expandBalancedCommands(kGroup.first.trim(), depth + 1)
                            sb.append("C(${n}, ${k})")
                            i = kGroup.second
                            continue
                        }
                    }
                    sb.append(input.substring(i, j))
                    i = j
                }

                "text", "mathrm", "mathbf", "textbf", "mathit", "textit", "emph",
                "mathsf", "mathtt", "operatorname", "boxed", "underline", "boldsymbol" -> {
                    val g = extractBraceGroup(input, afterCmd)
                    if (g != null) {
                        val inner = expandBalancedCommands(g.first, depth + 1)
                        sb.append(inner)
                        i = g.second
                        continue
                    }
                    sb.append(input.substring(i, j))
                    i = j
                }

                "ce", "pu" -> {
                    val g = extractBraceGroup(input, afterCmd)
                    if (g != null) {
                        sb.append(formatChemExpr(g.first))
                        i = g.second
                        continue
                    }
                    sb.append(input.substring(i, j))
                    i = j
                }

                "overrightarrow", "vec" -> {
                    val g = extractBraceGroup(input, afterCmd)
                    if (g != null) {
                        val inner = expandBalancedCommands(g.first.trim(), depth + 1)
                        if (inner.length == 1) sb.append("$inner\u20D7")
                        else sb.append("→($inner)")
                        i = g.second
                        continue
                    }
                    sb.append(input.substring(i, j))
                    i = j
                }

                "overline", "bar" -> {
                    val g = extractBraceGroup(input, afterCmd)
                    if (g != null) {
                        val inner = expandBalancedCommands(g.first.trim(), depth + 1)
                        sb.append(inner.map { "$it\u0304" }.joinToString(""))
                        i = g.second
                        continue
                    }
                    sb.append(input.substring(i, j))
                    i = j
                }

                "hat" -> {
                    val g = extractBraceGroup(input, afterCmd)
                    if (g != null) {
                        val inner = expandBalancedCommands(g.first.trim(), depth + 1)
                        sb.append(if (inner.length == 1) "$inner\u0302" else "^($inner)")
                        i = g.second
                        continue
                    }
                    sb.append(input.substring(i, j))
                    i = j
                }

                "tilde" -> {
                    val g = extractBraceGroup(input, afterCmd)
                    if (g != null) {
                        val inner = expandBalancedCommands(g.first.trim(), depth + 1)
                        sb.append(if (inner.length == 1) "$inner\u0303" else "~$inner")
                        i = g.second
                        continue
                    }
                    sb.append(input.substring(i, j))
                    i = j
                }

                "xrightarrow", "xleftarrow", "xrightleftharpoons" -> {
                    val arrow = when (cmd) {
                        "xleftarrow" -> "←"
                        "xrightleftharpoons" -> "⇌"
                        else -> "→"
                    }
                    val below = extractBracketGroup(input, afterCmd)
                    val aboveStart = if (below != null) skipSpaces(input, below.second) else afterCmd
                    val above = extractBraceGroup(input, aboveStart)
                    if (above != null) {
                        val condTop = expandBalancedCommands(above.first.trim(), depth + 1)
                        val condBot = below?.first?.trim()?.let { expandBalancedCommands(it, depth + 1) }.orEmpty()
                        val condText = listOf(condTop, condBot).filter { it.isNotBlank() }.joinToString(", ")
                        sb.append(if (condText.isNotBlank()) " $arrow($condText) " else " $arrow ")
                        i = above.second
                        continue
                    }
                    sb.append(" $arrow ")
                    i = j
                }

                "color", "textcolor" -> {
                    val colorGroup = extractBraceGroup(input, afterCmd)
                    if (colorGroup != null) {
                        if (cmd == "textcolor") {
                            val bodyGroup = extractBraceGroup(input, skipSpaces(input, colorGroup.second))
                            if (bodyGroup != null) {
                                sb.append(expandBalancedCommands(bodyGroup.first, depth + 1))
                                i = bodyGroup.second
                                continue
                            }
                        }
                        i = colorGroup.second
                        continue
                    }
                    i = j
                }

                else -> {
                    sb.append(input.substring(i, j))
                    i = j
                }
            }
        }
        return sb.toString()
    }

    /** Formats mhchem `\ce{...}` chemistry notation cleanly into Unicode formulas and arrows. */
    fun formatChemExpr(raw: String): String {
        var s = raw.trim()
        s = s.replace(Regex("""<=>|<-->"""), " ⇌ ")
        s = s.replace(Regex("""->\[([^\]]*)\]\[([^\]]*)\]""")) { m ->
            val top = format(m.groupValues[1])
            val bot = format(m.groupValues[2])
            val cond = listOf(top, bot).filter { it.isNotBlank() }.joinToString(", ")
            if (cond.isNotBlank()) " →($cond) " else " → "
        }
        s = s.replace(Regex("""->\[([^\]]*)\]""")) { m ->
            val cond = format(m.groupValues[1])
            if (cond.isNotBlank()) " →($cond) " else " → "
        }
        s = s.replace("->", " → ")
        s = s.replace("<-", " ← ")
        s = s.replace("(^)", "↑").replace(" v ", "↓").replace(Regex("""\s+v(?=[,\.\)\s]|$)"""), "↓")
        s = s.replace(Regex("""\s+\^(?=[,\.\)\s]|$)"""), "↑")
        // Element subscripts (e.g., H2SO4 -> H₂SO₄)
        s = s.replace(Regex("""([A-Z][a-z]?|\))([0-9]+)""")) { m ->
            m.groupValues[1] + toSubscript(m.groupValues[2])
        }
        // Ion charges (e.g., ^2+, ^-, ^{2-})
        s = s.replace(Regex("""\^\{?([0-9]*[+\-])\}?""")) { m ->
            toSuperscript(m.groupValues[1])
        }
        s = s.replace(Regex("""\s{2,}"""), " ").trim()
        return s
    }

    private fun expandScriptsBalanced(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if ((ch == '^' || ch == '_') && i + 1 < input.length && input[i + 1] == '{') {
                val g = extractBraceGroup(input, i + 1)
                if (g != null) {
                    val inner = g.first.trim()
                    sb.append(if (ch == '^') toSuperscript(inner) else toSubscript(inner))
                    i = g.second
                    continue
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    fun format(input: String): String {
        if (input.isEmpty()) return input
        val mightNeedFormat = input.indexOf('\\') >= 0 ||
            input.indexOf('$') >= 0 ||
            input.indexOf('^') >= 0 ||
            input.indexOf('_') >= 0 ||
            input.indexOf('<') >= 0 ||
            input.indexOf('>') >= 0 ||
            input.indexOf('!') >= 0 ||
            input.indexOf('~') >= 0 ||
            input.indexOf('-') >= 0 ||
            input.indexOf('°') >= 0 ||
            input.contains("omega", ignoreCase = true) ||
            input.contains("alpha", ignoreCase = true) ||
            input.contains("beta", ignoreCase = true) ||
            input.contains("gamma", ignoreCase = true) ||
            input.contains("delta", ignoreCase = true) ||
            input.contains("theta", ignoreCase = true) ||
            input.contains("lambda", ignoreCase = true) ||
            input.contains("sqrt", ignoreCase = true) ||
            input.contains("pi", ignoreCase = true) ||
            input.contains("phi", ignoreCase = true) ||
            input.contains("ohm", ignoreCase = true) ||
            input.contains("inf", ignoreCase = true) ||
            input.contains("deg", ignoreCase = true) ||
            input.contains("oC") ||
            COMMON_CHEM_TOKENS.any { input.contains(it) }
        if (!mightNeedFormat) return input

        cache.get(input)?.let { return it }

        var s = input

        // Strip $...$, $$...$$, \(...\), \[...\] delimiters
        s = LATEX_INLINE_DOLLAR.replace(s) { m -> m.groupValues[1].ifEmpty { m.groupValues[2] } }
        s = LATEX_PAREN.replace(s) { m -> m.groupValues[1].ifEmpty { m.groupValues[2] } }

        // Expand balanced LaTeX commands FIRST (\frac{1}{2\sqrt{x}}, \sqrt{...}, \ce{...}, \text{...}, \xrightarrow...)
        s = expandBalancedCommands(s)

        // Plain sqrt(...)
        s = PLAIN_SQRT.replace(s) { m ->
            val body = m.groupValues[1].trim()
            if (body.length == 1) "√$body" else "√($body)"
        }

        // Convert Greek & operator symbols
        for ((regex, replacement) in SYMBOL_RULES) {
            s = regex.replace(s, replacement)
        }
        s = STANDALONE_OMEGA_LOWER.replace(s, "ω")
        s = DEGREE_UNIT_C.replace(s) { m -> "${m.groupValues[1]}°C" }

        // Balanced superscripts & subscripts: x^{n-1}, H_{2}O, e^{-x}
        s = expandScriptsBalanced(s)
        s = SIMPLE_EXP.replace(s) { m -> toSuperscript(m.groupValues[1]) }
        s = SIMPLE_SUB.replace(s) { m -> toSubscript(m.groupValues[1]) }

        // Common chemical formulas written without underscore (e.g., H2O -> H₂O, H2SO4 -> H₂SO₄)
        if (COMMON_CHEM_TOKENS.any { s.contains(it) }) {
            s = CHEM_FORMULA_DIGITS.replace(s) { m -> m.groupValues[1] + toSubscript(m.groupValues[2]) }
            s = CHEM_FORMULA_DIGITS.replace(s) { m -> m.groupValues[1] + toSubscript(m.groupValues[2]) }
            s = s.replace("Ca(OH)2", "Ca(OH)₂")
                .replace("Fe(OH)3", "Fe(OH)₃")
                .replace("Fe(OH)2", "Fe(OH)₂")
                .replace("Cu(OH)2", "Cu(OH)₂")
                .replace("Al(OH)3", "Al(OH)₃")
                .replace("Mg(OH)2", "Mg(OH)₂")
                .replace("C2H5OH", "C₂H₅OH")
                .replace("CH3COOH", "CH₃COOH")
                .replace("C6H12O6", "C₆H₁₂O₆")
        }
        s = CHEM_ION_CHARGE_RIGHT.replace(s) { m ->
            val base = m.groupValues[1]
            val num = m.groupValues[2]
            val sign = m.groupValues[3]
            base + toSuperscript(num + sign)
        }

        // Remove any leftover orphan `$` around formulas
        s = s.replace("$", "")

        // Clean stray spaces before punctuation
        s = MULTI_SPACE_PUNCT.replace(s, "$1")

        // Replace LaTeX line break `\\` cleanly
        s = s.replace("\\\\", "\n")

        cache.put(input, s)
        return s
    }

    fun toSuperscript(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val mapped = trimmed.map { SUPERSCRIPT_MAP[it] }
        return if (mapped.all { it != null }) mapped.joinToString("") else "^($trimmed)"
    }

    fun toSubscript(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val mapped = trimmed.map { SUBSCRIPT_MAP[it] }
        return if (mapped.all { it != null }) mapped.joinToString("") else "_$trimmed"
    }
}
