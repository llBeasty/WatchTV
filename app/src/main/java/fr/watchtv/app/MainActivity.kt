
package fr.watchtv.app

import android.app.Activity
import android.os.Bundle
import android.view.*
import android.webkit.*
import android.widget.FrameLayout
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {

    private lateinit var root: FrameLayout
    private lateinit var webView: WebView
    private lateinit var cursor: TextView

    private var videoView: View? = null
    private var videoCallback: WebChromeClient.CustomViewCallback? = null
    private var cursorX = 300f
    private var cursorY = 300f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)

        root = FrameLayout(this)
        setContentView(root)

        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.javaScriptCanOpenWindowsAutomatically = false
        webView.settings.setSupportMultipleWindows(false)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                view.loadUrl(request.url.toString())
                return true
            }

            override fun shouldOverrideUrlLoading(
                view: WebView,
                url: String
            ): Boolean {
                view.loadUrl(url)
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {

            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message
            ): Boolean {
                val transport = resultMsg.obj as WebView.WebViewTransport
                transport.webView = webView
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowCustomView(
                view: View,
                callback: CustomViewCallback
            ) {
                videoView = view
                videoCallback = callback
                root.addView(view, FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                ))
                cursor.bringToFront()
            }

            override fun onHideCustomView() {
                closeVideo()
            }
        }

        root.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        cursor = TextView(this)
        cursor.text = "●"
        cursor.textSize = 25f
        cursor.setTextColor(Color.RED)
        root.addView(cursor)

        root.post {
            cursorX = root.width / 2f
            cursorY = root.height / 2f
            moveCursor()
        }

        webView.loadUrl("https://watchwrestling.ae")
    }

    private fun moveCursor() {
        cursor.x = cursorX
        cursor.y = cursorY
        cursor.bringToFront()
    }

    private fun scrollPage(direction: Int) {
        webView.scrollBy(0, direction * 80)
    }

    private fun clickAtCursor() {
        val target = videoView ?: webView
        val rootPosition = IntArray(2)
        val targetPosition = IntArray(2)

        root.getLocationOnScreen(rootPosition)
        target.getLocationOnScreen(targetPosition)

        val x = cursorX + rootPosition[0] - targetPosition[0]
        val y = cursorY + rootPosition[1] - targetPosition[1]

        val down = MotionEvent.obtain(
            System.currentTimeMillis(),
            System.currentTimeMillis(),
            MotionEvent.ACTION_DOWN, x, y, 0
        )

        val up = MotionEvent.obtain(
            System.currentTimeMillis(),
            System.currentTimeMillis() + 100,
            MotionEvent.ACTION_UP, x, y, 0
        )

        target.dispatchTouchEvent(down)
        target.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    cursorX = (cursorX - 25).coerceAtLeast(0f)
                    moveCursor()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    cursorX = (cursorX + 25).coerceAtMost(root.width - 30f)
                    moveCursor()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (event.repeatCount == 0) {
                        cursorY = (cursorY - 25).coerceAtLeast(0f)
                        moveCursor()
                    } else scrollPage(-1)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (event.repeatCount == 0) {
                        cursorY = (cursorY + 25).coerceAtMost(root.height - 30f)
                        moveCursor()
                    } else scrollPage(1)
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

    private fun closeVideo() {
        videoView?.let { root.removeView(it) }
        videoView = null
        videoCallback?.onCustomViewHidden()
        videoCallback = null
        cursor.bringToFront()
    }

    override fun onBackPressed() {
        if (videoView != null) {
            closeVideo()
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
