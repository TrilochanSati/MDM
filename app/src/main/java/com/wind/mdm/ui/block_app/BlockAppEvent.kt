package com.wind.mdm.ui.block_app

import com.wind.mdm.data.BlockedApp

sealed class BlockAppEvent {

    data class OnBlockChanged(val packageName: String,val blocked: Boolean): BlockAppEvent()
    data class OnHideChanged(val packageName: String,val hide: Boolean): BlockAppEvent()
    data class OnDeleteAppClick(val blockedApp: BlockedApp) : BlockAppEvent()

}