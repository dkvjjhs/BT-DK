package com.example.braille

/**
 * Translator for Grade 1 Braille (English).
 * Converts Unicode Braille cells (U+2800 - U+28FF) into English text,
 * and converts English text into Unicode Braille for generating sample PDFs.
 */
object BrailleTranslator {

    // Number indicator: ⠼ (0x283C - dots 3, 4, 5, 6)
    private const val NUMBER_INDICATOR = '\u283C'

    // Capital indicator: ⠠ (0x2820 - dot 6)
    private const val CAPITAL_INDICATOR = '\u2820'

    // Braille cell mapping for lower case letters
    private val brailleToLetterMap = mapOf(
        '\u2801' to 'a', // ⠁ (1)
        '\u2803' to 'b', // ⠃ (12)
        '\u2809' to 'c', // ⠉ (14)
        '\u2819' to 'd', // ⠙ (145)
        '\u2811' to 'e', // ⠑ (15)
        '\u280B' to 'f', // ⠋ (124)
        '\u281B' to 'g', // ⠛ (1245)
        '\u2813' to 'h', // ⠓ (125)
        '\u280A' to 'i', // ⠊ (24)
        '\u281A' to 'j', // ⠚ (245)
        '\u2805' to 'k', // ⠅ (13)
        '\u2807' to 'l', // ⠇ (123)
        '\u280D' to 'm', // ⠍ (134)
        '\u281D' to 'n', // ⠝ (1345)
        '\u2815' to 'o', // ⠕ (135)
        '\u280F' to 'p', // ⠏ (1234)
        '\u281F' to 'q', // ⠟ (12345)
        '\u2817' to 'r', // ⠗ (1235)
        '\u280E' to 's', // ⠎ (234)
        '\u281E' to 't', // ⠞ (2345)
        '\u2825' to 'u', // ⠥ (136)
        '\u2827' to 'v', // ⠧ (1236)
        '\u283A' to 'w', // ⠺ (2456)
        '\u282D' to 'x', // ⠭ (1346)
        '\u283D' to 'y', // ⠽ (13456)
        '\u2835' to 'z'  // ⠵ (1356)
    )

    // Number mapping (follows number indicator)
    private val letterToNumberMap = mapOf(
        'a' to '1',
        'b' to '2',
        'c' to '3',
        'd' to '4',
        'e' to '5',
        'f' to '6',
        'g' to '7',
        'h' to '8',
        'i' to '9',
        'j' to '0'
    )

    // Reverse letter mapping
    private val letterToBrailleMap: Map<Char, Char> by lazy {
        brailleToLetterMap.entries.associate { (k, v) -> v to k }
    }

    // Punctuation mapping
    private val brailleToPunctuation = mapOf(
        '\u2832' to '.',  // ⠲ (256)
        '\u2802' to ',',  // ⠂ (2)
        '\u2806' to ';',  // ⠆ (23)
        '\u2812' to ':',  // ⠒ (25)
        '\u2816' to '!',  // ⠖ (235)
        '\u2826' to '?',  // ⠦ (236)
        '\u2804' to '\'', // ⠄ (3)
        '\u2824' to '-',  // ⠤ (36)
        '\u2836' to '"',  // ⠶ (2356)
        '\u2822' to '/'   // ⠢ (34)
    )

    private val punctuationToBraille = mapOf(
        '.' to '\u2832',
        ',' to '\u2802',
        ';' to '\u2806',
        ':' to '\u2812',
        '!' to '\u2816',
        '?' to '\u2826',
        '\'' to '\u2804',
        '-' to '\u2824',
        '"' to '\u2836',
        '/' to '\u2822'
    )

