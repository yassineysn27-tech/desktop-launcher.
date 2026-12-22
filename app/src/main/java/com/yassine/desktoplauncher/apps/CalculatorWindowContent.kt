package com.yassine.desktoplauncher.apps

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.yassine.desktoplauncher.R
import java.text.DecimalFormat

object CalculatorWindowContent {

    fun create(context: Context): View {
        val view = LayoutInflater.from(context).inflate(R.layout.window_calculator, null, false)
        val display = view.findViewById<TextView>(R.id.calcDisplay)
        val exprView = view.findViewById<TextView>(R.id.calcExpression)

        val fmt = DecimalFormat("0.########")
        var current = "0"
        var stored: Double? = null
        var pendingOp: String? = null
        var resetNext = false

        fun updateDisplay() {
            display.text = current
            exprView.text = if (stored != null && pendingOp != null) {
                "${fmt.format(stored)} $pendingOp"
            } else ""
        }

        fun compute(a: Double, b: Double, op: String): Double? = when (op) {
            "+" -> a + b
            "−" -> a - b
            "×" -> a * b
            "÷" -> if (b == 0.0) null else a / b
            else -> b
        }

        fun pressDigit(d: String) {
            if (resetNext || current == "0") {
                current = if (d == ".") "0." else d
                resetNext = false
            } else if (!(d == "." && current.contains("."))) {
                current += d
            }
            updateDisplay()
        }

        fun pressOp(op: String) {
            val value = current.toDoubleOrNull() ?: return
            if (stored != null && pendingOp != null && !resetNext) {
                val res = compute(stored!!, value, pendingOp!!)
                if (res == null) {
                    current = "خطأ"
                    stored = null
                    pendingOp = null
                    resetNext = true
                    updateDisplay()
                    return
                }
                stored = res
                current = fmt.format(res)
            } else {
                stored = value
            }
            pendingOp = op
            resetNext = true
            updateDisplay()
        }

        fun pressEq() {
            val a = stored ?: return
            val op = pendingOp ?: return
            val b = current.toDoubleOrNull() ?: return
            val res = compute(a, b, op)
            current = if (res == null) "خطأ" else fmt.format(res)
            stored = null
            pendingOp = null
            resetNext = true
            updateDisplay()
        }

        val digitIds = mapOf(
            R.id.calc0 to "0", R.id.calc1 to "1", R.id.calc2 to "2", R.id.calc3 to "3",
            R.id.calc4 to "4", R.id.calc5 to "5", R.id.calc6 to "6", R.id.calc7 to "7",
            R.id.calc8 to "8", R.id.calc9 to "9", R.id.calcDot to "."
        )
        digitIds.forEach { (id, d) ->
            view.findViewById<TextView>(id).setOnClickListener { pressDigit(d) }
        }

        view.findViewById<TextView>(R.id.calcAdd).setOnClickListener { pressOp("+") }
        view.findViewById<TextView>(R.id.calcSub).setOnClickListener { pressOp("−") }
        view.findViewById<TextView>(R.id.calcMul).setOnClickListener { pressOp("×") }
        view.findViewById<TextView>(R.id.calcDiv).setOnClickListener { pressOp("÷") }
        view.findViewById<TextView>(R.id.calcEq).setOnClickListener { pressEq() }

        view.findViewById<TextView>(R.id.calcC).setOnClickListener {
            current = "0"
            stored = null
            pendingOp = null
            resetNext = false
            updateDisplay()
        }

        view.findViewById<TextView>(R.id.calcDel).setOnClickListener {
            if (resetNext) {
                current = "0"
                resetNext = false
            } else {
                current = if (current.length > 1) current.dropLast(1) else "0"
            }
            updateDisplay()
        }

        view.findViewById<TextView>(R.id.calcPct).setOnClickListener {
            val v = current.toDoubleOrNull() ?: return@setOnClickListener
            current = fmt.format(v / 100.0)
            updateDisplay()
        }

        updateDisplay()
        return view
    }
}
