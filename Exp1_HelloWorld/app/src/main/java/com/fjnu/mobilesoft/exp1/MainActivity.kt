package com.fjnu.mobilesoft.exp1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * 实验1：Android 开发基础
 * 1. 通过 setContentView 加载 XML 布局
 * 2. 通过 findViewById 取得控件对象
 * 3. 通过 setOnClickListener 绑定点击事件
 * 4. 通过 Toast 输出提示信息
 * 5. 通过 Intent 启动另一个 Activity 并传递数据
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etName = findViewById<EditText>(R.id.etName)
        val btnGreet = findViewById<Button>(R.id.btnGreet)
        val btnSecond = findViewById<Button>(R.id.btnSecond)
        val tvResult = findViewById<TextView>(R.id.tvResult)

        btnGreet.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                // 输入为空时用 Toast 提示
                Toast.makeText(this, "请先输入姓名", Toast.LENGTH_SHORT).show()
            } else {
                val message = "Hello, $name!"
                tvResult.text = message
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }

        btnSecond.setOnClickListener {
            // 显式 Intent：从 MainActivity 跳转到 SecondActivity，并携带姓名
            val intent = Intent(this, SecondActivity::class.java)
            intent.putExtra("extra_name", etName.text.toString().trim())
            startActivity(intent)
        }
    }
}
