@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.assetguard.app.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.assetguard.app.navigation.Routes

@Composable
fun BottomNavigationShell(
    selectedRoute: String,
    onDashboard: () -> Unit,
    onAssets: () -> Unit,
    onAddOption: (phase: Int, key: String) -> Unit,
    onReminders: () -> Unit,
    onSettings: () -> Unit,
    content: @Composable () -> Unit
) {
    var addSheetVisible by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            NavigationBar(
                modifier = Modifier.fillMaxWidth(),
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                NavigationBarItem(
                    selected = selectedRoute == Routes.DASHBOARD,
                    onClick = onDashboard,
                    icon = {
                        Icon(Icons.Filled.Home, contentDescription = "Dashboard")
                    },
                    label = { BottomNavigationLabel("Dashboard") }
                )
                NavigationBarItem(
                    selected = selectedRoute == Routes.ASSETS,
                    onClick = onAssets,
                    icon = {
                        Icon(Icons.Outlined.Inventory2, contentDescription = "Assets")
                    },
                    label = { BottomNavigationLabel("Assets") }
                )
                Spacer(modifier = Modifier.weight(1f))
                NavigationBarItem(
                    selected = false,
                    onClick = onReminders,
                    icon = {
                        Icon(Icons.Filled.Notifications, contentDescription = "Reminders")
                    },
                    label = { BottomNavigationLabel("Reminders") }
                )
                NavigationBarItem(
                    selected = selectedRoute == Routes.SETTINGS,
                    onClick = onSettings,
                    icon = {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    },
                    label = { BottomNavigationLabel("Settings") }
                )
            }
            FloatingActionButton(
                onClick = { addSheetVisible = true },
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
    if (addSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { addSheetVisible = false },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            AddOptionsSheet(
                onDismiss = { addSheetVisible = false },
                onOptionSelected = { phase, key ->
                    addSheetVisible = false
                    onAddOption(phase, key)
                }
            )
        }
    }
}

@Composable
private fun BottomNavigationLabel(text: String) {
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 10.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.sp
        )
    )
}

@Composable
private fun AddOptionsSheet(
    onDismiss: () -> Unit,
    onOptionSelected: (phase: Int, key: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = "Add",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(16.dp))
        AddOptionButton(
            label = "Add manually",
            onClick = { onOptionSelected(2, "add") }
        )
        AddOptionButton(
            label = "Scan receipt — Coming in Phase 3",
            onClick = { onOptionSelected(3, "scan_receipt") }
        )
        AddOptionButton(
            label = "Scan barcode/QR — Coming in Phase 3",
            onClick = { onOptionSelected(3, "barcode") }
        )
        AddOptionButton(
            label = "Restore backup — Coming in Phase 4",
            onClick = { onOptionSelected(4, "backup") }
        )
        TextButton(
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Cancel")
        }
    }
}

@Composable
private fun AddOptionButton(
    label: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
    ) {
        Text(label)
    }
}
