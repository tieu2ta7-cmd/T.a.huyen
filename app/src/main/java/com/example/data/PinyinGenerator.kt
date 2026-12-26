package com.example.data

class PinyinGenerator(
    private val wordMap: Map<String, String>,
    private val charMap: Map<String, String>
) {
    private val punctMap = mapOf(
        '，' to ", ",
        '。' to ". ",
        '？' to "? ",
        '！' to "! ",
        '、' to ", ",
        '：' to ": ",
        '；' to "; ",
        '“' to "\"",
        '”' to "\"",
        '（' to "(",
        '）' to ")"
    )

    private val spaceBeforePunctRegex = Regex("\\s+([,.?!;:])")
    private val multiSpaceRegex = Regex("\\s{2,}")

    fun generate(zhText: String): String {
        val raw = zhText.trim()
        if (raw.isEmpty()) return ""

        wordMap[raw]?.let { return it }

        val result = mutableListOf<String>()
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            val punct = punctMap[ch]
            if (punct != null) {
                result.add(punct)
                i++
                continue
            }
            if (ch.isWhitespace()) {
                i++
                continue
            }
            var matched = false
            val maxLen = minOf(4, raw.length - i)
            for (len in maxLen downTo 2) {
                val sub = raw.substring(i, i + len)
                val mapped = wordMap[sub]
                if (mapped != null) {
                    result.add(mapped)
                    i += len
                    matched = true
                    break
                }
            }
            if (matched) continue
            result.add(charMap[ch.toString()] ?: ch.toString())
            i++
        }

        return result.joinToString(" ")
            .replace(spaceBeforePunctRegex, "$1")
            .replace(multiSpaceRegex, " ")
            .trim()
    }
}
