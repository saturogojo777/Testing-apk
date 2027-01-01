@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.assetguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Document
import com.assetguard.app.data.local.DocumentStore
import com.assetguard.app.ui.common.PrivateImagePreview
import com.assetguard.app.ui.common.ScreenHeader
import java.io.File

@Composable
fun DocumentViewerScreen(
    document: Document?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { DocumentStore(context) }
    if (document == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = "Document", onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }
    if (!store.isImage(document.uri)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = document.label.ifBlank { "Document" }, onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PDF / unsupported preview",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "This attachment is retained in app-private storage. Image pinch-zoom is available for image documents; no PDF export or external upload is performed.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Text(
                    text = File(document.uri).name,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
        return
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformableState = rememberTransformableState { zoom: Float, pan: Offset, _: Float ->
        offset = Offset(offset.x + pan.x, offset.y + pan.y)
        scale = (scale * zoom).coerceIn(0.5f, 5f)
    }
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = document.label.ifBlank { "Document" }, onBack = onBack)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Black),
            contentAlignment = Alignment.Center
        ) {
            PrivateImagePreview(
                uri = document.uri,
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(state = transformableState)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                contentScale = ContentScale.Fit,
                contentDescription = "Pinch to zoom document"
            )
        }
    }
}
