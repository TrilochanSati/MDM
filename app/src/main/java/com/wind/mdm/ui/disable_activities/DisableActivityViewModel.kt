package com.wind.mdm.ui.disable_activities

import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wind.mdm.data.MdmRepository
import com.wind.mdm.ui.block_app.BlockAppEvent
import com.wind.mdm.util.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class DisableActivityViewModel @Inject constructor(
    private val repository: MdmRepository
): ViewModel() {
    val blockedApps = repository.getBlockedApps()

    private val _uiEvent= Channel<UiEvent>()
    val uiEvent=_uiEvent.receiveAsFlow()

    fun onEvent(event: BlockAppEvent){
        when(event){
            is BlockAppEvent.OnBlockChanged -> {
                viewModelScope.launch {
                    repository.blockApp(packageName = event.packageName, blocked = event.blocked)
                }
            }
            is BlockAppEvent.OnHideChanged -> {
                viewModelScope.launch {
                    repository.hideApp(packageName = event.packageName, hide = event.hide)
                }
            }
            is BlockAppEvent.OnDeleteAppClick ->{
                viewModelScope.launch {
                    repository.deleteApp(event.blockedApp)
                }
            }

        }

    }




    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.syncInstalledApps()
        }
    }



}