package app.studify

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class LockActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        val view = TextView(this).apply {
            text = "STUDY SESSION ACTIVE\n\nThis app is blocked until you end your session in Studify."
            setTextColor(android.graphics.Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            setBackgroundColor(android.graphics.Color.BLACK)
            setPadding(36, 36, 36, 36)
        }
        setContentView(view)
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        moveTaskToBack(true)
    }
}