    /**
     * Translates a line of Braille text into English text.
     */
    fun translateBrailleToText(brailleInput: String): String {
        if (brailleInput.isBlank()) return ""

        val sb = StringBuilder()
        var isNumberMode = false
        var isCapitalNext = false
        var isCapitalWord = false

        var i = 0
        while (i < brailleInput.length) {
            val ch = brailleInput[i]

            // Check if char is empty space or standard space
            if (ch == '\u2800' || ch == ' ') {
                sb.append(' ')
                isNumberMode = false
                isCapitalNext = false
                isCapitalWord = false
                i++
                continue
            }

            // Capital indicator ⠠ (0x2820)
            if (ch == CAPITAL_INDICATOR) {
                // Check if double capital indicator ⠠⠠
                if (i + 1 < brailleInput.length && brailleInput[i + 1] == CAPITAL_INDICATOR) {
                    isCapitalWord = true
                    i += 2
                    continue
                } else {
                    isCapitalNext = true
                    i++
                    continue
                }
            }

            // Number indicator ⠼ (0x283C)
            if (ch == NUMBER_INDICATOR) {
                isNumberMode = true
                i++
                continue
            }

            // Check letter
            val letter = brailleToLetterMap[ch]
            if (letter != null) {
                if (isNumberMode) {
                    val digit = letterToNumberMap[letter]
                    if (digit != null) {
                        sb.append(digit)
                    } else {
                        isNumberMode = false
                        val finalChar = applyCapitalization(letter, isCapitalNext, isCapitalWord)
                        sb.append(finalChar)
                        isCapitalNext = false
                    }
                } else {
                    val finalChar = applyCapitalization(letter, isCapitalNext, isCapitalWord)
                    sb.append(finalChar)
                    isCapitalNext = false
                }
                i++
                continue
            }

            // Check punctuation
            val punct = brailleToPunctuation[ch]
            if (punct != null) {
                sb.append(punct)
                isNumberMode = false
                isCapitalNext = false
                i++
                continue
            }

            // Fallback for non-Braille or unmapped chars
            sb.append(ch)
            isNumberMode = false
            isCapitalNext = false
            i++
        }

        return sb.toString().trimEnd()
    }

    private fun applyCapitalization(char: Char, isCapitalNext: Boolean, isCapitalWord: Boolean): Char {
        return if (isCapitalNext || isCapitalWord) char.uppercaseChar() else char
    }

    /**
     * Translates English text into a line of Grade 1 Unicode Braille.
     */
    fun translateTextToBraille(textInput: String): String {
        if (textInput.isBlank()) return ""

        val sb = StringBuilder()
        var isNumberMode = false

        for (ch in textInput) {
            if (ch == ' ') {
                sb.append('\u2800') // Braille blank space
                isNumberMode = false
                continue
            }

            // Numbers
            if (ch.isDigit()) {
                if (!isNumberMode) {
                    sb.append(NUMBER_INDICATOR)
                    isNumberMode = true
                }
                // Map '1'-'9','0' -> 'a'-'j' -> Braille
                val letterForDigit = when (ch) {
                    '1' -> 'a'
                    '2' -> 'b'
                    '3' -> 'c'
                    '4' -> 'd'
                    '5' -> 'e'
                    '6' -> 'f'
                    '7' -> 'g'
                    '8' -> 'h'
                    '9' -> 'i'
                    '0' -> 'j'
                    else -> 'a'
                }
                sb.append(letterToBrailleMap[letterForDigit] ?: '\u2801')
                continue
            } else {
                isNumberMode = false
            }

            // Uppercase capital indicator
            if (ch.isUpperCase()) {
                sb.append(CAPITAL_INDICATOR)
                val lower = ch.lowercaseChar()
                val brailleChar = letterToBrailleMap[lower] ?: '?'
                sb.append(brailleChar)
                continue
            }

            // Lowercase letter
            if (ch.isLowerCase()) {
                val brailleChar = letterToBrailleMap[ch]
                if (brailleChar != null) {
                    sb.append(brailleChar)
                } else {
                    sb.append('?')
                }
                continue
            }

            // Punctuation
            val punctBraille = punctuationToBraille[ch]
            if (punctBraille != null) {
                sb.append(punctBraille)
                continue
            }

            // Unknown fallback
            sb.append(ch)
        }

        return sb.toString()
    }

    /**
     * Converts a 6-dot matrix mask (bits 0..5 for dots 1..6) to Unicode Braille character.
     * Dot 1: bit 0 (0x01) - Top-Left
     * Dot 2: bit 1 (0x02) - Mid-Left
     * Dot 3: bit 2 (0x04) - Bot-Left
     * Dot 4: bit 3 (0x08) - Top-Right
     * Dot 5: bit 4 (0x10) - Mid-Right
     * Dot 6: bit 5 (0x20) - Bot-Right
     */
    fun createBrailleCharFromDotMask(mask: Int): Char {
        return (0x2800 + (mask and 0xFF)).toChar()
    }
}
