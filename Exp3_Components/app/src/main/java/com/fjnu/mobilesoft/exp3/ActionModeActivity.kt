package com.fjnu.mobilesoft.exp3

import android.os.Bundle
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.widget.AbsListView
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * 实验3-4：ActionMode 形式的上下文菜单
 * 长按列表项进入多选模式，标题栏显示 “N selected”，右侧有“完成”和“删除”两个操作。
 */
class ActionModeActivity : AppCompatActivity() {

    private val names = mutableListOf("One", "Two", "Three", "Four", "Five")
    private lateinit var listView: ListView
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_action_mode)

        listView = findViewById(R.id.listView)
        adapter = ArrayAdapter(this, R.layout.item_action_mode, R.id.tvItemName, names)
        listView.adapter = adapter

        // 长按即进入 ActionMode 多选模式
        listView.choiceMode = ListView.CHOICE_MODE_MULTIPLE_MODAL
        listView.setMultiChoiceModeListener(object : AbsListView.MultiChoiceModeListener {

            override fun onItemCheckedStateChanged(
                mode: ActionMode, position: Int, id: Long, checked: Boolean
            ) {
                // 标题由系统根据勾选数量自动更新为 “N selected”
            }

            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                mode.menuInflater.inflate(R.menu.menu_action_mode, menu)
                mode.title = "1 selected"
                return true
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                return when (item.itemId) {
                    R.id.action_delete -> {
                        // 从后往前删，避免索引错位
                        val checked = listView.checkedItemPositions
                        for (i in names.indices.reversed()) {
                            if (checked.get(i)) names.removeAt(i)
                        }
                        adapter.notifyDataSetChanged()
                        Toast.makeText(
                            this@ActionModeActivity, "已删除选中的项目", Toast.LENGTH_SHORT
                        ).show()
                        mode.finish()
                        true
                    }

                    R.id.action_done -> {
                        mode.finish()
                        true
                    }

                    else -> false
                }
            }

            override fun onDestroyActionMode(mode: ActionMode) {
                // 退出时清空勾选状态
                listView.clearChoices()
                adapter.notifyDataSetChanged()
            }
        })
    }
}
