package com.upwatch.app.domain.logic

/**
 * Parser JSON minimal tanpa dependensi Android supaya parser DoH/check-host/GitHub
 * bisa diuji murni di JVM (PRD §5: domain/logic pure Kotlin).
 * Hasil: Map<String, Any?>, List<Any?>, String, Long/Double, Boolean, null.
 */
object MiniJson {
    class ParseException(message: String) : Exception(message)

    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.value()
        parser.skipWhitespace()
        if (!parser.atEnd()) throw ParseException("Sisa karakter tak terduga di posisi ${parser.index}")
        return value
    }

    /** Escape string JSON termasuk tanda kutip pembungkus. */
    fun quote(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    private class Parser(private val text: String) {
        var index = 0

        fun atEnd(): Boolean = index >= text.length

        fun skipWhitespace() {
            while (index < text.length && text[index].isWhitespace()) index++
        }

        fun value(): Any? {
            skipWhitespace()
            if (atEnd()) throw ParseException("JSON kosong")
            return when (val ch = text[index]) {
                '{' -> obj()
                '[' -> array()
                '"' -> string()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> if (ch == '-' || ch.isDigit()) number() else throw ParseException("Karakter tak terduga '$ch' di posisi $index")
            }
        }

        private fun obj(): Map<String, Any?> {
            index++
            val out = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                index++
                return out
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') throw ParseException("Nama field harus string di posisi $index")
                val key = string()
                skipWhitespace()
                expect(':')
                out[key] = value()
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return out
                    }
                    else -> throw ParseException("Diharapkan ',' atau '}' di posisi $index")
                }
            }
        }

        private fun array(): List<Any?> {
            index++
            val out = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                index++
                return out
            }
            while (true) {
                out += value()
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return out
                    }
                    else -> throw ParseException("Diharapkan ',' atau ']' di posisi $index")
                }
            }
        }

        private fun string(): String {
            expect('"')
            val out = StringBuilder()
            while (true) {
                if (atEnd()) throw ParseException("String tidak tertutup")
                val ch = text[index++]
                when (ch) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (atEnd()) throw ParseException("Escape tidak lengkap")
                        when (val esc = text[index++]) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (index + 4 > text.length) throw ParseException("Escape unicode tidak lengkap")
                                val code = text.substring(index, index + 4).toIntOrNull(16)
                                    ?: throw ParseException("Escape unicode tidak valid")
                                out.append(code.toChar())
                                index += 4
                            }
                            else -> throw ParseException("Escape tidak dikenal: \\$esc")
                        }
                    }
                    else -> out.append(ch)
                }
            }
        }

        private fun number(): Any {
            val start = index
            if (peek() == '-') index++
            while (index < text.length && text[index].isDigit()) index++
            var isFloat = false
            if (!atEnd() && text[index] == '.') {
                isFloat = true
                index++
                while (index < text.length && text[index].isDigit()) index++
            }
            if (!atEnd() && (text[index] == 'e' || text[index] == 'E')) {
                isFloat = true
                index++
                if (!atEnd() && (text[index] == '+' || text[index] == '-')) index++
                while (index < text.length && text[index].isDigit()) index++
            }
            val raw = text.substring(start, index)
            if (raw.isEmpty() || raw == "-") throw ParseException("Angka tidak valid di posisi $start")
            return if (isFloat) raw.toDoubleOrNull() ?: throw ParseException("Angka tidak valid: $raw")
            else raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: throw ParseException("Angka tidak valid: $raw")
        }

        private fun literal(word: String, result: Any?): Any? {
            if (!text.startsWith(word, index)) throw ParseException("Literal tidak valid di posisi $index")
            index += word.length
            return result
        }

        private fun expect(ch: Char) {
            if (atEnd() || text[index] != ch) throw ParseException("Diharapkan '$ch' di posisi $index")
            index++
        }

        private fun peek(): Char? = if (atEnd()) null else text[index]
    }
}

// Helper baca hasil MiniJson dengan aman.
fun Any?.asJsonObject(): Map<String, Any?>? = this as? Map<String, Any?>

@Suppress("UNCHECKED_CAST")
fun Any?.asJsonArray(): List<Any?>? = this as? List<Any?>

fun Map<String, Any?>.jsonString(key: String): String? = this[key]?.let { if (it is String) it else it.toString() }

fun Map<String, Any?>.jsonInt(key: String): Int? = when (val v = this[key]) {
    is Number -> v.toInt()
    is String -> v.toIntOrNull()
    else -> null
}

fun Map<String, Any?>.jsonLong(key: String): Long? = when (val v = this[key]) {
    is Number -> v.toLong()
    is String -> v.toLongOrNull()
    else -> null
}

fun Map<String, Any?>.jsonDouble(key: String): Double? = when (val v = this[key]) {
    is Number -> v.toDouble()
    is String -> v.toDoubleOrNull()
    else -> null
}

fun Map<String, Any?>.jsonBoolean(key: String): Boolean? = when (val v = this[key]) {
    is Boolean -> v
    else -> null
}
