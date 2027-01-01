package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Category
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.LocalAssetGuardColors

@Composable
fun CategoriesScreen(
    categories: List<Category>?,
    onBack: () -> Unit,
    onCreate: (String) -> Unit,
    onRename: (Category) -> Unit,
    onDelete: (Long) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var newCategory by rememberSaveable { mutableStateOf("") }
    var createError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Categories", onBack = onBack)
        if (categories == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            OutlinedTextField(
                value = newCategory,
                onValueChange = {
                    newCategory = it
                    createError = null
                },
                label = { Text("New custom category") },
                singleLine = true,
                isError = createError != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (createError != null) {
                Text(
                    text = createError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Button(
                onClick = {
                    val name = newCategory.trim()
                    when {
                        name.isEmpty() -> createError = "Category name is required"
                        categories.any { it.name.equals(name, ignoreCase = true) } ->
                            createError = "Category already exists"
                        else -> {
                            onCreate(name)
                            newCategory = ""
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 48.dp)
            ) {
                Text("Create category")
            }
            Spacer(Modifier.height(16.dp))
            categories.forEach { category ->
                CategoryRow(
                    category = category,
                    onRename = onRename,
                    onDelete = onDelete
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = "Deleting a custom category transactionally moves its assets to Uncategorized.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    onRename: (Category) -> Unit,
    onDelete: (Long) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var name by rememberSaveable(category.id) { mutableStateOf(category.name) }
    var error by remember(category.id) { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = if (category.isSystem) "${category.name} · System" else category.name,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.titleMedium
        )
        if (category.isSystem) {
            Text(
                text = "System categories cannot be renamed or deleted.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                label = { Text("Category name") },
                singleLine = true,
                isError = error != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            error = "Category name is required"
                        } else {
                            onRename(category.copy(name = trimmed))
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Rename")
                }
                TextButton(
                    onClick = { onDelete(category.id) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            }
        }
    }
}
