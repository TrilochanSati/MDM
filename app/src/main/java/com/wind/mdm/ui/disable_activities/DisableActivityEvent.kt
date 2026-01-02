package com.wind.mdm.ui.disable_activities

sealed class DisableActivityEvent {

    data class OnActivityDisableClick(val name:String): DisableActivityEvent()
}