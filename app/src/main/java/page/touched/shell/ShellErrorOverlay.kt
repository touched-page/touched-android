package page.touched.shell

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class ShellErrorOverlay(
    context: Context,
    onRetry: () -> Unit,
    onSwitchServer: () -> Unit,
) {
    private val messageView: TextView
    val root: LinearLayout

    init {
        val dp12 = dp(context, 12)
        val dp16 = dp(context, 16)
        val dp24 = dp(context, 24)

        messageView = TextView(context).apply {
            setText(R.string.load_error_message)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp16)
        }

        val retryButton = Button(context).apply {
            setText(R.string.load_error_retry)
            setOnClickListener { onRetry() }
        }

        val switchButton = Button(context).apply {
            setText(R.string.load_error_switch)
            setOnClickListener { onSwitchServer() }
        }

        val buttonRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(retryButton)
            addView(
                switchButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { marginStart = dp12 },
            )
        }

        root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
            setPadding(dp24, dp24, dp24, dp24)
            addView(messageView)
            addView(buttonRow)
        }
    }

    fun show() {
        root.visibility = View.VISIBLE
    }

    fun hide() {
        root.visibility = View.GONE
    }

    fun applyTheme(bgColor: Int, fgColor: Int) {
        root.setBackgroundColor(bgColor)
        messageView.setTextColor(fgColor)
    }

    private fun dp(context: Context, value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }
}
