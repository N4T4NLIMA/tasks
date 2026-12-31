package org.tasks.locale.ui.activity

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.widget.Toolbar
import dagger.hilt.android.AndroidEntryPoint
import net.dinglisch.android.tasker.TaskerPlugin
import org.tasks.R
import org.tasks.databinding.ActivityTaskerCreateBinding
import org.tasks.extensions.Context.openUri
import org.tasks.extensions.hideKeyboard
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.locale.bundle.TaskCreationBundle
import com.twofortyfouram.locale.api.Intent as LocaleIntent

@Suppress("DEPRECATION")
@AndroidEntryPoint
class TaskerCreateTaskActivity : ThemedInjectingAppCompatActivity(), Toolbar.OnMenuItemClickListener {

    private lateinit var binding: ActivityTaskerCreateBinding
    private var previousBundle: Bundle? = null
    private var isCancelled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityTaskerCreateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val toolbar = binding.toolbar.toolbar
        toolbar.setTitle(R.string.tasker_create_task)
        toolbar.navigationIcon = getDrawable(R.drawable.ic_outline_save_24px)
        toolbar.setNavigationOnClickListener { finish() }
        toolbar.setOnMenuItemClickListener(this)
        toolbar.inflateMenu(R.menu.menu_help)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                isCancelled = true
                finish()
            }
        })

        if (savedInstanceState != null) {
            previousBundle = savedInstanceState.getParcelable(TaskCreationBundle.EXTRA_BUNDLE)
            binding.title.setText(TaskCreationBundle(previousBundle).title)
        }
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        if (!isLocalePluginIntent() || savedInstanceState != null) {
            return
        }
        val bundle = intent.getBundleExtra(LocaleIntent.EXTRA_BUNDLE)
        if (bundle == null ||
            !TaskCreationBundle.isBundleValid(bundle) ||
            intent.getStringExtra(LocaleIntent.EXTRA_STRING_BLURB) == null
        ) {
            return
        }
        previousBundle = bundle
        val previous = TaskCreationBundle(bundle)
        binding.title.setText(previous.title)
        binding.dueDate.setText(previous.dueDate)
        binding.dueTime.setText(previous.dueTime)
        binding.priority.setText(previous.priority)
        binding.description.setText(previous.description)
    }

    override fun finish() {
        hideKeyboard()
        if (isLocalePluginIntent() && !isCancelled) {
            val result = Intent()
                .putExtra(LocaleIntent.EXTRA_BUNDLE, getResultBundle())
                .putExtra(LocaleIntent.EXTRA_STRING_BLURB, binding.title.trimmed())
            setResult(RESULT_OK, result)
        }
        super.finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(TaskCreationBundle.EXTRA_BUNDLE, previousBundle)
    }

    override fun onMenuItemClick(item: MenuItem): Boolean =
        if (item.itemId == R.id.menu_help) {
            openUri(R.string.url_tasker)
            true
        } else {
            onOptionsItemSelected(item)
        }

    private fun isLocalePluginIntent() =
        intent.action == LocaleIntent.ACTION_EDIT_CONDITION ||
            intent.action == LocaleIntent.ACTION_EDIT_SETTING

    private fun getResultBundle(): Bundle {
        val bundle = TaskCreationBundle().apply {
            title = binding.title.trimmed()
            dueDate = binding.dueDate.trimmed()
            dueTime = binding.dueTime.trimmed()
            priority = binding.priority.trimmed()
            description = binding.description.trimmed()
        }.build()
        if (TaskerPlugin.Setting.hostSupportsOnFireVariableReplacement(this)) {
            TaskerPlugin.Setting.setVariableReplaceKeys(
                bundle,
                arrayOf(
                    TaskCreationBundle.EXTRA_TITLE,
                    TaskCreationBundle.EXTRA_DUE_DATE,
                    TaskCreationBundle.EXTRA_DUE_TIME,
                    TaskCreationBundle.EXTRA_PRIORITY,
                    TaskCreationBundle.EXTRA_DESCRIPTION,
                ),
            )
        }
        return bundle
    }

    private fun TextView.trimmed() = text.toString().trim()
}
