package app.studify

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class LockActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(36, 36, 36, 36); setBackgroundColor(android.graphics.Color.BLACK) }
        val title = TextView(this).apply { text = "STUDY SESSION ACTIVE"; setTextColor(android.graphics.Color.WHITE); textSize = 18f; gravity = Gravity.CENTER }
        val message = TextView(this).apply { text = "This app is blocked until you end your session."; setTextColor(0xFFAAAAAA.toInt()); textSize = 15f; gravity = Gravity.CENTER; setPadding(0, 20, 0, 28) }
        val back = Button(this).apply { text = "Return to Studify"; setOnClickListener {
            startActivity(Intent(this@LockActivity, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP) }); finish()
        } }
        layout.addView(title); layout.addView(message); layout.addView(back); setContentView(layout)
    }
    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() { startActivity(Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP) }); finish() }
}
