package app.studify
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
class LockActivity:Activity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=Color.BLACK;window.navigationBarColor=Color.BLACK
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(36,36,36,36);setBackgroundColor(Color.BLACK)}
  root.addView(TextView(this).apply{text="STUDY SESSION ACTIVE";setTextColor(Color.WHITE);textSize=18f;gravity=Gravity.CENTER})
  root.addView(TextView(this).apply{text="This app is blocked until you end your session in Studify.";setTextColor(Color.LTGRAY);textSize=16f;gravity=Gravity.CENTER;setPadding(0,22,0,28)})
  root.addView(Button(this).apply{text="Return to Studify";setOnClickListener{startActivity(Intent(this@LockActivity,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP));finish()}})
  setContentView(root)
 }
 @Deprecated("Deprecated in Android API") override fun onBackPressed(){moveTaskToBack(true)}
}