@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.assetguard.app.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.navigation.Routes

@Composable
fun BottomNavigationShell(
    selectedRoute: String,
    onDashboard: () -> Unit,
    onAssets: () -> Unit,
    onAdd: () -> Unit,
    onReminders: () -> Unit,
    onSettings: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            NavigationBar(modifier = Modifier.fillMaxWidth()) {
                NavigationBarItem(
                    selected = selectedRoute == Routes.DASHBOARD,
                    onClick = onDashboard,
                    icon = {
                        Icon(Icons.Filled.Home, contentDescription = "Dashboard")
                    },
                    label = { Text("Dashboard") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onAssets,
                    icon = {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = "Assets")
                    },
                    label = { Text("Assets") }
                )
                Spacer(modifier = Modifier.weight(1f))
                NavigationBarItem(
                    selected = false,
                    onClick = onReminders,
                    icon = {
                        Icon(Icons.Filled.Notifications, contentDescription = "Reminders")
                    },
                    label = { Text("Reminders") }
                )
                NavigationBarItem(
                    selected = selectedRoute == Routes.SETTINGS,
                    onClick = onSettings,
                    icon = {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    },
                    label = { Text("Settings") }
                )
            }
            FloatingActionButton(
                onClick = onAdd,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-24).dp)
                    .size(56.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
