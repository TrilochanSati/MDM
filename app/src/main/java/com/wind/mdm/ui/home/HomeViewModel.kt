package com.wind.mdm.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wind.mdm.data.PolicyRepository
import com.wind.mdm.service.vpn.VpnPermissionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: PolicyRepository
): ViewModel() {

    val factoryResetDisabled =
        repo.factoryResetDisabled.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val hotspotDisabled =
        repo.hotspotDisabled.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val osUpdateDisabled =
        repo.osUpdateDisabled.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val whatsappMediaBlocked =
        repo.whatsappMediaBlocked.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val ipv6VpnEnabled =
        repo.ipv6VpnEnabled.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val restrictPublicWifi =
        repo.restrictPublicWifi.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val restrictTaskManager =
        repo.restrictTaskManager.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val restrictAdb =
        repo.restrictAdb.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val restrictApkInstall =
        repo.restrictApkInstall.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    val disableWebviewEnabled =
        repo.disableWebview.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            false
        )

    fun onEvent(homeEvent: HomeEvent) {
        when (homeEvent) {
            is HomeEvent.onRestrictFactoryReset -> {
                viewModelScope.launch {
                    repo.setFactoryResetDisabled(homeEvent.allow)
                }

            }

            is HomeEvent.onRestrictHotspot -> {
                viewModelScope.launch {
                    repo.setHotspotDisabled(homeEvent.allow)
                }

            }

            is HomeEvent.onOsUpdateDisabled -> {
                viewModelScope.launch {
                    repo.setOsUpdateDisabled(homeEvent.allow)
                }

            }

            is HomeEvent.OnWhatsAppMediaBlocked -> {
                if(homeEvent.allow) {
                    viewModelScope.launch {
                        repo.setWhatsAppMediaBlocked(homeEvent.allow)
                        homeEvent.activity?.let { act ->
                            VpnPermissionManager.startWhatsAppVpn(act)

                        }


                    }
                }
                else{
                    viewModelScope.launch {
                        repo.setWhatsAppMediaBlocked(homeEvent.allow)
                        homeEvent.activity?.let { act ->
                            VpnPermissionManager.stopWhatsAppVpn(homeEvent.activity)

                        }
                        }


                    }


                }

            is HomeEvent.OnIpv4VpnEnabled -> {
                if(homeEvent.allow) {
                    viewModelScope.launch {
                        repo.setIpv4VpnEnabled(homeEvent.allow)
                        homeEvent.activity?.let { act ->
                            VpnPermissionManager.startIpv4Vpn(act)

                            VpnPermissionManager.requestVpnPermission(act)

                        }


                    }
                }
                else{
                    viewModelScope.launch {
                        repo.setIpv4VpnEnabled(homeEvent.allow)
                        homeEvent.activity?.let { act ->
                            VpnPermissionManager.stopIpv4Vpn(homeEvent.activity)

                        }
                    }


                }


            }

            is HomeEvent.OnRestrictPublicWifi ->{

                viewModelScope.launch {
                    repo.setRestrictPublicWifi(homeEvent.allow)
                }
            }

            is HomeEvent.OnRestrictTaskManager ->{

                viewModelScope.launch {
                    repo.setTaskManagerRestricted(homeEvent.allow)
                }
            }

            is HomeEvent.OnRestrictAdb ->{
                viewModelScope.launch {
                    repo.setRestrictAdb(homeEvent.allow)
                }
            }

            is HomeEvent.OnRestrictApkInstall ->{
                viewModelScope.launch {
                    repo.setRestrictApkInstall(homeEvent.allow)
                }
            }

            is HomeEvent.OnDisableWebview -> {
                if(homeEvent.allow) {
                    viewModelScope.launch {
                        repo.setWebViewDisabled(homeEvent.allow)
                        homeEvent.activity?.let { act ->
                            VpnPermissionManager.startDisableWebViewVpn(act)

                            VpnPermissionManager.requestVpnPermission(act)

                        }


                    }
                }
                else{
                    viewModelScope.launch {
                        repo.setWebViewDisabled(homeEvent.allow)
                        homeEvent.activity?.let { act ->
                            VpnPermissionManager.stopWebViewVpn(homeEvent.activity)

                        }
                    }


                }
            }

            }
        }
    }