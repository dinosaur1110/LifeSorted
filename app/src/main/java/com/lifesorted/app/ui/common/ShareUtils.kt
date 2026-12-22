package com.lifesorted.app.ui.common

import android.content.Context
import android.content.Intent

/**
 * Android share-sheet helper kept outside composable screens.
 */
object ShareUtils {

    fun sharePlainText(
        context: Context,
        text: String,
        chooserTitle: String
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle)
        context.startActivity(chooser)
    }
}
