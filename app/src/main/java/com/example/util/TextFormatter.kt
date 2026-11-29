package com.example.util

import com.example.data.preferences.DisplaySettings

object TextFormatter {
    fun formatText(text: String, settings: DisplaySettings): String {
        if (text.isBlank()) return text

        var result = text

        // 1. If ignoreBrackets is enabled, remove all bracketed content
        if (settings.ignoreBrackets) {
            result = result.replace(Regex("""\([^\)]*\)"""), "")
            result = result.replace(Regex("""\[[^\]]*\]"""), "")
            result = result.replace(Regex("""（[^）]*）"""), "")
            result = result.replace(Regex("""［[^］]*］"""), "")
        } else if (settings.removeNumberedLists) {
            // 2. If removeNumberedLists is enabled, remove (1), (2), (3.), (1.), （1）, 1., 2., 1), 2), etc.
            result = result.replace(Regex("""(?i)(?:[\(（]\s*\d+[\.\)]?\s*[\)）]|\b\d+[\.\)])"""), "")
        }

        // 3. Always remove empty brackets () or （） or [] or ［］
        result = result.replace(Regex("""[\(（\[［]\s*[\)）\]］]"""), "")

        // 4. Clean up punctuation/whitespace artifacts
        result = result.replace(Regex("""\s+"""), " ")
        result = result.replace(Regex("""\s*,\s*,\s*"""), ", ")
        result = result.replace(Regex("""^\s*,\s*"""), "")
        result = result.replace(Regex("""\s*,\s*$"""), "")

        return result.trim()
    }
}
