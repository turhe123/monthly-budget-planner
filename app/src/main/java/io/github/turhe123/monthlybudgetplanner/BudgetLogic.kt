package io.github.turhe123.monthlybudgetplanner

data class Cat(val name: String, val limit: Long)
data class Spend(val id: Long, val category: String, val cents: Long, val note: String)
data class MonthData(val income: Long = 0, val cats: List<Cat> = emptyList(), val spends: List<Spend> = emptyList())
data class Budget(val months: Map<String, MonthData> = emptyMap())
data class Totals(val income: Long, val planned: Long, val spent: Long, val left: Long)

object BudgetLogic {
    private val amountRe = Regex("^\\d{1,9}(\\.\\d{1,2})?$")

    /** Parses text such as "12.50" into cents. Returns null unless it is a valid amount. */
    fun parseAmount(text: String, allowZero: Boolean = false): Long? {
        val t = text.trim().replace(',', '.')
        if (!amountRe.matches(t)) return null
        val parts = t.split('.')
        val frac = if (parts.size > 1) parts[1].padEnd(2, '0').toLong() else 0L
        val cents = parts[0].toLong() * 100 + frac
        return if (cents > 0 || allowZero) cents else null
    }

    fun format(cents: Long): String {
        val sign = if (cents < 0) "-" else ""
        val a = Math.abs(cents)
        val whole = a / 100
        val frac = a % 100
        return if (frac == 0L) "$sign$whole" else "$sign$whole.${frac.toString().padStart(2, '0')}"
    }

    fun shiftMonth(key: String, delta: Int): String {
        val y = key.substringBefore('-').toIntOrNull() ?: 2000
        val m = key.substringAfter('-').toIntOrNull() ?: 1
        val idx = y * 12 + (m - 1) + delta
        return "%04d-%02d".format(Math.floorDiv(idx, 12), Math.floorMod(idx, 12) + 1)
    }

    /** Stored data for a month, or a copy of the latest earlier month with spending cleared. */
    fun monthData(b: Budget, key: String): MonthData {
        b.months[key]?.let { return it }
        val prev = b.months.keys.filter { it < key }.maxOrNull() ?: return MonthData()
        return b.months.getValue(prev).copy(spends = emptyList())
    }

    private fun update(b: Budget, key: String, f: (MonthData) -> MonthData) =
        Budget(b.months + (key to f(monthData(b, key))))

    fun setIncome(b: Budget, key: String, cents: Long) = update(b, key) { it.copy(income = cents) }

    fun nameError(b: Budget, key: String, name: String): String? {
        val n = name.trim()
        if (n.isEmpty()) return "Enter a category name"
        if (monthData(b, key).cats.any { it.name.equals(n, ignoreCase = true) }) return "Name already used"
        return null
    }

    fun addCategory(b: Budget, key: String, name: String, limit: Long): Budget =
        if (nameError(b, key, name) != null) b
        else update(b, key) { it.copy(cats = it.cats + Cat(name.trim(), limit)) }

    fun addSpend(b: Budget, key: String, category: String, cents: Long, note: String) = update(b, key) { m ->
        val id = (m.spends.maxOfOrNull { it.id } ?: 0L) + 1
        m.copy(spends = listOf(Spend(id, category, cents, note.trim())) + m.spends)
    }

    fun deleteSpend(b: Budget, key: String, id: Long) = update(b, key) { m ->
        m.copy(spends = m.spends.filter { it.id != id })
    }

    fun deleteCategory(b: Budget, key: String, name: String) = update(b, key) { m ->
        m.copy(cats = m.cats.filter { it.name != name }, spends = m.spends.filter { it.category != name })
    }

    fun spentIn(m: MonthData, name: String): Long = m.spends.filter { it.category == name }.sumOf { it.cents }

    fun totals(m: MonthData): Totals {
        val planned = m.cats.sumOf { it.limit }
        val spent = m.spends.sumOf { it.cents }
        return Totals(m.income, planned, spent, m.income - spent)
    }

    private fun esc(s: String) = s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n")

    private fun unesc(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                sb.append(when (s[i + 1]) { 'p' -> '|'; 'n' -> '\n'; else -> s[i + 1] })
                i += 2
            } else { sb.append(c); i++ }
        }
        return sb.toString()
    }

    fun serialize(b: Budget): String = buildString {
        for ((key, m) in b.months) {
            append("M|$key|${m.income}\n")
            m.cats.forEach { append("C|$key|${esc(it.name)}|${it.limit}\n") }
            m.spends.forEach { append("S|$key|${it.id}|${esc(it.category)}|${it.cents}|${esc(it.note)}\n") }
        }
    }

    fun parse(text: String): Budget {
        val months = linkedMapOf<String, MonthData>()
        for (line in text.lines()) {
            val p = line.split('|')
            val key = p.getOrNull(1) ?: continue
            val m = months[key] ?: MonthData()
            when {
                p[0] == "M" && p.size == 3 -> p[2].toLongOrNull()?.let { months[key] = m.copy(income = it) }
                p[0] == "C" && p.size == 4 -> p[3].toLongOrNull()?.let { months[key] = m.copy(cats = m.cats + Cat(unesc(p[2]), it)) }
                p[0] == "S" && p.size == 6 -> {
                    val id = p[2].toLongOrNull()
                    val c = p[4].toLongOrNull()
                    if (id != null && c != null) months[key] = m.copy(spends = m.spends + Spend(id, unesc(p[3]), c, unesc(p[5])))
                }
            }
        }
        return Budget(months)
    }
}
