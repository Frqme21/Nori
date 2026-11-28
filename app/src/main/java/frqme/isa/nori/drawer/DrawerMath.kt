package frqme.isa.nori.drawer

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

/** A safe, hand-written arithmetic evaluator for the drawer search field. */
data class MathResult(
    val expression: String,
    val value: String,
)

private sealed interface Token {
    data class Number(val value: Double) : Token
    data class Symbol(val kind: Kind) : Token {
        enum class Kind {
            PLUS, MINUS, TIMES, DIVIDE, MODULO, POWER, LPAREN, RPAREN,
        }
    }
}

/**
 * Evaluates expressions such as `24 * 15` or `= 128 / 4` without any dynamic
 * code execution. Returns null for ordinary search text.
 */
fun evaluateDrawerMath(rawQuery: String): MathResult? {
    val original = rawQuery.trim()
    // Accept a leading `=` (with or without a space) and normalize the common
    // unicode multiplication/division/minus glyphs before tokenizing.
    val withoutPrefix = original.removePrefix("=").trim()
    val expression = withoutPrefix
        .replace('×', '*')
        .replace('·', '*')
        .replace('x', '*')
        .replace('X', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .replace('–', '-')
        .filter { !it.isWhitespace() }
    if (expression.isEmpty()) return null
    if (!expression.all { it.isDigit() || it in "+-*/%^()." }) return null
    if (!expression.any { it in "+-*/%^" } || !expression.any { it.isDigit() }) return null

    val tokens = tokenize(expression) ?: return null

    return try {
        val parser = Parser(tokens)
        val value = parser.parseExpression()
        if (parser.hasMore() || value.isNaN() || value.isInfinite()) return null
        MathResult(original, format(value))
    } catch (_: ArithmeticException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

private fun tokenize(input: String): List<Token>? {
    val tokens = mutableListOf<Token>()
    var index = 0
    while (index < input.length) {
        val char = input[index]
        when {
            char.isWhitespace() -> index++
            char.isDigit() || char == '.' -> {
                val start = index
                while (index < input.length && (input[index].isDigit() || input[index] == '.')) {
                    index++
                }
                val number = input.substring(start, index).toDoubleOrNull() ?: return null
                tokens += Token.Number(number)
            }
            else -> {
                val kind = when (char) {
                    '+' -> Token.Symbol.Kind.PLUS
                    '-' -> Token.Symbol.Kind.MINUS
                    '*' -> Token.Symbol.Kind.TIMES
                    '/' -> Token.Symbol.Kind.DIVIDE
                    '%' -> Token.Symbol.Kind.MODULO
                    '^' -> Token.Symbol.Kind.POWER
                    '(' -> Token.Symbol.Kind.LPAREN
                    ')' -> Token.Symbol.Kind.RPAREN
                    else -> return null
                }
                tokens += Token.Symbol(kind)
                index++
            }
        }
    }
    return tokens
}

private class Parser(private val tokens: List<Token>) {
    private var position = 0

    fun hasMore(): Boolean = position < tokens.size

    fun parseExpression(): Double {
        var value = parseTerm()
        while (hasMore()) {
            val kind = (peek() as? Token.Symbol)?.kind ?: break
            when (kind) {
                Token.Symbol.Kind.PLUS -> {
                    consume()
                    value += parseTerm()
                }
                Token.Symbol.Kind.MINUS -> {
                    consume()
                    value -= parseTerm()
                }
                else -> break
            }
        }
        return value
    }

    private fun parseTerm(): Double {
        var value = parseUnary()
        while (hasMore()) {
            val kind = (peek() as? Token.Symbol)?.kind ?: break
            when (kind) {
                Token.Symbol.Kind.TIMES -> {
                    consume()
                    value *= parseUnary()
                }
                Token.Symbol.Kind.DIVIDE -> {
                    consume()
                    val divisor = parseUnary()
                    if (divisor == 0.0) throw ArithmeticException("division by zero")
                    value /= divisor
                }
                Token.Symbol.Kind.MODULO -> {
                    consume()
                    val divisor = parseUnary()
                    if (divisor == 0.0) throw ArithmeticException("division by zero")
                    value %= divisor
                }
                else -> break
            }
        }
        return value
    }

    private fun parseUnary(): Double {
        val kind = (peek() as? Token.Symbol)?.kind
        if (kind == Token.Symbol.Kind.PLUS) {
            consume()
            return parseUnary()
        }
        if (kind == Token.Symbol.Kind.MINUS) {
            consume()
            return -parseUnary()
        }
        return parsePower()
    }

    private fun parsePower(): Double {
        val base = parsePrimary()
        // `peek()` throws at end-of-input, so use the nullable form here.
        if ((peekOrNull() as? Token.Symbol)?.kind == Token.Symbol.Kind.POWER) {
            consume()
            return base.pow(parseUnary())
        }
        return base
    }

    private fun parsePrimary(): Double {
        val token = peekOrNull() ?: throw IllegalArgumentException("unexpected end")
        return when (token) {
            is Token.Number -> {
                consume()
                token.value
            }
            is Token.Symbol -> when (token.kind) {
                Token.Symbol.Kind.LPAREN -> {
                    consume()
                    val value = parseExpression()
                    if ((peek() as? Token.Symbol)?.kind != Token.Symbol.Kind.RPAREN) {
                        throw IllegalArgumentException("missing )")
                    }
                    consume()
                    value
                }
                else -> throw IllegalArgumentException("unexpected token")
            }
        }
    }

    private fun peek(): Token = peekOrNull() ?: throw IllegalArgumentException("unexpected end")

    private fun peekOrNull(): Token? = tokens.getOrNull(position)

    private fun consume() {
        position++
    }
}

private fun format(value: Double): String {
    if (abs(value - round(value)) < 1e-9) return round(value).toLong().toString()
    val text = String.format(Locale.US, "%.8f", value)
        .trimEnd('0')
        .trimEnd('.')
    return if (text == "-0") "0" else text
}
