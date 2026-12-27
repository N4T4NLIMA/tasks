package org.tasks.quickadd

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

enum class TokenType { DATE, TIME, RECURRENCE, LIST, TAG, PRIORITY }

/** Trecho reconhecido no texto original, para destacar na tela. */
data class Token(val type: TokenType, val range: IntRange)

enum class Priority { HIGH, MEDIUM, LOW, NONE }

data class QuickAdd(
    val title: String,
    val date: LocalDate?,
    val time: LocalTime?,
    /** Regra RFC 5545, o formato usado pelo CalDAV. */
    val rrule: String?,
    /** Nome da lista, como está cadastrado. */
    val list: String?,
    val tags: List<String>,
    val priority: Priority?,
    val tokens: List<Token>,
)

/**
 * Entende tarefas em português e inglês. Kotlin puro, serve para Android, iOS e web.
 *
 * `#lista` (só listas existentes), `*etiqueta` ou `*(várias palavras)`, `p1`..`p4`.
 * `@pessoa` fica reservado e por enquanto continua no título.
 *
 * @param dayFirst true lê 05/01 como 5 de janeiro.
 */
class QuickAddParser(private val dayFirst: Boolean = true) {

    /**
     * @param lists nomes das listas existentes.
     * @param ignored textos que o usuário desmarcou (sem diferenciar maiúsculas).
     */
    fun parse(
        text: String,
        now: LocalDateTime,
        lists: List<String> = emptyList(),
        ignored: Set<String> = emptySet(),
    ): QuickAdd {
        val words = Regex("\\S+").findAll(text).map { Word(it.value, it.range) }.toList()
        val today = now.date
        var date: LocalDate? = null
        var time: LocalTime? = null
        var repeat: Repeat? = null
        var priority: Priority? = null
        var list: String? = null
        val tags = mutableListOf<String>()
        val tokens = mutableListOf<Token>()

        // por texto, e não por posição, para continuar valendo enquanto o título é editado
        val masked = ignored.flatMap { skip ->
            Regex("(?<!\\S)" + Regex.escape(skip) + "(?!\\S)", RegexOption.IGNORE_CASE)
                .findAll(text).map { it.range }.toList()
        }

        var i = 0
        while (i < words.size) {
            if (masked.any { words[i].range.first in it }) {
                i++
                continue
            }
            var type: TokenType? = null
            var used = 1
            val found = if (list == null) list(words, i, lists) else null
            val tag = tag(text, words, i)
            val prio = if (priority == null) PRIORITIES[words[i].norm] else null
            if (found != null) {
                list = found.value
                used = found.used
                type = TokenType.LIST
            } else if (tag != null) {
                if (tag.value !in tags) tags += tag.value
                used = tag.used
                type = TokenType.TAG
            } else if (prio != null) {
                priority = prio
                type = TokenType.PRIORITY
            }
            if (type == null && repeat == null) {
                repeat(words, i)?.let {
                    repeat = it.value
                    used = it.used
                    type = TokenType.RECURRENCE
                }
            }
            if (type == null && date == null) {
                date(words, i, today)?.let {
                    date = it.value
                    used = it.used
                    type = TokenType.DATE
                }
            }
            if (type == null && time == null) {
                time(words, i)?.let {
                    time = it.value
                    used = it.used
                    type = TokenType.TIME
                }
            }
            type?.let { tokens += Token(it, words[i].range.first..words[i + used - 1].range.last) }
            i += used
        }

        if (date == null) {
            val passed = time?.let { it <= now.time } == true
            val from = if (passed) today.plusDays(1) else today
            date = repeat?.first(from) ?: time?.let { from }
        }

        val title = tokens
            .asReversed()
            .fold(text) { acc, t -> acc.removeRange(t.range) }
            .replace(Regex("\\s+"), " ")
            .trim()

        return QuickAdd(title, date, time, repeat?.rrule, list, tags, priority, tokens)
    }

