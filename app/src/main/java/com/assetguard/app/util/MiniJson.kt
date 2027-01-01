package com.assetguard.app.util

/** Thrown when a JSON text cannot be parsed by [MiniJson]. */
class JsonParseException(message: String) : IllegalArgumentException(message)

/**
 * Tiny dependency-free JSON writer/reader used by backup manifests and asset
 * exports. Keeping it pure Kotlin lets the exact same serialization run in JVM
 * unit tests (where Android's org.json stubs are unavailable) and on device.
 */
object MiniJson {

    /** Returns [value] as a quoted, escaped JSON string literal. */
    fun quote(value: String): String {
        val out = StringBuilder(value.length + 2)
        out.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        out.append("\\u")
                        out.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        out.append(ch)
                    }
                }
            }
        }
        out.append('"')
        return out.toString()
    }

    /**
     * Parses [text] into Map<String, Any?> / List<Any?> / String / Long /
     * Double / Boolean / null. Trailing non-whitespace content is rejected.
     */
    fun parse(text: String): Any? {
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.atEnd()) {
            throw JsonParseException("Unexpected trailing content at position ${parser.pos}")
        }
        return value
    }

    private class Parser(private val text: String) {
        var pos: Int = 0

        fun atEnd(): Boolean = pos >= text.length

        fun skipWhitespace() {
            while (pos < text.length && text[pos] in " \t\n\r") pos++
        }

        private fun peek(): Char {
            if (atEnd()) throw JsonParseException("Unexpected end of JSON input")
            return text[pos]
        }

        fun parseValue(): Any? {
            skipWhitespace()
            return when (peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> {
                    expectLiteral("true")
                    true
                }
                'f' -> {
                    expectLiteral("false")
                    false
                }
                'n' -> {
                    expectLiteral("null")
                    null
                }
                else -> parseNumber()
            }
        }

        private fun expectLiteral(literal: String) {
            if (!text.startsWith(literal, pos)) {
                throw JsonParseException("Expected '$literal' at position $pos")
            }
            pos += literal.length
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // consume '{'
            val result = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (!atEnd() && peek() == '}') {
                pos++
                return result
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') throw JsonParseException("Expected object key at position $pos")
                val key = parseString()
                skipWhitespace()
                if (atEnd() || text[pos] != ':') {
                    throw JsonParseException("Expected ':' after object key at position $pos")
                }
                pos++
                result[key] = parseValue()
                skipWhitespace()
                if (atEnd()) throw JsonParseException("Unterminated object")
                when (text[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return result
                    }
                    else -> throw JsonParseException("Expected ',' or '}' at position $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // consume '['
            val result = ArrayList<Any?>()
            skipWhitespace()
            if (!atEnd() && peek() == ']') {
                pos++
                return result
            }
            while (true) {
                result.add(parseValue())
                skipWhitespace()
                if (atEnd()) throw JsonParseException("Unterminated array")
                when (text[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return result
                    }
                    else -> throw JsonParseException("Expected ',' or ']' at position $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // consume opening quote
            val out = StringBuilder()
            while (true) {
                if (atEnd()) throw JsonParseException("Unterminated string")
                val ch = text[pos++]
                when (ch) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (atEnd()) throw JsonParseException("Unterminated escape sequence")
                        when (val esc = text[pos++]) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (pos + 4 > text.length) {
                                    throw JsonParseException("Invalid unicode escape")
                                }
                                val hex = text.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw JsonParseException("Invalid unicode escape '$hex'")
                                out.append(code.toChar())
                                pos += 4
                            }
                            else -> throw JsonParseException("Invalid escape character '$esc'")
                        }
                    }
                    else -> {
                        if (ch.code < 0x20) {
                            throw JsonParseException("Unescaped control character in string")
                        }
                        out.append(ch)
                    }
                }
            }
        }

        private fun parseNumber(): Any {
            val start = pos
            while (pos < text.length && text[pos] in "-0123456789.eE+") pos++
            if (start == pos) throw JsonParseException("Expected a JSON value at position $start")
            val token = text.substring(start, pos)
            val isFloating = token.any { it == '.' || it == 'e' || it == 'E' }
            return try {
                if (isFloating) token.toDouble() else token.toLong()
            } catch (e: NumberFormatException) {
                try {
                    token.toDouble()
                } catch (_: NumberFormatException) {
                    throw JsonParseException("Invalid number '$token'")
                }
            }
        }
    }
}
