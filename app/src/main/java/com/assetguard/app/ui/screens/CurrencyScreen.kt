package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency

@Composable
fun CurrencyScreen(
    currentCurrency: DisplayCurrency,
    currentDateFormat: DateFormat,
    onCurrencySelected: (DisplayCurrency) -> Unit,
    onDateFormatSelected: (DateFormat) -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Currency & units", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Display currency",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            DisplayCurrency.entries.forEach { currency ->
                TextButton(
                    onClick = { onCurrencySelected(currency) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(currency.code)
                        Spacer(Modifier.weight(1f))
                        if (currency == currentCurrency) Text("Selected")
                    }
                }
            }
            Text(
                text = "Date format",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            DateFormat.entries.forEach { format ->
                TextButton(
                    onClick = { onDateFormatSelected(format) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(format.label)
                        Spacer(Modifier.weight(1f))
                        if (format == currentDateFormat) Text("Selected")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Amounts are reformatted in the selected display currency; no exchange-rate conversion is performed.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