    private class Word(val raw: String, val range: IntRange) {
        val lower = raw.lowercase().trimEnd(',', ';', '.')
        /** Minúsculas e sem acentos. */
        val norm = lower.fold()
    }

    private class Match<T>(val value: T, val used: Int)

    private class Repeat(val rrule: String, val first: (LocalDate) -> LocalDate)

    private fun List<Word>.norm(i: Int): String = getOrNull(i)?.norm ?: ""

    /** Compara com as listas existentes; o nome mais longo vence. */
    private fun list(w: List<Word>, i: Int, lists: List<String>): Match<String>? {
        if (!w[i].raw.startsWith("#")) return null
        return lists
            .mapNotNull { name ->
                val parts = name.fold().split(Regex("\\s+")).filter { it.isNotEmpty() }
                val matches = parts.isNotEmpty() && parts.indices.all { k ->
                    val word = w.getOrNull(i + k)?.raw?.let { if (k == 0) it.drop(1) else it }?.fold()
                    // pontuação no fim só é descartada na última palavra
                    word == parts[k] ||
                        (k == parts.lastIndex && word?.trimEnd(',', ';', '.') == parts[k])
                }
                if (matches) Match(name, parts.size) else null
            }
            .maxByOrNull { it.used }
    }

    private fun tag(text: String, w: List<Word>, i: Int): Match<String>? {
        val raw = w[i].raw
        if (!raw.startsWith("*")) return null
        if (raw.startsWith("*(")) {
            val end = (i until w.size).firstOrNull { w[it].raw.trimEnd(',', ';', '.').endsWith(")") }
                ?: return null
            val name = text.substring(w[i].range.first + 2, w[end].range.last + 1)
                .trimEnd(',', ';', '.')
                .removeSuffix(")")
                .trim()
            return name.takeIf { it.isNotEmpty() }?.let { Match(it, end - i + 1) }
        }
        val name = raw.drop(1).trimEnd(',', ';', '.')
        // *negrito* e "2 *3" não são etiquetas
        return name.takeIf { n -> n.any { it.isLetter() } && !n.endsWith("*") }?.let { Match(it, 1) }
    }

    // ---------- repetição ----------

    private fun repeat(w: List<Word>, i: Int): Match<Repeat>? {
        val a = w.norm(i)
        SINGLE_REPEATS[a]?.let { return Match(every(it, 1), 1) }

        if (a == "a" && w.norm(i + 1) == "cada" || a == "every") {
            val start = if (a == "a") i + 2 else i + 1
            val n = w.norm(start).toIntOrNull()
            val unit = UNITS[w.norm(if (n == null) start else start + 1)]
            if (unit != null && (n == null || n in 1..999)) {
                val end = if (n == null) start else start + 1
                return Match(every(unit, n ?: 1), end - i + 1)
            }
        }

        val prefix = when {
            a == "todo" || a == "toda" || a == "every" -> 1
            (a == "todos" && w.norm(i + 1) == "os") || (a == "todas" && w.norm(i + 1) == "as") -> 2
            else -> return null
        }
        val next = w.norm(i + prefix)
        if (next == "dia" || next == "dias" || next == "day") {
            val after = w.norm(i + prefix + 1)
            if (after == "util" || after == "uteis") return Match(weekdays(), prefix + 2)
            val day = after.toIntOrNull()
            if (next == "dia" && day != null && day in 1..31) {
                val rule = Repeat("FREQ=MONTHLY;BYMONTHDAY=$day") { nextDayOfMonth(it, day) }
                return Match(rule, prefix + 2)
            }
            return Match(every(DateTimeUnit.DAY, 1), prefix + 1)
        }
        if (next == "weekday") return Match(weekdays(), prefix + 1)
        weekday(next.removeSuffix("s"))?.let { day ->
            val rule = Repeat("FREQ=WEEKLY;BYDAY=${day.name.take(2)}") { onOrAfter(it, day) }
            return Match(rule, prefix + 1)
        }
        return UNITS[next]?.let { Match(every(it, 1), prefix + 1) }
    }

