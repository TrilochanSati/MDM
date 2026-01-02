package com.wind.mdm.ui.block_app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wind.mdm.data.BlockedApp


@Composable
fun AppDetailItem(
    blockedApp: BlockedApp,
    onEvent: (BlockAppEvent) -> Unit,
    modifier: Modifier= Modifier
)
{
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
        ) {

            Row(modifier= Modifier.weight(1f)) {
                Text(
                    text=blockedApp.appName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )


            }

        Row(
            horizontalArrangement = Arrangement.Absolute.Right,
            verticalAlignment = Alignment.CenterVertically
        ) {


            IconButton(onClick = {
                onEvent(BlockAppEvent.OnDeleteAppClick(blockedApp))
            }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete"
                )
            }
            Spacer(modifier = Modifier.width(8.dp))

            Checkbox(
                checked = blockedApp.blocked,
                onCheckedChange = {
                        isChecked ->
                    onEvent(BlockAppEvent.OnBlockChanged(blockedApp.packageName,isChecked))
                }
            )

            Spacer(modifier = Modifier.width(8.dp))

            Checkbox(
                checked = blockedApp.hidden,
                onCheckedChange = {
                        isChecked ->
                    onEvent(BlockAppEvent.OnHideChanged(blockedApp.packageName,isChecked))
                }
            )
        }





    }
}