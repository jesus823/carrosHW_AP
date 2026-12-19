package com.example.updater

/**
 * Minimal, strict JSON parser written in pure Kotlin (no org.json dependency)
 * so unit tests execute cleanly on a standard JVM.
 */
sealed interface JsonValue {
    data class JsonObject(val entries: Map<String, JsonValue>) : JsonValue {
        fun stringOrNull(key: String): String? = (entries[key] as? JsonString)?.value
        fun booleanOrNull(key: String): Boolean? = (entries[key] as? JsonBoolean)?.value
        fun numberOrNull(key: String): Double? = (entries[key] as? JsonNumber)?.value
        fun longOrNull(key: String): Long? = (entries[key] as? JsonNumber)?.value?.toLong()
        fun arrayOrNull(key: String): List<JsonValue>? = (entries[key] as? JsonArray)?.items
        fun objectOrNull(key: String): JsonObject? = entries[key] as? JsonObject
    }

    data class JsonArray(val items: List<JsonValue>) : JsonValue
    data class JsonString(val value: String) : JsonValue
    data class JsonNumber(val value: Double) : JsonValue
    data class JsonBoolean(val value: Boolean) : JsonValue
    data object JsonNull : JsonValue
}

class JsonParseException(message: String) : IllegalArgumentException(message)

object PureJsonParser {
    private const val MAX_DEPTH = 64

    fun parse(input: String): JsonValue {
        val reader = Reader(input)
        val value = reader.readValue(depth = 0)
        reader.skipWhitespace()
        if (!reader.isAtEnd) {
            throw JsonParseException("Unexpected trailing character at index ${reader.pos}")
        }
        return value
    }

    private class Reader(private val input: String) {
        var pos: Int = 0
            private set

        val isAtEnd: Boolean
            get() = pos >= input.length

        private fun peek(): Char {
            if (isAtEnd) throw JsonParseException("Unexpected end of JSON input")
            return input[pos]
        }

        private fun next(): Char {
            val ch = peek()
            pos++
            return ch
        }

        fun skipWhitespace() {
            while (pos < input.length) {
                when (input[pos]) {
                    ' ', '\t', '\r', '\n' -> pos++
                    else -> return
                }
            }
        }

        fun readValue(depth: Int): JsonValue {
            if (depth > MAX_DEPTH) {
                throw JsonParseException("JSON nesting depth exceeded $MAX_DEPTH")
            }
            skipWhitespace()
            return when (val ch = peek()) {
                '{' -> readObject(depth + 1)
                '[' -> readArray(depth + 1)
                '"' -> JsonValue.JsonString(readString())
                't' -> readLiteral("true", JsonValue.JsonBoolean(true))
                'f' -> readLiteral("false", JsonValue.JsonBoolean(false))
                'n' -> readLiteral("null", JsonValue.JsonNull)
                '-', in '0'..'9' -> readNumber()
                else -> throw JsonParseException("Unexpected character '$ch' at index $pos")
            }
        }

        private fun readObject(depth: Int): JsonValue.JsonObject {
            next() // '{'
            val entries = LinkedHashMap<String, JsonValue>()
            skipWhitespace()
            if (peek() == '}') {
                next()
                return JsonValue.JsonObject(entries)
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') {
                    throw JsonParseException("Expected object key string at index $pos")
                }
                val key = readString()
                skipWhitespace()
                if (next() != ':') {
                    throw JsonParseException("Expected ':' after key '$key' at index $pos")
                }
                val value = readValue(depth)
                entries[key] = value
                skipWhitespace()
                when (val delim = next()) {
                    ',' -> continue
                    '}' -> return JsonValue.JsonObject(entries)
                    else -> throw JsonParseException("Expected ',' or '}' in object, found '$delim' at index ${pos - 1}")
                }
            }
        }

        private fun readArray(depth: Int): JsonValue.JsonArray {
            next() // '['
            val items = ArrayList<JsonValue>()
            skipWhitespace()
            if (peek() == ']') {
                next()
                return JsonValue.JsonArray(items)
            }
            while (true) {
                items.add(readValue(depth))
                skipWhitespace()
                when (val delim = next()) {
                    ',' -> continue
                    ']' -> return JsonValue.JsonArray(items)
                    else -> throw JsonParseException("Expected ',' or ']' in array, found '$delim' at index ${pos - 1}")
                }
            }
        }

        private fun readString(): String {
            next() // '"'
            val sb = StringBuilder()
            while (true) {
                val ch = next()
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> sb.append(readEscape())
                    else -> {
                        if (ch.code < 0x20) {
                            throw JsonParseException("Unescaped control character in string at index ${pos - 1}")
                        }
                        sb.append(ch)
                    }
                }
            }
        }

        private fun readEscape(): Char {
            return when (val esc = next()) {
                '"' -> '"'
                '\\' -> '\\'
                '/' -> '/'
                'b' -> '\b'
                'f' -> '\u000C'
                'n' -> '\n'
                'r' -> '\r'
                't' -> '\t'
                'u' -> readUnicodeEscape()
                else -> throw JsonParseException("Invalid escape '\\$esc' at index ${pos - 1}")
            }
        }

        private fun readUnicodeEscape(): Char {
            if (pos + 4 > input.length) {
                throw JsonParseException("Incomplete unicode escape at index $pos")
            }
            val hex = input.substring(pos, pos + 4)
            pos += 4
            val code = hex.toIntOrNull(16)
                ?: throw JsonParseException("Invalid unicode escape '\\u$hex'")
            return code.toChar()
        }

        private fun readLiteral(expected: String, result: JsonValue): JsonValue {
            if (!input.startsWith(expected, startIndex = pos)) {
                throw JsonParseException("Expected literal '$expected' at index $pos")
            }
            pos += expected.length
            return result
        }

        private fun readNumber(): JsonValue.JsonNumber {
            val start = pos
            if (peek() == '-') next()
            if (isAtEnd) throw JsonParseException("Incomplete number at index $start")
            if (peek() == '0') {
                next()
            } else if (peek() in '1'..'9') {
                while (!isAtEnd && input[pos] in '0'..'9') pos++
            } else {
                throw JsonParseException("Invalid number at index $pos")
            }
            if (!isAtEnd && input[pos] == '.') {
                pos++
                if (isAtEnd || input[pos] !in '0'..'9') {
                    throw JsonParseException("Invalid fraction in number at index $pos")
                }
                while (!isAtEnd && input[pos] in '0'..'9') pos++
            }
            if (!isAtEnd && (input[pos] == 'e' || input[pos] == 'E')) {
                pos++
                if (!isAtEnd && (input[pos] == '+' || input[pos] == '-')) pos++
                if (isAtEnd || input[pos] !in '0'..'9') {
                    throw JsonParseException("Invalid exponent in number at index $pos")
                }
                while (!isAtEnd && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            val parsed = token.toDoubleOrNull()
                ?: throw JsonParseException("Invalid number token '$token'")
            return JsonValue.JsonNumber(parsed)
        }
    }
}
