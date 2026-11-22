package com.picaphoto.ml

import com.picaphoto.data.AssetLoader
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.abs

/**
 * Pure-Kotlin CLIP byte-level BPE tokenizer with a 77-token context window.
 * Reads standard OpenAI/MobileCLIP clip_vocab.json and clip_merges.txt assets,
 * and falls back to deterministic hash token IDs if vocab assets are absent.
 */
class ClipTokenizer(
    private val encoder: Map<String, Int>,
    private val bpeRanks: Map<Pair<String, String>, Int>,
    val isFallback: Boolean = false,
) {
    private val byteEncoder: Map<Int, Char> = buildByteToUnicode()
    private val cache = HashMap<String, String>().apply {
        put(SOT_TOKEN, SOT_TOKEN)
        put(EOT_TOKEN, EOT_TOKEN)
    }

    fun tokenize(text: String, contextLength: Int = CONTEXT_LENGTH): IntArray {
        val result = IntArray(contextLength)
        if (contextLength <= 0) return result

        val sotId = encoder[SOT_TOKEN] ?: DEFAULT_SOT_ID
        val eotId = encoder[EOT_TOKEN] ?: DEFAULT_EOT_ID
        result[0] = sotId

        val cleaned = text.trim().replace(WHITESPACE_REGEX, " ").lowercase()
        val tokens = mutableListOf<Int>()
        if (cleaned.isNotEmpty()) {
            for (match in TOKEN_PATTERN.findAll(cleaned)) {
                val piece = match.value
                val encodedWord = buildString(piece.length) {
                    for (b in piece.toByteArray(Charsets.UTF_8)) {
                        append(byteEncoder[b.toInt() and 0xFF] ?: '?')
                    }
                }
                for (bpeToken in bpe(encodedWord).split(' ')) {
                    if (bpeToken.isEmpty()) continue
                    val id = encoder[bpeToken] ?: fallbackTokenId(bpeToken)
                    tokens += id
                }
            }
        }

        val maxBody = (contextLength - 2).coerceAtLeast(0)
        val count = minOf(tokens.size, maxBody)
        for (i in 0 until count) {
            result[i + 1] = tokens[i]
        }
        if (contextLength >= 2) {
            result[count + 1] = eotId
        }
        return result
    }

    private fun bpe(token: String): String {
        cache[token]?.let { return it }
        if (token.isEmpty()) return ""

        var word = if (token.length == 1) {
            listOf("$token</w>")
        } else {
            val chars = MutableList(token.length) { idx ->
                if (idx == token.lastIndex) "${token[idx]}</w>" else token[idx].toString()
            }
            chars
        }

        if (bpeRanks.isEmpty()) {
            val joined = word.joinToString("")
            cache[token] = joined
            return joined
        }

        var pairs = getPairs(word)
        while (pairs.isNotEmpty()) {
            val bigram = pairs.minByOrNull { bpeRanks[it] ?: Int.MAX_VALUE } ?: break
            if (bigram !in bpeRanks) break

            val (first, second) = bigram
            val newWord = mutableListOf<String>()
            var i = 0
            while (i < word.size) {
                val j = word.subList(i, word.size).indexOf(first)
                if (j == -1) {
                    newWord.addAll(word.subList(i, word.size))
                    break
                }
                val matchIdx = i + j
                newWord.addAll(word.subList(i, matchIdx))
                if (matchIdx < word.size - 1 && word[matchIdx + 1] == second) {
                    newWord += (first + second)
                    i = matchIdx + 2
                } else {
                    newWord += word[matchIdx]
                    i = matchIdx + 1
                }
            }
            word = newWord
            if (word.size == 1) break
            pairs = getPairs(word)
        }

        val out = word.joinToString(" ")
        cache[token] = out
        return out
    }

    private fun getPairs(word: List<String>): Set<Pair<String, String>> {
        if (word.size < 2) return emptySet()
        val pairs = LinkedHashSet<Pair<String, String>>(word.size)
        for (i in 0 until word.size - 1) {
            pairs += (word[i] to word[i + 1])
        }
        return pairs
    }

    private fun fallbackTokenId(token: String): Int {
        // Reserve 0 (pad), 49406 (SOT), 49407 (EOT)
        return (abs(token.hashCode()) % 49000) + 1
    }

    companion object {
        const val CONTEXT_LENGTH = 77
        const val SOT_TOKEN = "<|startoftext|>"
        const val EOT_TOKEN = "<|endoftext|>"
        const val DEFAULT_SOT_ID = 49406
        const val DEFAULT_EOT_ID = 49407

        private val WHITESPACE_REGEX = Regex("\\s+")
        private val TOKEN_PATTERN = Regex(
            "<\\|startoftext\\|>|<\\|endoftext\\|>|'s|'t|'re|'ve|'m|'ll|'d|[\\p{L}]+|[\\p{N}]|[^\\s\\p{L}\\p{N}]+",
            RegexOption.IGNORE_CASE,
        )

        fun fromAssets(assetLoader: AssetLoader): ClipTokenizer {
            val vocabStream = assetLoader.openAsset(AssetLoader.CLIP_VOCAB_PATH)
            val mergesStream = assetLoader.openAsset(AssetLoader.CLIP_MERGES_PATH)
            if (vocabStream == null || mergesStream == null) {
                vocabStream?.close()
                mergesStream?.close()
                return createFallback()
            }
            return try {
                val vocabJson = vocabStream.use { it.bufferedReader(Charsets.UTF_8).readText() }
                val mergesLines = mergesStream.use {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readLines()
                }
                fromRawContent(vocabJson, mergesLines)
            } catch (_: Throwable) {
                createFallback()
            }
        }

        fun fromRawContent(vocabJson: String, mergesLines: List<String>): ClipTokenizer {
            val vocab = parseFlatJsonStringIntMap(vocabJson)
            val ranks = parseMerges(mergesLines)
            return ClipTokenizer(encoder = vocab, bpeRanks = ranks, isFallback = false)
        }

        fun createFallback(): ClipTokenizer = ClipTokenizer(
            encoder = mapOf(
                SOT_TOKEN to DEFAULT_SOT_ID,
                EOT_TOKEN to DEFAULT_EOT_ID,
            ),
            bpeRanks = emptyMap(),
            isFallback = true,
        )

        /** Parses a flat JSON object mapping token strings to integer IDs without Android org.json. */
        internal fun parseFlatJsonStringIntMap(json: String): Map<String, Int> {
            val map = HashMap<String, Int>(1024)
            var i = 0
            val n = json.length

            fun skipWs() {
                while (i < n && (json[i] == ' ' || json[i] == '\n' || json[i] == '\r' || json[i] == '\t' || json[i] == ',')) {
                    i++
                }
            }

            fun readString(): String? {
                if (i >= n || json[i] != '"') return null
                i++
                val sb = StringBuilder()
                while (i < n) {
                    val c = json[i++]
                    if (c == '"') return sb.toString()
                    if (c == '\\' && i < n) {
                        when (val esc = json[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> if (i + 4 <= n) {
                                val hex = json.substring(i, i + 4)
                                sb.append(hex.toInt(16).toChar())
                                i += 4
                            }
                            else -> sb.append(esc)
                        }
                    } else {
                        sb.append(c)
                    }
                }
                return null
            }

            while (i < n && json[i] != '{') i++
            if (i < n && json[i] == '{') i++

            while (i < n) {
                skipWs()
                if (i >= n || json[i] == '}') break
                val key = readString() ?: break
                skipWs()
                if (i < n && json[i] == ':') i++
                skipWs()
                val startNum = i
                if (i < n && json[i] == '-') i++
                while (i < n && json[i].isDigit()) i++
                val value = json.substring(startNum, i).toIntOrNull()
                if (value != null) {
                    map[key] = value
                }
            }
            return map
        }

        internal fun parseMerges(lines: List<String>): Map<Pair<String, String>, Int> {
            val ranks = HashMap<Pair<String, String>, Int>(lines.size)
            var rank = 0
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
                val parts = trimmed.split(' ')
                if (parts.size >= 2) {
                    ranks[parts[0] to parts[1]] = rank++
                }
            }
            return ranks
        }

        private fun buildByteToUnicode(): Map<Int, Char> {
            val bs = mutableListOf<Int>()
            for (c in '!'.code..'~'.code) bs += c
            for (c in '¡'.code..'¬'.code) bs += c
            for (c in '®'.code..'ÿ'.code) bs += c
            val cs = bs.toMutableList()
            var n = 0
            for (b in 0..255) {
                if (b !in bs) {
                    bs += b
                    cs += (256 + n)
                    n++
                }
            }
            val map = HashMap<Int, Char>(256)
            for (i in bs.indices) {
                map[bs[i]] = cs[i].toChar()
            }
            return map
        }
    }
}
