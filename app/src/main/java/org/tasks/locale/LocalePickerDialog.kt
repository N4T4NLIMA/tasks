package org.tasks.locale

import org.tasks.themes.Theme
import org.tasks.dialogs.composeDialog
import org.tasks.dialogs.DialogRadioItem
import org.tasks.dialogs.DialogCard
import org.tasks.dialogs.DialogAction
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import android.app.Dialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.xmlpull.v1.XmlPullParser
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class LocalePickerDialog : DialogFragment() {
    @Inject lateinit var theme: Theme
    @Inject lateinit var locale: Locale

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val locales = ArrayList<Locale>()
        val xrp = resources.getXml(R.xml.locales_config)
        var event = xrp.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && xrp.name == "locale") {
                locales.add(Locale.forLanguageTag(xrp.getAttributeValue(0)))
            }
            event = xrp.next()
        }
        val display = locales.map { it.getDisplayName(it) }
        val selected = display.indexOf(locale.getDisplayName(locale))
        return composeDialog(theme) {
            DialogCard(
                dismiss = DialogAction(getString(R.string.cancel)) { dismiss() },
            ) {
                LazyColumn(
                    state = rememberLazyListState(selected.coerceAtLeast(0)),
                ) {
                    itemsIndexed(display) { index, name ->
                        DialogRadioItem(text = name, selected = index == selected) {
                            parentFragmentManager.setFragmentResult(
                                REQUEST_KEY,
                                bundleOf(EXTRA_LOCALE to locales[index].toLanguageTag())
                            )
                            dismiss()
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_LOCALE = "extra_locale"
        const val REQUEST_KEY = "locale_picker_result"

        fun newLocalePickerDialog(): LocalePickerDialog = LocalePickerDialog()
    }
}
