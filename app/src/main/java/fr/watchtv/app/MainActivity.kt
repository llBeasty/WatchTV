
package fr.watchtv.app

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var root: FrameLayout
    private lateinit var webView: WebView
    private lateinit var cursor: TextView

    private var videoView: View? = null
    private var videoCallback: WebChromeClient.CustomViewCallback? = null

    private var cursorX = 0f
    private var cursorY = 0f
    private val cursorSpeed = 35f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        root = FrameLayout(this)
        setContentView(root)

        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
        webView.webViewClient = WebViewClient()

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(
                view: View,
                callback: CustomViewCallback
            ) {
                videoView = view
                videoCallback = callback
                webView.visibility = View.GONE

                root.addView(
                    view,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )

                view.requestFocus()
                hideSystemUI()
            }

            override fun onHideCustomView() {
                closeVideo()
            }
        }

        root.addView(
            webView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        cursor = TextView(this).apply {
            text = "●"
            textSize = 25f
            setTextColor(0xFFFF3333.toInt())
            setPadding(8, 8, 8, 8)
            elevation = 20f
        }

        root.addView(
            cursor,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        webView.loadUrl("https://watchwrestling.ae")

        root.post {
            cursorX = root.width / 2f
            cursorY = root.height / 2f
            updateCursor()
        }

        hideSystemUI()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    moveCursor(0f, -cursorSpeed)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    moveCursor(0f, cursorSpeed)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    moveCursor(-cursorSpeed, 0f)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    moveCursor(cursorSpeed, 0f)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER -> {
                    clickAtCursor()
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    if (videoView != null) {
                        closeVideo()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun moveCursor(dx: Float, dy: Float) {
        cursorX = (cursorX + dx).coerceIn(0f, root.width.toFloat())
        cursorY = (cursorY + dy).coerceIn(0f, root.height.toFloat())
        updateCursor()
    }

    private fun updateCursor() {
        cursor.x = cursorX - cursor.width / 2f
        cursor.y = cursorY - cursor.height / 2f
        cursor.bringToFront()
    }

    private fun clickAtCursor() {
        val target = videoView ?: webView
        val location = IntArray(2)
        target.getLocationOnScreen(location)
        val rootLocation = IntArray(2)
        root.getLocationOnScreen(rootLocation)

        val x = cursorX + rootLocation[0] - location[0]
        val y = cursorY + rootLocation[1] - location[1]

        val downTime = android.os.SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(
            downTime, downTime,
            MotionEvent.ACTION_DOWN, x, y, 0
        )
        val up = MotionEvent.obtain(
            downTime, downTime + 80,
            MotionEvent.ACTION_UP, x, y, 0
        )

        target.dispatchTouchEvent(down)
        target.dispatchTouchEvent(up)

        down.recycle()
        up.recycle()
    }

    private fun closeVideo() {
        videoView?.let { root.removeView(it) }
        videoView = null
        videoCallback?.onCustomViewHidden()
        videoCallback = null
        webView.visibility = View.VISIBLE
        webView.requestFocus()
        hideSystemUI()
        cursor.bringToFront()
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
