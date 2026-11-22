package com.fjnu.mobilesoft.exp2

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DecimalFormat

/**
 * 约束布局实验 1：计算器界面 + 简易四则运算。
 * 界面全部用 ConstraintLayout 的约束和水平链实现。
 */
class CalculatorActivity : AppCompatActivity() {

    private lateinit var tvValue: TextView
    private var expression = ""

    private val decimalFormat = DecimalFormat("0.####")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calculator)

        tvValue = findViewById(R.id.tvValue)

        val keys = listOf(
            R.id.btn0 to "0", R.id.btn1 to "1", R.id.btn2 to "2", R.id.btn3 to "3",
            R.id.btn4 to "4", R.id.btn5 to "5", R.id.btn6 to "6", R.id.btn7 to "7",
            R.id.btn8 to "8", R.id.btn9 to "9", R.id.btnDot to ".",
            R.id.btnPlus to "+", R.id.btnMinus to "-", R.id.btnMultiply to "*",
            R.id.btnEqual to "=", R.id.btnBack to "←"
        )

        for ((id, key) in keys) {
            findViewById<Button>(id).setOnClickListener { onKey(key) }
        }
        render()
    }

    private fun onKey(key: String) {
        when (key) {
            "=" -> {
                val result = evaluate(expression)
                expression = if (result == null) "" else decimalFormat.format(result)
                render(result)
                return
            }

            "←" -> {
                if (expression.isNotEmpty()) {
                    expression = expression.dropLast(1)
                }
                render()
                return
            }
        }

        // 数字、小数点、运算符：避免出现连续运算符与非法开头
        val last = expression.lastOrNull()
        if (key == "." && (last == null || last == '.' || last in charArrayOf('+', '-', '*'))) {
            return
        }
        if (key in listOf("+", "-", "*") && last != null && last in charArrayOf('+', '-', '*')) {
            return
        }
        if (key == "*" && expression.isEmpty()) return

        expression += key
        render()
    }

    private fun render(result: Double? = null) {
        when {
            result != null && (result.isNaN() || result.isInfinite()) -> tvValue.text = "错误"
            result != null -> tvValue.text = decimalFormat.format(result)
            expression.isEmpty() -> tvValue.text = "0.0"
            else -> tvValue.text = expression.replace("*", "×")
        }
    }

    /**
     * 先转成中缀表达式，再用两个栈（运算符栈 + 操作数栈）计算结果。
     * 只支持 + - * /、小数与正负号。
     */
    private fun evaluate(expr: String): Double? {
        if (expr.isEmpty()) return null
        val numbers = ArrayDeque<Double>()
        val operators = ArrayDeque<Char>()

        fun apply() {
            if (numbers.size < 2 || operators.isEmpty()) return
            val op = operators.removeLast()
            val b = numbers.removeLast()
            val a = numbers.removeLast()
            numbers.addLast(
                when (op) {
                    '+' -> a + b
                    '-' -> a - b
                    '*' -> a * b
                    '/' -> if (b == 0.0) Double.NaN else a / b
                    else -> 0.0
                }
            )
        }

        fun priority(op: Char) = if (op == '*' || op == '/') 2 else 1

        var i = 0
        var expectValue = true
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isDigit() || c == '.' -> {
                    val sb = StringBuilder()
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                        sb.append(expr[i])
                        i++
                    }
                    numbers.addLast(sb.toString().toDoubleOrNull() ?: return null)
                    expectValue = false
                }

                c in charArrayOf('+', '-', '*', '/') -> {
                    // 负号等一元运算符：补一个 0
                    if (expectValue && c == '-') {
                        numbers.addLast(0.0)
                        operators.addLast('-')
                        i++
                    } else {
                        while (operators.isNotEmpty() && priority(operators.last()) >= priority(c)) {
                            apply()
                        }
                        operators.addLast(c)
                        expectValue = true
                        i++
                    }
                }

                else -> i++
            }
        }
        while (operators.isNotEmpty()) apply()
        return numbers.lastOrNull()
    }
}
