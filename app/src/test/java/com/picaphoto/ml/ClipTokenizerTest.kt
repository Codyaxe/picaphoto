package com.picaphoto.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipTokenizerTest {

    @Test
    fun encodesWithBpeMergesAndPadsTo77Tokens() {
        val vocabJson = """
            {
                "<|startoftext|>": 49406,
                "<|endoftext|>": 49407,
                "s": 10,
                "u": 11,
                "n": 12,
                "su": 20,
                "sun</w>": 30,
                "beach</w>": 40
            }
        """.trimIndent()
        val merges = listOf(
            "#version: 0.2",
            "s u",
            "su n</w>",
            "b e",
            "be a",
            "bea c",
            "beac h</w>",
        )

        val tokenizer = ClipTokenizer.fromRawContent(vocabJson, merges)
        val tokens = tokenizer.tokenize("Sun   BEACH")

        assertEquals(ClipTokenizer.CONTEXT_LENGTH, tokens.size)
        assertEquals(49406, tokens[0])
        assertEquals(30, tokens[1])
        assertEquals(40, tokens[2])
        assertEquals(49407, tokens[3])
        assertEquals(0, tokens[4])
        assertEquals(0, tokens[76])
    }

    @Test
    fun truncatesLongInputsAndAlwaysEndsWithEot() {
        val tokenizer = ClipTokenizer.createFallback()
        val longText = (1..200).joinToString(" ") { "word$it" }
        val tokens = tokenizer.tokenize(longText)

        assertEquals(ClipTokenizer.CONTEXT_LENGTH, tokens.size)
        assertEquals(ClipTokenizer.DEFAULT_SOT_ID, tokens[0])
        assertEquals(ClipTokenizer.DEFAULT_EOT_ID, tokens[ClipTokenizer.CONTEXT_LENGTH - 1])
        assertTrue(tokens[1] > 0)
    }
}
