package com.btsoftware.launcher.system

/** Small expression parser for launcher search; supports decimals, parentheses and + - * /. */
object QuickMath {
    fun evaluate(source: String): Double? = runCatching {
        val parser = Parser(source)
        val result = parser.expression()
        parser.skipWhitespace()
        require(parser.atEnd())
        result.also { require(it.isFinite()) }
    }.getOrNull()

    fun format(source: String): String? = evaluate(source)?.let { value ->
        if (value == value.toLong().toDouble()) value.toLong().toString() else "%.8f".format(value).trimEnd('0').trimEnd('.')
    }

    private class Parser(private val text: String) {
        private var index = 0
        fun atEnd() = index >= text.length
        fun skipWhitespace() { while (!atEnd() && text[index].isWhitespace()) index++ }
        fun expression(): Double {
            var value = term()
            while (true) {
                skipWhitespace()
                value = when {
                    take('+') -> value + term()
                    take('-') -> value - term()
                    else -> return value
                }
            }
        }
        private fun term(): Double {
            var value = factor()
            while (true) {
                skipWhitespace()
                value = when {
                    take('*') -> value * factor()
                    take('/') -> { val divisor = factor(); require(divisor != 0.0); value / divisor }
                    else -> return value
                }
            }
        }
        private fun factor(): Double {
            skipWhitespace()
            if (take('+')) return factor()
            if (take('-')) return -factor()
            if (take('(')) { val value = expression(); skipWhitespace(); require(take(')')); return value }
            val start = index
            var dotSeen = false
            while (!atEnd()) {
                val c = text[index]
                if (c.isDigit()) index++ else if (c == '.' && !dotSeen) { dotSeen = true; index++ } else break
            }
            require(index > start)
            return text.substring(start, index).toDouble()
        }
        private fun take(char: Char): Boolean {
            if (!atEnd() && text[index] == char) { index++; return true }
            return false
        }
    }
}
