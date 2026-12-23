package uk.solace.tracker

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PermissionsRationaleActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = dp(24)
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1216"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, dp(40), pad, pad)
        }

        val title = TextView(this).apply {
            text = "Solace · Watch Sleep & Local Privacy"
            setTextColor(Color.parseColor("#E7E4DD"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            typeface = Typeface.SERIF
        }

        val body = TextView(this).apply {
            text = """
                Solace requests read-only access to Sleep data in Android Health Connect solely so you do not have to guess how long you slept.

                • What Solace reads: Bedtime, wake-up time, sleep stages (Deep, REM, Light, Awake), and night wakings synced from your smartwatch.
                • 100% On-Device Storage: Solace has zero cloud servers, zero analytics, and zero advertising trackers. All health records stay locally on this phone.
                • Full Control: You can revoke Health Connect access at any time in Android Settings → Health Connect.
            """.trimIndent()
            setTextColor(Color.parseColor("#A3B0BC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setLineSpacing(0f, 1.35f)
            setPadding(0, dp(16), 0, dp(28))
        }

        val closeBtn = Button(this).apply {
            text = "Got It — Return"
            isAllCaps = false
            setBackgroundColor(Color.parseColor("#78C7B2"))
            setTextColor(Color.parseColor("#0D1216"))
            setPadding(dp(18), dp(12), dp(18), dp(12))
            gravity = Gravity.CENTER
            setOnClickListener { finish() }
        }

        root.addView(title)
        root.addView(body)
        root.addView(closeBtn)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()
}
