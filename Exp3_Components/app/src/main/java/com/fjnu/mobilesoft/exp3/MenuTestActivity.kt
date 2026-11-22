package com.fjnu.mobilesoft.exp3

import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * 实验3-3：使用 XML 定义选项菜单
 * 菜单在 res/menu/menu_main.xml 中定义，包含“字体大小”“普通菜单项”“字体颜色”三项。
 */
class MenuTestActivity : AppCompatActivity() {

    private lateinit var tvTestText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)
        tvTestText = findViewById(R.id.tvTestText)
    }

    /** 加载 XML 菜单资源 */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            // 字体大小：10 / 16 / 20 号字
            R.id.menu_size_small -> {
                tvTestText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                Toast.makeText(this, "字体大小：小（10号字）", Toast.LENGTH_SHORT).show()
            }

            R.id.menu_size_middle -> {
                tvTestText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                Toast.makeText(this, "字体大小：中（16号字）", Toast.LENGTH_SHORT).show()
            }

            R.id.menu_size_large -> {
                tvTestText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                Toast.makeText(this, "字体大小：大（20号字）", Toast.LENGTH_SHORT).show()
            }

            // 普通菜单项：只弹 Toast
            R.id.menu_normal -> {
                Toast.makeText(this, "点击了普通菜单项", Toast.LENGTH_SHORT).show()
            }

            // 字体颜色：红 / 黑
            R.id.menu_color_red -> tvTestText.setTextColor(Color.RED)

            R.id.menu_color_black -> tvTestText.setTextColor(Color.BLACK)

            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }
}
