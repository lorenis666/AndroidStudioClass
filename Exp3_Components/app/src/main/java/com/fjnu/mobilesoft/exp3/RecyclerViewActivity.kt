package com.fjnu.mobilesoft.exp3

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * 实验3-5：RecyclerView + Adapter + ViewHolder
 * 1. 使用实验一的动物图片与名称
 * 2. 单击列表项弹出名称，并在末尾新增一条记录后立即刷新
 */
class RecyclerViewActivity : AppCompatActivity() {

    private val items = mutableListOf(
        AnimalItem("Lion", R.drawable.lion),
        AnimalItem("Tiger", R.drawable.tiger),
        AnimalItem("Monkey", R.drawable.monkey),
        AnimalItem("Dog", R.drawable.dog),
        AnimalItem("Cat", R.drawable.cat),
        AnimalItem("Elephant", R.drawable.elephant)
    )

    private var counter = 1
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AnimalAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recycler)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.setHasFixedSize(true)

        adapter = AnimalAdapter(items) { item, position ->
            showNameAndInsert(item, position)
        }
        recyclerView.adapter = adapter
    }

    /** 点击后：Toast 显示名称，并插入一条新记录（列表立即更新） */
    private fun showNameAndInsert(item: AnimalItem, position: Int) {
        Toast.makeText(this, "当前选中：${item.name}（第 ${position + 1} 项）", Toast.LENGTH_SHORT).show()

        counter += 1
        val newItem = AnimalItem("${item.name} #$counter", item.imageRes)
        items.add(newItem)
        adapter.notifyItemInserted(items.size - 1)
        recyclerView.scrollToPosition(items.size - 1)
    }
}
