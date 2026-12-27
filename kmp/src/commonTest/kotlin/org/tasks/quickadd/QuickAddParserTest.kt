package org.tasks.quickadd

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuickAddParserTest {
    // sábado, 14:10
    private val now = LocalDateTime(2026, 12, 26, 14, 10)
    private val lists = listOf("casa", "Trabalho", "Casa nova", "Amanhã")
    private fun parse(s: String) = QuickAddParser().parse(s, now, lists)
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)

    private fun check(
        input: String, title: String, date: LocalDate? = null,
        time: LocalTime? = null, rrule: String? = null,
    ) {
        val r = parse(input)
        assertEquals(title, r.title, input)
        assertEquals(date, r.date, input)
        assertEquals(time, r.time, input)
        assertEquals(rrule, r.rrule, input)
    }

    @Test fun exemploCompleto() {
        val r = parse("Pagar aluguel todo dia 5 às 9h #casa !1")
        assertEquals("Pagar aluguel", r.title)
        assertEquals(d(2027, 1, 5), r.date)
        assertEquals(LocalTime(9, 0), r.time)
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=5", r.rrule)
        assertEquals("casa", r.list)
        assertEquals(Priority.LOW, r.priority)
        assertEquals(4, r.tokens.size)
    }

    @Test fun datasRelativas() {
        check("Ligar amanhã", "Ligar", d(2026, 12, 27))
        check("Ligar depois de amanhã", "Ligar", d(2026, 12, 28))
        check("Revisar daqui a 3 dias", "Revisar", d(2026, 12, 29))
        check("Revisar em 2 semanas", "Revisar", d(2027, 1, 9))
        check("Planejar semana que vem", "Planejar", d(2026, 12, 28))
        check("Call tomorrow at 5pm", "Call", d(2026, 12, 27), LocalTime(17, 0))
    }

    @Test fun datasAbsolutas() {
        check("Viagem 15/01", "Viagem", d(2027, 1, 15))
        check("Viagem 15 de janeiro", "Viagem", d(2027, 1, 15))
        check("Viagem dia 3 de março de 2028", "Viagem", d(2028, 3, 3))
        check("Trip jan 15th", "Trip", d(2027, 1, 15))
        check("Boleto dia 31", "Boleto", d(2026, 12, 31))
        check("Festa 29/02", "Festa", d(2028, 2, 29))
        check("Erro 31/02", "Erro 31/02")
        assertEquals(d(2027, 1, 5), QuickAddParser(dayFirst = false).parse("x 1/5", now).date)
    }

    @Test fun diasDaSemana() {
        check("Reunião sexta", "Reunião", d(2027, 1, 1))
        check("Reunião na segunda às 10", "Reunião", d(2026, 12, 28), LocalTime(10, 0))
        check("Feira sábado", "Feira", d(2027, 1, 2))
        check("Pedir segunda via do boleto", "Pedir segunda via do boleto")
        check("Revisar quarta parte", "Revisar quarta parte")
    }

    @Test fun horas() {
        check("Remédio 18h", "Remédio", d(2026, 12, 26), LocalTime(18, 0))
        check("Remédio 9:30", "Remédio", d(2026, 12, 27), LocalTime(9, 30))
        check("Jantar às 8 da noite", "Jantar", d(2026, 12, 26), LocalTime(20, 0))
        check("Almoço meio-dia", "Almoço", d(2026, 12, 27), LocalTime(12, 0))
        check("Guardar as 3 caixas", "Guardar as 3 caixas")
        check("Comprar 2 pães", "Comprar 2 pães")
        check("Erro 25h", "Erro 25h")
    }

    @Test fun repeticao() {
        check("Correr todo dia", "Correr", d(2026, 12, 26), rrule = "FREQ=DAILY")
        check("Correr todo dia às 7h", "Correr", d(2026, 12, 27), LocalTime(7, 0), "FREQ=DAILY")
        check("Aula toda terça", "Aula", d(2026, 12, 29), rrule = "FREQ=WEEKLY;BYDAY=TU")
        check("Standup todo dia útil", "Standup", d(2026, 12, 28), rrule = "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR")
        check("Regar a cada 3 dias", "Regar", d(2026, 12, 26), rrule = "FREQ=DAILY;INTERVAL=3")
        check("Report every 2 weeks", "Report", d(2026, 12, 26), rrule = "FREQ=WEEKLY;INTERVAL=2")
        check("Ler todos os dias", "Ler", d(2026, 12, 26), rrule = "FREQ=DAILY")
    }

    @Test fun listas() {
        val r = parse("Enviar relatório sexta #trabalho *urgente p1")
        assertEquals("Enviar relatório", r.title)
        assertEquals("Trabalho", r.list)
        assertEquals(listOf("urgente"), r.tags)
        assertEquals(d(2027, 1, 1), r.date)
        assertEquals("Casa nova", parse("Pintar #casa nova.").list)
        assertEquals("Pintar", parse("Pintar #Casa nova").title)
        assertEquals("casa", parse("Pintar #casa amanhã").list)
        // nome de lista que parece data não vira data
        assertNull(parse("Ver #amanha").date)
        assertEquals("Ver #trablho", parse("Ver #trablho").title)
        assertNull(parse("Ver #trablho").list)
    }

    @Test fun etiquetasEPessoas() {
        val r = parse("Viajar *(fim de semana) *mala @ana p2")
        assertEquals("Viajar @ana", r.title)
        assertEquals(listOf("fim de semana", "mala"), r.tags)
        assertEquals(Priority.MEDIUM, r.priority)
        assertEquals("Texto *importante* aqui", parse("Texto *importante* aqui").title)
        assertEquals("Abrir *(sem fim", parse("Abrir *(sem fim").title)
    }

    @Test fun desfazer() {
        val r = QuickAddParser().parse("Ler Amanhã", now, ignored = setOf("amanhã"))
        assertEquals("Ler Amanhã", r.title)
        assertNull(r.date)
        val kept = QuickAddParser().parse("  Pagar todo dia 5 p1", now, ignored = setOf("todo dia 5"))
        assertEquals("Pagar todo dia 5", kept.title)
        assertNull(kept.date)
        assertNull(kept.rrule)
        assertEquals(Priority.HIGH, kept.priority)
    }
}
