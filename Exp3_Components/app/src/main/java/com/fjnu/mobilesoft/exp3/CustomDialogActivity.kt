package com.fjnu.mobilesoft.exp3

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/**
 * 实验3-2：用自定义布局的 AlertDialog
 * 关键点：先 inflate 自定义布局，再调用 AlertDialog.Builder 的 setView() 添加进去。
 */
class CustomDialogActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_custom_dialog)

        findViewById<Button>(R.id.btnShowDialog).setOnClickListener { showLoginDialog() }
    }

    private fun showLoginDialog() {
        val content = layoutInflater.inflate(R.layout.dialog_login, null)
        val etUsername = content.findViewById<EditText>(R.id.etUsername)
        val etPassword = content.findViewById<EditText>(R.id.etPassword)

        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancel") { d, _ -> d.dismiss() }
            .setPositiveButton("Sign in") { _, _ ->
                val username = etUsername.text.toString()
                val password = etPassword.text.toString()
                Toast.makeText(
                    this,
                    "Sign in：$username / $password",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .create()

        dialog.show()

        // 让自定义布局横向铺满对话框，并留出左右边距
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88f).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}