    private fun every(unit: DateTimeUnit, n: Int): Repeat {
        val freq = when (unit) {
            DateTimeUnit.DAY -> "DAILY"
            DateTimeUnit.WEEK -> "WEEKLY"
            DateTimeUnit.MONTH -> "MONTHLY"
            else -> "YEARLY"
        }
        return Repeat("FREQ=$freq" + if (n > 1) ";INTERVAL=$n" else "") { it }
    }

    private fun weekdays() = Repeat("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR") { from ->
        var d = from
        while (d.dayOfWeek.isoDayNumber > 5) d = d.plusDays(1)
        d
    }

    // ---------- data ----------

    private fun date(w: List<Word>, i: Int, today: LocalDate): Match<LocalDate>? {
        val a = w.norm(i)
        val b = w.norm(i + 1)
        when {
            a == "hoje" || a == "today" -> return Match(today, 1)
            a == "amanha" || a == "tomorrow" || a == "tmr" -> return Match(today.plusDays(1), 1)
            a == "depois" && b == "de" && w.norm(i + 2) == "amanha" -> return Match(today.plusDays(2), 3)
            (a == "semana" && b == "que" && w.norm(i + 2) == "vem") ->
                return Match(nextWeek(today), 3)
            (a == "proxima" && b == "semana") || (a == "next" && b == "week") ->
                return Match(nextWeek(today), 2)
            (a == "mes" && b == "que" && w.norm(i + 2) == "vem") ->
                return Match(today.plus(1, DateTimeUnit.MONTH), 3)
            (a == "proximo" && b == "mes") || (a == "next" && b == "month") ->
                return Match(today.plus(1, DateTimeUnit.MONTH), 2)
        }

        // daqui a 3 dias / em 2 semanas / in 1 month
        val start = when {
            a == "daqui" && b == "a" -> i + 2
            a == "em" || a == "in" -> i + 1
            else -> -1
        }
        if (start >= 0) {
            val n = w.norm(start).toIntOrNull()
            val unit = UNITS[w.norm(start + 1)]
            if (n != null && n in 0..999 && unit != null) {
                return Match(today.plus(n, unit as DateTimeUnit.DateBased), start - i + 2)
            }
        }

        numericDate(a, today)?.let { return Match(it, 1) }

        // dia 15
        if (a == "dia") {
            val day = b.toIntOrNull()
            if (day != null && day in 1..31) {
                if (w.norm(i + 2) == "de" && MONTHS[w.norm(i + 3)] != null) {
                    return monthDate(w, i + 3, day, today)?.let { Match(it.value, it.used + 3) }
                }
                return Match(nextDayOfMonth(today, day), 2)
            }
        }
        // 15 de janeiro / 15 january
        a.toIntOrNull()?.let { day ->
            val m = if (b == "de") i + 2 else i + 1
            if (MONTHS[w.norm(m)] != null) {
                return monthDate(w, m, day, today)?.let { Match(it.value, it.used + m - i) }
            }
        }
        // january 15 / jan 15
        MONTHS[a]?.let { month ->
            val day = b.removeSuffix("th").removeSuffix("st").removeSuffix("nd").removeSuffix("rd")
                .toIntOrNull() ?: return@let
            return upcoming(day, month, null, today)?.let { Match(it, 2) }
        }

        return weekdayDate(w, i, today)
    }

    private fun monthDate(w: List<Word>, m: Int, day: Int, today: LocalDate): Match<LocalDate>? {
        val month = MONTHS.getValue(w.norm(m))
        val year = if (w.norm(m + 1) == "de") {
            w.norm(m + 2).toIntOrNull()?.takeIf { it in 2000..2100 }
        } else null
        return upcoming(day, month, year, today)?.let { Match(it, if (year == null) 1 else 3) }
    }

