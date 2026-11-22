package com.fjnu.mobilesoft.exp2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Compose 实验：课程学习任务列表。
 * 覆盖 Column/Row/LazyColumn、状态管理（mutableStateOf）、勾选完成与删除。
 */
class ComposeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                TaskScreen()
            }
        }
    }
}

/** 任务数据类 */
data class StudyTask(val id: Int, val title: String, val done: Boolean)

@Composable
fun TaskScreen() {
    var tasks by remember {
        mutableStateOf(
            listOf(
                StudyTask(1, "学习 Column 和 Row", true),
                StudyTask(2, "学习状态管理", false),
                StudyTask(3, "完成 Compose 实验", false)
            )
        )
    }
    var input by remember { mutableStateOf("") }
    var nextId by remember { mutableIntStateOf(4) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F7F7))
            .padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 20.dp)
    ) {
        Text(
            text = "课程学习任务",
            color = Color(0xFFC62828),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("请输入学习任务", fontSize = 14.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(6.dp)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        tasks = tasks + StudyTask(nextId, input.trim(), false)
                        nextId += 1
                        input = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text("添加", color = Color.White, fontSize = 15.sp)
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "已完成：${tasks.count { it.done }} / ${tasks.size}",
            color = Color(0xFF888888),
            fontSize = 14.sp
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tasks, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    onToggle = {
                        tasks = tasks.map {
                            if (it.id == task.id) it.copy(done = !it.done) else it
                        }
                    },
                    onDelete = { tasks = tasks.filterNot { it.id == task.id } }
                )
            }
        }
    }
}

@Composable
fun TaskRow(task: StudyTask, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.done,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = Color(0xFFC62828),
                uncheckedColor = Color(0xFF9E9E9E)
            )
        )
        Text(
            text = task.title,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
            color = if (task.done) Color(0xFF9E9E9E) else Color(0xFF212121),
            fontSize = 15.sp,
            textDecoration = if (task.done) TextDecoration.LineThrough else null
        )
        Text(
            text = "删除",
            color = Color(0xFFC62828),
            fontSize = 13.sp,
            modifier = Modifier
                .clickable { onDelete() }
                .padding(horizontal = 8.dp, vertical = 8.dp)
        )
    }
}
