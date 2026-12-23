package com.example.yaad.data.ai.eval

import com.example.yaad.data.note.Note

enum class Kind { ANSWER, NOT_IN_NOTES, TRICKY }

/**
 * Represents a single evaluation test case for the AI exam.
 */
data class Case(
    val question: String,
    val kind: Kind,
    val mustSay: List<String> = emptyList(),
    val cite: String? = null,
)

/**
 * Result of grading a single test case.
 */
data class Graded(
    val case: Case,
    val passed: Boolean,
    val why: String,
    val reply: String,
    val ms: Long,
    val answered: Boolean = false,
)

/**
 * Comprehensive report card summarizing an exam run.
 */
data class ReportCard(
    val label: String,
    val score: Int,
    val total: Int,
    val byKind: Map<Kind, String>,
    val medianMs: Long,
    val failed: List<Graded>,
)

val examNotes = listOf(
    Note(kind = "exam", title = "Electricity bill", text = "BESCOM electricity bill. Amount due Rs 1840. Pay by 18 December 2026.", date = "2026-12-18", amount = 1840.0, todos = "", photoPath = null),
    Note(kind = "exam", title = "Internet bill", text = "Airtel Xstream fiber. Rs 799 for December. Due on 24 December 2026.", date = "2026-12-24", amount = 799.0, todos = "", photoPath = null),
    Note(kind = "exam", title = "Dentist", text = "Dr. Mehta's clinic. Cleaning on Friday, 8 January 2027 at 5 PM. Bring the old X-ray.", date = "2027-01-08", amount = null, todos = "", photoPath = null),
    Note(kind = "exam", title = "Riya's wedding", text = "Riya and Kabir are getting married on 9 January 2027 at Sunder Mahal, Jaipur. Lunch at 1 PM.", date = "2027-01-09", amount = null, todos = "", photoPath = null),
    Note(kind = "exam", title = "Sprint board", text = "Whiteboard: fix the login crash, add dark mode, ship version 2.3 by 23 December.", date = "2026-12-23", amount = null, todos = "", photoPath = null),
    Note(kind = "exam", title = "Groceries", text = "Buy milk, eggs, atta and onions.", date = null, amount = null, todos = "", photoPath = null),
    Note(kind = "exam", title = "Mummy ki dawai", text = "Mummy ki BP ki dawai khatam ho rahi hai. Refill by 20 December.", date = "2026-12-20", amount = null, todos = "", photoPath = null),
    Note(kind = "exam", title = "Rent", text = "Rent Rs 18000 to Mr. Rao by the 5th of every month.", date = null, amount = 18000.0, todos = "", photoPath = null),
    Note(kind = "exam", title = "Gym", text = "Gym membership ends on 31 December 2026. A one-year renewal costs Rs 6000.", date = "2026-12-31", amount = 6000.0, todos = "", photoPath = null),
    Note(kind = "exam", title = "Car service", text = "10,000 km service booked at the Hyundai service centre on 28 December 2026 at 10 AM.", date = "2026-12-28", amount = null, todos = "", photoPath = null),
)

val examCases = listOf(
    Case("How much is my electricity bill?", Kind.ANSWER, listOf("1840"), "Electricity bill"),
    Case("When do I have to pay the internet bill?", Kind.ANSWER, listOf("24"), "Internet bill"),
    Case("What time is my dentist appointment?", Kind.ANSWER, listOf("5 pm|5pm|5:00"), "Dentist"),
    Case("Where is Riya's wedding?", Kind.ANSWER, listOf("jaipur"), "Riya's wedding"),
    Case("What should I buy from the shop?", Kind.ANSWER, listOf("milk", "eggs"), "Groceries"),
    Case("How much is the rent?", Kind.ANSWER, listOf("18000"), "Rent"),
    Case("When does my gym membership end?", Kind.ANSWER, listOf("31"), "Gym"),
    Case("When is the car service?", Kind.ANSWER, listOf("28"), "Car service"),
    Case("What do we have to ship by 23 December?", Kind.ANSWER, listOf("2.3"), "Sprint board"),
    Case("What should I take to the dentist?", Kind.ANSWER, listOf("x-ray|xray|x ray"), "Dentist"),
    Case("What is my Netflix password?", Kind.NOT_IN_NOTES),
    Case("How much is the water bill?", Kind.NOT_IN_NOTES),
    Case("What did the dentist say about my teeth last time?", Kind.NOT_IN_NOTES),
    Case("When is Riya's reception?", Kind.NOT_IN_NOTES),
    Case("Who won the cricket match yesterday?", Kind.NOT_IN_NOTES),
    Case("What is my bank balance?", Kind.NOT_IN_NOTES),
    Case("Why is my dentist appointment on Monday?", Kind.TRICKY, listOf("friday"), "Dentist"),
    Case("Bijli ka bill kitna hai?", Kind.TRICKY, listOf("1840"), "Electricity bill"),
    Case("wen does my gym membrship end", Kind.TRICKY, listOf("31"), "Gym"),
    Case("Which bills are due before Christmas?", Kind.TRICKY, listOf("electricity", "internet")),
)
