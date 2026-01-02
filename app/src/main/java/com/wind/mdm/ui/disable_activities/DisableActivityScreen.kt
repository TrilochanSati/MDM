package com.wind.mdm.ui.disable_activities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.protobuf.LazyStringArrayList.emptyList
import androidx.hilt.navigation.compose.hiltViewModel
import com.wind.mdm.ui.block_app.AppDetailItem
import com.wind.mdm.ui.block_app.BlockAppViewModel
import com.wind.mdm.util.UiEvent



@Composable
fun DisableActivityScreen(
    onNavigate: (UiEvent.Navigate) -> Unit,
    viewModel: BlockAppViewModel= hiltViewModel()
) {
    val blockedApp=viewModel.blockedApps.collectAsState(initial = kotlin.collections.emptyList())
    val scaffoldState= rememberScrollState()

    LaunchedEffect(Unit) {
        viewModel.loadInstalledApps()
    }
    Column(
        modifier = Modifier.padding(5.dp),


        ){
        Row(
            modifier = Modifier.padding(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Row(modifier= Modifier.weight(1f)) {
                Text(
                    text="App Name",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )


            }

            Row(
                horizontalArrangement = Arrangement.Absolute.Right,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text("Disable Activity",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )


            }





        }
        Spacer(modifier = Modifier.width(80.dp))


        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(10.dp)
        ) {
            items(blockedApp.value){
                    blockedApp->
                ActivityDetailItem(blockedApp=blockedApp, onEvent = viewModel::onEvent,
                    modifier = Modifier
                        .fillMaxSize()

                )
            }

        }





    }
}