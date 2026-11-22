package com.fjnu.mobilesoft.exp2

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/** 线性布局实验：4×4 单元格，全部用 layout_weight 均分。 */
class LinearLayoutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_linear)
    }
}
