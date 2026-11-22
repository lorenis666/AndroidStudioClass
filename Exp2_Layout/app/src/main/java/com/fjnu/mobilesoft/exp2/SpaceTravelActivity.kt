package com.fjnu.mobilesoft.exp2

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/** 约束布局实验 2：太空旅行界面，点击 DEPART 给出提示。 */
class SpaceTravelActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_space)

        findViewById<TextView>(R.id.tvDepart).setOnClickListener {
            Toast.makeText(this, "DEPART：DCA → MARS，1 名乘客，单程", Toast.LENGTH_SHORT).show()
        }
    }
}
