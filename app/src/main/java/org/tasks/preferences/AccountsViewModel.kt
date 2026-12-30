package org.tasks.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import org.tasks.data.dao.CaldavDao
import javax.inject.Inject

@HiltViewModel
class AccountsViewModel @Inject constructor(
    caldavDao: CaldavDao,
) : ViewModel() {
    val accounts = caldavDao.watchAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
