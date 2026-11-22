package com.fjnu.mobilesoft.exp1

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * 第二个 Activity：演示 Intent 数据传递与 Activity 间跳转。
 */
class SecondActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        val tvPassedName = findViewById<TextView>(R.id.tvPassedName)
        val name = intent.getStringExtra("extra_name")

        tvPassedName.text = if (name.isNullOrEmpty()) {
            "没有收到传递过来的姓名"
        } else {
            "从 MainActivity 收到的姓名：$name"
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish() // 结束当前 Activity，回到上一个 Activity
        }
    }
}
