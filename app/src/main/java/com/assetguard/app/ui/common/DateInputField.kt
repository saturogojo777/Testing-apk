@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.assetguard.app.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.FormatUtils
import java.time.ZoneId

/** Calendar-first date input with explicit clear and manual-override options. */
@Composable
fun DateInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    dateFormat: DateFormat,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    var manualEntry by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = !manualEntry,
            singleLine = true,
            label = { Text(label) },
            isError = error != null,
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(Icons.Filled.DateRange, contentDescription = "Choose date")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Row {
            TextButton(onClick = { onValueChange("") }) { Text("Clear") }
            TextButton(onClick = { manualEntry = !manualEntry }) {
                Text(if (manualEntry) "Use calendar" else "Type manually")
            }
        }
    }

    if (showPicker) {
        val initialDate = FormatUtils.parseDate(value, dateFormat)
        val initialMillis = initialDate?.let {
            FormatUtils.toEpoch(it, ZoneId.of("UTC"))
        } ?: System.currentTimeMillis()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { selected ->
                            val formatted = FormatUtils.formatDate(
                                selected,
                                dateFormat,
                                ZoneId.of("UTC")
                            )
                            onValueChange(if (formatted == "—") "" else formatted)
                        }
                        showPicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
