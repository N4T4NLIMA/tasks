/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.astrid.gtasks.auth

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.auth.PlatformSignIn
import org.tasks.dialogs.showProgress
import org.tasks.gtasks.accountErrorMessage
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class GtasksLoginActivity : AppCompatActivity() {
    @Inject lateinit var theme: Theme
    @Inject lateinit var googleSignIn: PlatformSignIn

    private var progressDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            try {
                googleSignIn.signIn(loginHint = null) {
                    progressDialog = showProgress(theme, getString(R.string.gtasks_GLA_authenticating))
                }
                setResult(RESULT_OK)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setResult(RESULT_CANCELED, Intent().putExtra(EXTRA_ERROR, accountErrorMessage(e)))
            } finally {
                progressDialog?.dismiss()
                finish()
            }
        }
    }

    companion object {
        const val EXTRA_ERROR = "extra_error"
    }
}
