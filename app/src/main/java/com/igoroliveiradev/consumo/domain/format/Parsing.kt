package com.igoroliveiradev.consumo.domain.format

import java.math.BigDecimal
import java.text.NumberFormat

/**
 * Parsing e máscara de entradas do formulário. Porta de `parseMoney`/`parseConsumption`
 * (`kitnetapp/src/engine/validations.ts`) e `maskMoneyInput` (`src/utils/format.ts`).
 * Onde o original devolve `NaN`, aqui o retorno é `null`.
 */

private val CURRENCY_PREFIX = Regex("""R\$[\s ]?""")
private val NON_DIGITS = Regex("""\D""")

/** "R$ 1.234,56" → 1234.56. Pontos são milhar; a primeira vírgula é o decimal. */
fun parseMoney(value: String): Double? {
    val stripped = value
        .replace(CURRENCY_PREFIX, "")
        .replace(".", "")
        .replaceFirst(",", ".")
        .trim()
    if (stripped.isEmpty()) return null
    return stripped.toFiniteDoubleOrNull()
}

/** "45.5" ou "45,5" → 45.5. Com vírgula, pontos são separador de milhar ("1.234,5" → 1234.5). */
fun parseConsumption(value: String): Double? {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return null
    val normalized = if (trimmed.contains(',')) {
        trimmed.replace(".", "").replaceFirst(",", ".")
    } else {
        trimmed
    }
    return normalized.toFiniteDoubleOrNull()
}

/**
 * Máscara BRL enquanto digita: só os dígitos contam, lidos como centavos.
 * "43790" → "R$ 437,90"; sem dígitos diferentes de zero → "".
 */
fun maskMoneyInput(text: String): String {
    val digits = text.replace(NON_DIGITS, "").trimStart('0')
    if (digits.isEmpty()) return ""
    val nf = NumberFormat.getCurrencyInstance(PT_BR).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return nf.format(BigDecimal(digits).movePointLeft(2)).replace(' ', ' ')
}

private fun String.toFiniteDoubleOrNull(): Double? {
    // Number() do JS não aceita "NaN"/"Infinity" como válidos aqui (o original filtra isFinite),
    // nem sufixos de tipo do Kotlin/Java como "1f" ou "2d".
    if (any { it.isLetter() && it != 'e' && it != 'E' }) return null
    return toDoubleOrNull()?.takeIf { it.isFinite() }
}
