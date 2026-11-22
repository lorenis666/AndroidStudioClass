package com.fjnu.mobilesoft.exp3

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

/** 实验3 入口：5 个界面组件实验分别打开。 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnList).setOnClickListener {
            startActivity(Intent(this, AnimalListActivity::class.java))
        }
        findViewById<Button>(R.id.btnDialog).setOnClickListener {
            startActivity(Intent(this, CustomDialogActivity::class.java))
        }
        findViewById<Button>(R.id.btnMenu).setOnClickListener {
            startActivity(Intent(this, MenuTestActivity::class.java))
        }
        findViewById<Button>(R.id.btnActionMode).setOnClickListener {
            startActivity(Intent(this, ActionModeActivity::class.java))
        }
        findViewById<Button>(R.id.btnRecycler).setOnClickListener {
            startActivity(Intent(this, RecyclerViewActivity::class.java))
        }
    }
}
