package io.github.turhe123.monthlybudgetplanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {
    private val k = "2026-12"
    private fun sample(): Budget {
        var b = BudgetLogic.setIncome(Budget(), k, 200000)
        b = BudgetLogic.addCategory(b, k, "Food", 40000)
        return BudgetLogic.addSpend(b, k, "Food", 15000, "Shop")
    }

    @Test fun parse_accepts_plain_and_decimal() {
        assertEquals(15000L, BudgetLogic.parseAmount("150"))
        assertEquals(1250L, BudgetLogic.parseAmount(" 12.5 "))
        assertEquals(1205L, BudgetLogic.parseAmount("12,05"))
    }

    @Test fun parse_rejects_bad_input() {
        for (s in listOf("", " ", "0", "0.00", "-5", "abc", "1.234", ".", "1e5", "99999999999999999999", "12..3"))
            assertNull("'$s'", BudgetLogic.parseAmount(s))
    }

    @Test fun parse_zero_allowed_for_income() {
        assertEquals(0L, BudgetLogic.parseAmount("0", allowZero = true))
        assertNull(BudgetLogic.parseAmount("-1", allowZero = true))
    }

    @Test fun format_drops_empty_cents() {
        assertEquals("2000", BudgetLogic.format(200000))
        assertEquals("12.50", BudgetLogic.format(1250))
        assertEquals("-50", BudgetLogic.format(-5000))
        assertEquals("0.05", BudgetLogic.format(5))
    }

    @Test fun shift_month_wraps_years() {
        assertEquals("2027-01", BudgetLogic.shiftMonth("2026-12", 1))
        assertEquals("2025-12", BudgetLogic.shiftMonth("2026-01", -1))
        assertEquals("2026-05", BudgetLogic.shiftMonth("2026-05", 0))
    }

    @Test fun totals_add_up() {
        val t = BudgetLogic.totals(BudgetLogic.monthData(sample(), k))
        assertEquals(Totals(200000, 40000, 15000, 185000), t)
    }

    @Test fun duplicate_and_empty_names_rejected() {
        val b = sample()
        assertEquals("Name already used", BudgetLogic.nameError(b, k, " food "))
        assertNotNull(BudgetLogic.nameError(b, k, "   "))
        assertNull(BudgetLogic.nameError(b, k, "Rent"))
    }

    @Test fun delete_category_removes_entries() {
        val b = BudgetLogic.deleteCategory(sample(), k, "Food")
        val m = BudgetLogic.monthData(b, k)
        assertEquals(0, m.cats.size)
        assertEquals(0, m.spends.size)
    }

    @Test fun delete_spend_removes_only_that_entry() {
        var b = sample()
        b = BudgetLogic.addSpend(b, k, "Food", 300, "")
        val id = BudgetLogic.monthData(b, k).spends.first { it.cents == 15000L }.id
        b = BudgetLogic.deleteSpend(b, k, id)
        assertEquals(1, BudgetLogic.monthData(b, k).spends.size)
        assertEquals(300L, BudgetLogic.spentIn(BudgetLogic.monthData(b, k), "Food"))
    }

    @Test fun new_month_copies_categories_without_spending() {
        val m = BudgetLogic.monthData(sample(), "2027-01")
        assertEquals(listOf(Cat("Food", 40000)), m.cats)
        assertEquals(0, m.spends.size)
        assertEquals(200000L, m.income)
    }

    @Test fun earlier_month_does_not_inherit_from_later() {
        assertEquals(0, BudgetLogic.monthData(sample(), "2026-11").cats.size)
    }

    @Test fun serialize_roundtrip_with_special_characters() {
        var b = sample()
        b = BudgetLogic.addSpend(b, k, "Food", 99, "a|b\nc\\d")
        assertEquals(b, BudgetLogic.parse(BudgetLogic.serialize(b)))
    }

    @Test fun parse_garbage_does_not_crash() {
        assertEquals(Budget(), BudgetLogic.parse("nonsense\nM|x\nS|1|2"))
        assertEquals(Budget(), BudgetLogic.parse(""))
    }
}