    private fun numericDate(s: String, today: LocalDate): LocalDate? {
        val m = Regex("(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}|\\d{2}))?").matchEntire(s) ?: return null
        val (x, y, z) = m.destructured
        val day = if (dayFirst) x.toInt() else y.toInt()
        val month = if (dayFirst) y.toInt() else x.toInt()
        val year = z.toIntOrNull()?.let { if (it < 100) 2000 + it else it }
        return upcoming(day, month, year, today)
    }

    private fun weekdayDate(w: List<Word>, i: Int, today: LocalDate): Match<LocalDate>? {
        val a = w.norm(i)
        val prefixed = a in WEEKDAY_PREFIXES
        val at = if (prefixed) i + 1 else i
        val name = w.norm(at)
        val day = weekday(name) ?: return null
        // "segunda", "quarta" etc. também são ordinais: só valem com contexto.
        if (!prefixed && name in AMBIGUOUS) {
            val next = w.getOrNull(at + 1)
            val isContext = next == null || next.raw[0] in "#*@!" || time(w, at + 1) != null ||
                PRIORITIES.containsKey(next.norm)
            if (!isContext) return null
        }
        return Match(onOrAfter(today.plusDays(1), day), at - i + 1)
    }

    // ---------- hora ----------

    private fun time(w: List<Word>, i: Int): Match<LocalTime>? {
        val first = w.getOrNull(i) ?: return null
        // "às 9" vale; "as 3 caixas" não.
        val strong = first.lower == "às" || first.norm == "at"
        val prefixed = strong || first.norm == "as"
        val at = if (prefixed) i + 1 else i
        val s = w.norm(at)

        var hour: Int
        var minute = 0
        var suffix = ""
        var bare = false
        if (s == "meio-dia" || s == "noon") {
            hour = 12
        } else if (s == "meia-noite" || s == "midnight") {
            hour = 0
        } else {
            val m = Regex("(\\d{1,2})(?:(:|h)(\\d{2})?)?(am|pm)?").matchEntire(s) ?: return null
            hour = m.groupValues[1].toInt()
            minute = m.groupValues[3].toIntOrNull() ?: 0
            suffix = m.groupValues[4]
            bare = m.groupValues[2].isEmpty() && suffix.isEmpty()
        }
        var used = at - i + 1

        if (suffix.isEmpty() && w.norm(at + 1) in setOf("am", "pm")) {
            suffix = w.norm(at + 1)
            used++
            bare = false
        }
        val period = w.norm(at + 2).takeIf { w.norm(at + 1) == "da" || w.norm(at + 1) == "de" }
        if (period in setOf("manha", "tarde", "noite")) {
            if (period != "manha") suffix = "pm" else suffix = "am"
            used += 2
            bare = false
        }
        if (bare && !strong) return null
        if (suffix.isNotEmpty()) {
            if (hour !in 1..12) return null
            hour = hour % 12 + if (suffix == "pm") 12 else 0
        }
        if (hour !in 0..23 || minute !in 0..59) return null
        return Match(LocalTime(hour, minute), used)
    }

    // ---------- calendário ----------

    private fun LocalDate.plusDays(n: Int) = plus(n, DateTimeUnit.DAY)

    private fun dateOrNull(year: Int, month: Int, day: Int): LocalDate? =
        try {
            LocalDate(year, month, day)
        } catch (e: IllegalArgumentException) {
            null
        }

    /** Sem ano, usa a próxima ocorrência (29/02 pode estar a anos de distância). */
    private fun upcoming(day: Int, month: Int, year: Int?, today: LocalDate): LocalDate? =
        if (year != null) {
            dateOrNull(year, month, day)
        } else {
            (today.year..today.year + 8).firstNotNullOfOrNull { y ->
                dateOrNull(y, month, day)?.takeIf { it >= today }
            }
        }

    private fun nextDayOfMonth(from: LocalDate, day: Int): LocalDate {
        var month = LocalDate(from.year, from.month, 1)
        while (true) {
            val d = dateOrNull(month.year, month.month.ordinal + 1, day)
            if (d != null && d >= from) return d
            month = month.plus(1, DateTimeUnit.MONTH)
        }
    }

