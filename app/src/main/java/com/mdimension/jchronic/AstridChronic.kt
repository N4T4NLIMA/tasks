package com.mdimension.jchronic

import com.mdimension.jchronic.handlers.Handler
import com.mdimension.jchronic.repeaters.Repeater
import com.mdimension.jchronic.tags.Grabber
import com.mdimension.jchronic.tags.Ordinal
import com.mdimension.jchronic.tags.Pointer
import com.mdimension.jchronic.tags.Scalar
import com.mdimension.jchronic.tags.Separator
import com.mdimension.jchronic.tags.TimeZone
import com.mdimension.jchronic.utils.Span
import com.mdimension.jchronic.utils.Token

object AstridChronic {
    fun parse(text: String): Span? {
        val options = Options()
        // put the text into a normal format to ease scanning
        var tokens: List<Token> = preNormalize(text).split(" ")
            .dropLastWhile { it.isEmpty() }
            .map { Token(it) }
        tokens = Repeater.scan(tokens, options)
        tokens = Grabber.scan(tokens, options)
        tokens = Pointer.scan(tokens, options)
        tokens = Scalar.scan(tokens, options)
        tokens = Ordinal.scan(tokens, options)
        tokens = Separator.scan(tokens, options)
        tokens = TimeZone.scan(tokens, options)

        val span = Handler.tokensToSpan(tokens.filter { it.isTagged }, options)

        // guess a time within a span if required
        return if (options.isGuess) span?.let(::guess) else span
    }

    private fun preNormalize(text: String): String =
        replacements.fold(
            Chronic.numericizeNumbers(text.lowercase())
        ) { result, (regex, replacement) -> regex.replace(result, replacement) }

    private val replacements = listOf(
        "['\"\\.]" to "",
        "([/\\-,@])" to " $1 ",
        "\\btoday\\b" to "this day",
        "\\btomm?orr?ow\\b" to "next day",
        "\\byesterday\\b" to "last day",
        "\\bnoon\\b" to "12:00",
        "\\bmidnight\\b" to "24:00",
        "\\bbefore now\\b" to "past",
        "\\bnow\\b" to "this second",
        "\\b(ago|before)\\b" to "past",
        "\\bthis past\\b" to "last",
        "\\bthis last\\b" to "last",
        "\\b(?:in|during) the (morning)\\b" to "$1",
        "\\b(?:in the|during the|at) (afternoon|evening|night)\\b" to "$1",
        "\\btonight\\b" to "this night",
        "(?=\\w)([ap]m|oclock)\\b" to " $1",
        "\\b(hence|after|from)\\b" to "future",
    ).map { (pattern, replacement) -> Regex(pattern) to replacement }

    // DIFF: We return Span instead of Date
    private fun guess(span: Span): Span {
        val value = if (span.width > 1) span.begin + span.width / 2 else span.begin
        return Span(value, value)
    }
}
