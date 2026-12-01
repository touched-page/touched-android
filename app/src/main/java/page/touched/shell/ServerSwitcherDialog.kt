package page.touched.shell

import android.content.Context
import android.text.InputType
import android.util.TypedValue
import android.widget.EditText
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog

object ServerSwitcherDialog {

    fun show(
        context: Context,
        serverPrefs: ServerPrefs,
        onUrlUpdated: (String) -> Unit,
    ) {
        val input = EditText(context).apply {
            setText(serverPrefs.getServerBaseUrl())
            setHint(R.string.server_dialog_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            isSingleLine = true
            setSelection(text.length)
        }

        val hPad = dp(context, 20)
        val vPad = dp(context, 10)
        val wrapper = FrameLayout(context).apply {
            setPadding(hPad, vPad, hPad, vPad)
            addView(input)
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.server_dialog_title)
            .setView(wrapper)
            .setPositiveButton(R.string.server_dialog_save, null)
            .setNeutralButton(R.string.server_dialog_reset) { _, _ ->
                onUrlUpdated(serverPrefs.resetToDefault())
            }
            .setNegativeButton(R.string.server_dialog_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val saved = serverPrefs.setServerBaseUrl(input.text.toString())
                if (saved == null) {
                    input.error = context.getString(R.string.server_dialog_invalid)
                    return@setOnClickListener
                }
                dialog.dismiss()
                onUrlUpdated(saved)
            }
        }
        dialog.show()
    }

    private fun dp(context: Context, value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }
}
