package com.wind.mdm.ui.force_vpn


import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.wind.mdm.service.vpn.ProxyConfig
import com.wind.mdm.ui.home.HomeEvent
import com.wind.mdm.ui.home.ToggleButton
import com.wind.mdm.util.Routes
import com.wind.mdm.util.UiEvent



    @Composable
    fun ForceVpnScreen(
        onNavigate: (UiEvent.Navigate) -> Unit,
        viewModel: ForceVpnViewModel=hiltViewModel(),
        modifier: Modifier= Modifier

    )
    {
        val activity = LocalActivity.current

        val factoryResetDisabled by viewModel.forceProxy.collectAsState()


        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("") }

        Column (modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally

        )
        {

            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Host:") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = port,
                onValueChange = { port = it },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                label = { Text("Port:") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))



            ToggleButton(
                isOn = factoryResetDisabled,
                onToggle = { newValue ->
                    viewModel.onEvent(ForceVpnEvent.OnSetVpnEvent(newValue,activity,
                        ProxyConfig(host, port.toInt())
                    ))
                },
                modifier = modifier, "Force Proxy"
            )




        }

        }


