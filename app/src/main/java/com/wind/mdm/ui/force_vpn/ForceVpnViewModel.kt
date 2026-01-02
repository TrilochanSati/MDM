package com.wind.mdm.ui.force_vpn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wind.mdm.data.PolicyRepository
import com.wind.mdm.service.vpn.VpnPermissionManager
import com.wind.mdm.ui.home.HomeEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject



@HiltViewModel
class ForceVpnViewModel @Inject constructor(
    private val repo: PolicyRepository
): ViewModel() {

    val forceProxy =
        repo.forceProxy.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )



    fun onEvent(forceVpnEvent: ForceVpnEvent) {
        when (forceVpnEvent) {
            is ForceVpnEvent.OnSetVpnEvent -> {

                if(forceVpnEvent.allow) {
                    viewModelScope.launch {
                        repo.setForceProxyVpnEnabled(forceVpnEvent.allow)
                        forceVpnEvent.activity?.let { act ->
                            VpnPermissionManager.startForceProxyVpn(act,forceVpnEvent.proxyConfig)

                            VpnPermissionManager.requestVpnPermission(act)

                        }


                    }
                }
                else{
                    viewModelScope.launch {
                        repo.setForceProxyVpnEnabled(forceVpnEvent.allow)
                        forceVpnEvent.activity?.let { act ->
                            VpnPermissionManager.stopForceProxyVpn(forceVpnEvent.activity)

                        }
                    }


                }

            }

        }
    }}



