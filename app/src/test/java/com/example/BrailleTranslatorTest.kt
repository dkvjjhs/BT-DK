package com.example

import com.example.braille.BrailleTranslator
import org.junit.Assert.assertEquals
import org.junit.Test

class BrailleTranslatorTest {

    @Test
    fun testBrailleToTextTranslation_simpleWords() {
        // "⠞⠓⠊⠎ ⠊⠎ ⠁ ⠞⠑⠎⠞" -> "this is a test"
        val brailleInput = "⠞⠓⠊⠎ ⠊⠎ ⠁ ⠞⠑⠎⠞"
        val translated = BrailleTranslator.translateBrailleToText(brailleInput)
        assertEquals("this is a test", translated)
    }

    @Test
    fun testBrailleToTextTranslation_withCapitalization() {
        // "⠠⠓⠑⠇⠇⠕" -> "Hello"
        val brailleInput = "⠠⠓⠑⠇⠇⠕"
        val translated = BrailleTranslator.translateBrailleToText(brailleInput)
        assertEquals("Hello", translated)
    }

    @Test
    fun testBrailleToTextTranslation_withNumbers() {
        // "⠼⠁⠃⠉" -> "123"
        val brailleInput = "⠼⠁⠃⠉"
        val translated = BrailleTranslator.translateBrailleToText(brailleInput)
        assertEquals("123", translated)
    }

    @Test
    fun testReverseTranslation_TextToBrailleAndBack() {
        val originalText = "Hello World"
        val braille = BrailleTranslator.translateTextToBraille(originalText)
        val convertedBack = BrailleTranslator.translateBrailleToText(braille)
        assertEquals(originalText, convertedBack)
    }
}
