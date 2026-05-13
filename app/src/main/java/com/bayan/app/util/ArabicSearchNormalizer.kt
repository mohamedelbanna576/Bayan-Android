package com.bayan.app.util

import java.util.Locale

private val ArabicMarksRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
private val AlefRegex = Regex("[إأآٱا]")
private val WhitespaceRegex = Regex("\\s+")

fun String.normalizeArabicSearch(): String {
    return trim()
        .replace(ArabicMarksRegex, "")
        .replace("ـ", "")
        .replace(AlefRegex, "ا")
        .replace('ى', 'ي')
        .replace('ؤ', 'و')
        .replace('ئ', 'ي')
        .replace('ة', 'ه')
        .replace(WhitespaceRegex, " ")
        .lowercase(Locale.ROOT)
}
