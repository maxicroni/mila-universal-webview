package com.mila.universalwebview

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.content.Intent
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

class MainActivity : Activity() {

    private lateinit var runtime: GeckoRuntime
    private lateinit var session: GeckoSession
    private lateinit var browserView: GeckoView
    private lateinit var addressBar: EditText
    private var sessionOpened = false
    private var canGoBack = false
    private var canGoForward = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 15, 30)
        window.navigationBarColor = Color.rgb(8, 15, 30)
        window.decorView.systemUiVisibility = 0

        buildInterface()

        try {
            runtime = GeckoRuntime.create(this)
            session = GeckoSession()
            session.open(runtime)
            sessionOpened = true
            session.navigationDelegate = object : GeckoSession.NavigationDelegate {
                override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                    this@MainActivity.canGoBack = canGoBack
                }

                override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                    this@MainActivity.canGoForward = canGoForward
                }
            }
            browserView.setSession(session)
            session.loadUri("https://www.google.com")
        } catch (error: Exception) {
            Toast.makeText(this, "Browser engine could not start: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(8, 15, 30))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isFocusable = true
            isFocusableInTouchMode = true
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        addressBar = EditText(this).apply {
            setSingleLine(true)
            hint = "Enter website or search"
            textSize = 16f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(dp(14), 0, dp(14), 0)
            setBackgroundColor(Color.rgb(28, 40, 62))
            imeOptions = EditorInfo.IME_ACTION_GO
            isFocusable = true
            isFocusableInTouchMode = true
            setOnEditorActionListener { _, actionId, event ->
                val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER
                if (actionId == EditorInfo.IME_ACTION_GO || enter) {
                    navigateFromAddress()
                    true
                } else false
            }
        }

        toolbar.addView(addressBar, LinearLayout.LayoutParams(0, dp(48), 1f))
        toolbar.addView(makeButton("GO") { navigateFromAddress() }, buttonParams())
        toolbar.addView(makeButton("BACK") { if (::session.isInitialized && canGoBack) session.goBack() }, buttonParams())
        toolbar.addView(makeButton("NEXT") { if (::session.isInitialized && canGoForward) session.goForward() }, buttonParams())
        toolbar.addView(makeButton("RELOAD") { if (::session.isInitialized) session.reload() }, buttonParams())
        toolbar.addView(makeButton("TV INFO") {
            startActivity(Intent(this, DiagnosticsActivity::class.java))
        }, buttonParams())

        browserView = GeckoView(this).apply {
            setBackgroundColor(Color.BLACK)
            isFocusable = true
            isFocusableInTouchMode = true
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        }

        root.addView(toolbar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(54)
        ))
        root.addView(browserView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
        addressBar.requestFocus()
    }

    private fun makeButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = true
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(31, 111, 255))
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { action() }
        }
    }

    private fun buttonParams() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)
    ).apply {
        marginStart = dp(5)
    }

    private fun navigateFromAddress() {
        val raw = addressBar.text?.toString()?.trim().orEmpty()
        if (raw.isBlank()) return

        val target = when {
            raw.startsWith("https://", true) || raw.startsWith("http://", true) -> raw
            raw.contains(" ") || !raw.contains(".") -> "https://www.google.com/search?q=" +
                java.net.URLEncoder.encode(raw, Charsets.UTF_8.name())
            else -> "https://$raw"
        }

        try {
            session.loadUri(target)
            val keyboard = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            keyboard.hideSoftInputFromWindow(addressBar.windowToken, 0)
            browserView.requestFocus()
        } catch (error: Exception) {
            Toast.makeText(this, "Could not open address: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (::session.isInitialized && sessionOpened && canGoBack) {
                session.goBack()
            } else {
                finish()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        if (::session.isInitialized && sessionOpened) {
            try {
                browserView.releaseSession()
                session.close()
                sessionOpened = false
            } catch (_: Exception) {
                // Continue activity shutdown if GeckoView has already been released.
            }
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
