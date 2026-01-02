package com.wind.mdm.ui.home

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.wind.mdm.util.Routes
import com.wind.mdm.util.UiEvent

@Composable
fun HomeScreen(
    onNavigate: (UiEvent.Navigate) -> Unit,
    viewModel: HomeViewModel=hiltViewModel(),
    modifier: Modifier= Modifier


){
    val activity = LocalActivity.current

    val factoryResetDisabled by viewModel.factoryResetDisabled.collectAsState()
    val hotspotDisabled by viewModel.hotspotDisabled.collectAsState()
    val osUpdateDisabled by viewModel.osUpdateDisabled.collectAsState()
    val whatsAppMediaBlocked by viewModel.whatsappMediaBlocked.collectAsState()
    val ipv6VpnEnabled by viewModel.ipv6VpnEnabled.collectAsState()
    val restrictPublicWifi by viewModel.restrictPublicWifi.collectAsState()
    val restrictTaskManager by viewModel.restrictTaskManager.collectAsState()
    val restrictAdb by viewModel.restrictAdb.collectAsState()
    val restrictApkInstall by viewModel.restrictApkInstall.collectAsState()
    val disableWebviewEnabled by viewModel.disableWebviewEnabled.collectAsState()



    Column (modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally

    )
    {

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick={
            onNavigate(UiEvent.Navigate(Routes.BLOCK_APP))

        }){
            Text("Block | Remove | Hide APPS")
        }





        ToggleButton(
            isOn = factoryResetDisabled,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.onRestrictFactoryReset(newValue))
            },
            modifier = modifier
            ,"Restrict factory reset"
        )

        ToggleButton(
            isOn = hotspotDisabled,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.onRestrictHotspot(newValue))
            },
            modifier = modifier
            ,"Restrict / Allow hotspot"
        )




        Button(onClick={
            onNavigate(UiEvent.Navigate(Routes.RESTRICT_ACTIVITY))

        }
,
            modifier = Modifier.fillMaxWidth()

        ){
            Text("Disable specified Activities")
        }


        ToggleButton(
            isOn = osUpdateDisabled,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.onOsUpdateDisabled(newValue))
            },
            modifier = modifier
            ,"Block OS Updates"
        )


        ToggleButton(
            isOn = ipv6VpnEnabled ,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.OnIpv4VpnEnabled(newValue,activity))
            },
            modifier = modifier
            ,"Force device to use IPv4 only"
        )


        ToggleButton(
            isOn = restrictPublicWifi ,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.OnRestrictPublicWifi(newValue))
            },
            modifier = modifier
            ,"Restrict Public Wi-Fi"
        )


        ToggleButton(
            isOn = restrictTaskManager ,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.OnRestrictTaskManager(newValue))
            },
            modifier = modifier
            ,"Control / Restrict Task Manager / Recent Apps"
        )

        ToggleButton(
            isOn = restrictAdb ,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.OnRestrictAdb(newValue))
            },
            modifier = modifier
            ,"Restrict ADB"
        )

        ToggleButton(
            isOn = restrictApkInstall ,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.OnRestrictApkInstall(newValue))
            },
            modifier = modifier
            ,"Restrict / Allow APK installation"
        )




        ToggleButton(
            isOn = whatsAppMediaBlocked,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.OnWhatsAppMediaBlocked(newValue,activity))
            },
            modifier = modifier
            ,"Restrict WhatsApp images/videos/status"
        )


        ToggleButton(
            isOn = disableWebviewEnabled,
            onToggle = { newValue ->
                viewModel.onEvent(HomeEvent.OnDisableWebview(newValue,activity))
            },
            modifier = modifier
            ,"Disable or control In-App Browser"
        )






        Button(onClick={
            onNavigate(UiEvent.Navigate(Routes.FORCE_PROXY))

        },
            modifier = Modifier.fillMaxWidth()

        ){
            Text("Force all web/app traffic through a specified proxy")
        }


    }

}

@Composable
fun ToggleButton(
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    text: String
) {
    Button(
        onClick = { onToggle(!isOn) },
        modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isOn) Color.Red else Color.Black,
            contentColor = Color.White
        )
    ) {
        Text(
            text = text + if (isOn) " ON" else " OFF",
            fontWeight = FontWeight.Bold
        )
    }
}