    private fun onOrAfter(from: LocalDate, day: DayOfWeek) =
        from.plusDays((day.isoDayNumber - from.dayOfWeek.isoDayNumber + 7) % 7)

    private fun nextWeek(today: LocalDate) = onOrAfter(today.plusDays(1), DayOfWeek.MONDAY)

    private fun weekday(s: String): DayOfWeek? = WEEKDAYS[s.removeSuffix("-feira")]

    private companion object {
        // p1..p4 como no Todoist; !1..!3 como o Tasks já faz (!1 é a mais baixa).
        val PRIORITIES = mapOf(
            "p1" to Priority.HIGH, "p2" to Priority.MEDIUM, "p3" to Priority.LOW,
            "p4" to Priority.NONE, "!1" to Priority.LOW, "!2" to Priority.MEDIUM,
            "!3" to Priority.HIGH, "!" to Priority.LOW, "!!" to Priority.MEDIUM,
            "!!!" to Priority.HIGH,
        )

        val WEEKDAYS = mapOf(
            "segunda" to DayOfWeek.MONDAY, "terca" to DayOfWeek.TUESDAY,
            "quarta" to DayOfWeek.WEDNESDAY, "quinta" to DayOfWeek.THURSDAY,
            "sexta" to DayOfWeek.FRIDAY, "sabado" to DayOfWeek.SATURDAY,
            "domingo" to DayOfWeek.SUNDAY, "monday" to DayOfWeek.MONDAY,
            "tuesday" to DayOfWeek.TUESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
            "thursday" to DayOfWeek.THURSDAY, "friday" to DayOfWeek.FRIDAY,
            "saturday" to DayOfWeek.SATURDAY, "sunday" to DayOfWeek.SUNDAY,
        )
        val AMBIGUOUS = setOf("segunda", "quarta", "quinta", "sexta")
        val WEEKDAY_PREFIXES = setOf("na", "no", "proxima", "proximo", "next", "on")

        val MONTHS: Map<String, Int> = listOf(
            "janeiro jan january", "fevereiro fev february feb", "marco march mar",
            "abril abr april apr", "maio may", "junho jun june", "julho jul july",
            "agosto ago august aug", "setembro set september sep",
            "outubro out october oct", "novembro nov november", "dezembro dez december dec",
        ).flatMapIndexed { i, names -> names.split(" ").map { it to i + 1 } }
            .toMap()
            // "mar", "set", "out" são palavras comuns: só os nomes completos.
            .filterKeys { it !in setOf("mar", "set", "out", "ago") }

        val UNITS: Map<String, DateTimeUnit> = buildMap {
            listOf("dia", "dias", "day", "days").forEach { put(it, DateTimeUnit.DAY) }
            listOf("semana", "semanas", "week", "weeks").forEach { put(it, DateTimeUnit.WEEK) }
            listOf("mes", "meses", "month", "months").forEach { put(it, DateTimeUnit.MONTH) }
            listOf("ano", "anos", "year", "years").forEach { put(it, DateTimeUnit.YEAR) }
        }

        val SINGLE_REPEATS = mapOf(
            "diariamente" to DateTimeUnit.DAY, "daily" to DateTimeUnit.DAY,
            "semanalmente" to DateTimeUnit.WEEK, "weekly" to DateTimeUnit.WEEK,
            "mensalmente" to DateTimeUnit.MONTH, "monthly" to DateTimeUnit.MONTH,
            "anualmente" to DateTimeUnit.YEAR, "yearly" to DateTimeUnit.YEAR,
        )
    }
}

private const val ACCENTS = "áàâãéêíóôõúüç"
private const val PLAIN = "aaaaeeiooouuc"

private fun String.fold(): String = lowercase()
    .map { c -> ACCENTS.indexOf(c).let { if (it < 0) c else PLAIN[it] } }
    .joinToString("")
