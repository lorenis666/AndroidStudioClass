package com.fjnu.mobilesoft.exp3

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ListView
import android.widget.SimpleAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * 实验3-1：ListView + SimpleAdapter
 * 1. 列表项自定义布局（左文字 + 右图片）
 * 2. 点击列表项用 Toast 显示选中内容
 * 3. 点击列表项发送一条通知（图标为应用图标，标题为列表项内容）
 */
class AnimalListActivity : AppCompatActivity() {

    private val animals = listOf(
        "Lion" to R.drawable.lion,
        "Tiger" to R.drawable.tiger,
        "Monkey" to R.drawable.monkey,
        "Dog" to R.drawable.dog,
        "Cat" to R.drawable.cat,
        "Elephant" to R.drawable.elephant
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_animal_list)

        createNotificationChannel()

        // 准备 SimpleAdapter 需要的数据：Map 的 key 与 from 数组对应
        val data: List<Map<String, Any>> = animals.map { (name, imageRes) ->
            mapOf("name" to name, "image" to imageRes)
        }

        val listView = findViewById<ListView>(R.id.listView)
        listView.adapter = SimpleAdapter(
            this,
            data,
            R.layout.item_animal,
            arrayOf("name", "image"),
            intArrayOf(R.id.tvAnimalName, R.id.ivAnimal)
        )

        listView.setOnItemClickListener { _, _, position, _ ->
            val name = animals[position].first
            Toast.makeText(this, "你选择了：$name", Toast.LENGTH_SHORT).show()
            if (hasNotificationPermission()) {
                showNotification(name, "这是点击【$name】后发出的通知，内容可以自拟。")
            } else {
                // 第一次点击时才申请通知权限，避免一进界面就弹系统对话框
                requestNotificationPermission()
                Toast.makeText(this, "已申请通知权限，允许后再点可按到通知", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Android 8.0 起通知必须归属渠道 */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "实验3 通知",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "ListView 点击后发送的通知" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Android 13 起需要动态申请通知权限 */
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_CODE
            )
        }
    }

    private fun showNotification(title: String, content: String) {
        if (!hasNotificationPermission()) {
            Toast.makeText(this, "请先允许通知权限", Toast.LENGTH_SHORT).show()
            return
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)   // 通知图标使用应用程序图标
            .setContentTitle(title)               // 标题为列表项内容
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "exp3_channel"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_CODE = 101
    }
}
