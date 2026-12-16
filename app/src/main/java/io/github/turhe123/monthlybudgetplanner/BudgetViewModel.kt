package io.github.turhe123.monthlybudgetplanner

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.io.File
import java.time.YearMonth

/** Holds the budget, the shown month and the open screen ("main", "income" or "spend:<category>"). */
class BudgetViewModel(app: Application) : AndroidViewModel(app) {
    private val file = File(app.filesDir, "budget.txt")
    var budget by mutableStateOf(load())
        private set
    var monthKey by mutableStateOf(YearMonth.now().toString())
        private set
    var screen by mutableStateOf("main")

    private fun load(): Budget = try {
        if (file.exists()) BudgetLogic.parse(file.readText()) else Budget()
    } catch (e: Exception) {
        Budget()
    }

    val month: MonthData get() = BudgetLogic.monthData(budget, monthKey)

    fun shift(delta: Int) { monthKey = BudgetLogic.shiftMonth(monthKey, delta) }

    fun change(f: (Budget, String) -> Budget) {
        budget = f(budget, monthKey)
        try { file.writeText(BudgetLogic.serialize(budget)) } catch (e: Exception) { /* keep running in memory */ }
    }
}
