package org.tasks.locale.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.extensions.Context.openUri
import org.tasks.extensions.hideKeyboard
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.locale.TaskerHost
import org.tasks.locale.bundle.TaskCreationBundle
import org.tasks.themes.TasksTheme
import com.twofortyfouram.locale.api.Intent as LocaleIntent

@AndroidEntryPoint
class TaskerCreateTaskActivity : ThemedInjectingAppCompatActivity() {

    private var taskTitle by mutableStateOf("")
    private var dueDate by mutableStateOf("")
    private var dueTime by mutableStateOf("")
    private var priority by mutableStateOf("")
    private var description by mutableStateOf("")
    private var isCancelled = false

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState != null) {
            savedInstanceState.getBundle(TaskCreationBundle.EXTRA_BUNDLE)?.let(::restore)
        } else if (isLocalePluginIntent()) {
            val bundle = intent.getBundleExtra(LocaleIntent.EXTRA_BUNDLE)
            if (bundle != null &&
                TaskCreationBundle.isBundleValid(bundle) &&
                intent.getStringExtra(LocaleIntent.EXTRA_STRING_BLURB) != null
            ) {
                restore(bundle)
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                isCancelled = true
                finish()
            }
        })

        setContent {
            TasksTheme(
                theme = tasksTheme.themeBase.index,
                primary = tasksTheme.themeColor.primaryColor,
            ) {
                Content()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Content() {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.tasker_create_task)) },
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_outline_save_24px),
                                contentDescription = stringResource(R.string.save),
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { openUri(R.string.url_tasker) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_outline_help_outline_24px),
                                contentDescription = stringResource(R.string.help),
                            )
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Field(
                    R.string.TEA_title_hint,
                    taskTitle,
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                ) { taskTitle = it }
                Field(R.string.due_date, dueDate) { dueDate = it }
                Field(R.string.due_time, dueTime) { dueTime = it }
                Field(R.string.TEA_importance_label, priority) { priority = it }
                Field(R.string.TEA_note_label, description, singleLine = false) { description = it }
            }
        }
    }

    @Composable
    private fun Field(
        label: Int,
        value: String,
        keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
        singleLine: Boolean = true,
        onValueChange: (String) -> Unit,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(stringResource(label)) },
            keyboardOptions = keyboardOptions,
            singleLine = singleLine,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    override fun finish() {
        hideKeyboard()
        if (isLocalePluginIntent() && !isCancelled) {
            val result = Intent()
                .putExtra(LocaleIntent.EXTRA_BUNDLE, getResultBundle())
                .putExtra(LocaleIntent.EXTRA_STRING_BLURB, taskTitle.trim())
            setResult(RESULT_OK, result)
        }
        super.finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBundle(TaskCreationBundle.EXTRA_BUNDLE, buildBundle())
    }

    private fun restore(bundle: Bundle) {
        val previous = TaskCreationBundle(bundle)
        taskTitle = previous.title.orEmpty()
        dueDate = previous.dueDate.orEmpty()
        dueTime = previous.dueTime.orEmpty()
        priority = previous.priority.orEmpty()
        description = previous.description.orEmpty()
    }

    private fun isLocalePluginIntent() =
        intent.action == LocaleIntent.ACTION_EDIT_CONDITION ||
            intent.action == LocaleIntent.ACTION_EDIT_SETTING

    private fun buildBundle() = TaskCreationBundle().also {
        it.title = taskTitle.trim()
        it.dueDate = dueDate.trim()
        it.dueTime = dueTime.trim()
        it.priority = priority.trim()
        it.description = description.trim()
    }.build()

    private fun getResultBundle(): Bundle {
        val bundle = buildBundle()
        if (TaskerHost.supportsVariableReplacement(this)) {
            TaskerHost.setVariableReplaceKeys(
                bundle,
                listOf(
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
}
