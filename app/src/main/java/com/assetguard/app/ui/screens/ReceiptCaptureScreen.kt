package com.assetguard.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.assetguard.app.data.local.DocumentStore
import com.assetguard.app.data.local.ReceiptCapture
import com.assetguard.app.data.local.StoredDocumentFile
import com.assetguard.app.ui.common.CameraPermissionNotice
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.common.openAppSettings
import com.assetguard.app.util.OfflineOcr
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun ReceiptCaptureScreen(
    onBack: () -> Unit,
    onReview: (ReceiptCapture) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val store = remember { DocumentStore(context) }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var permissionGranted by remember { mutableStateOf(hasCameraPermission(context)) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraLoading by remember { mutableStateOf(permissionGranted) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionGranted = it }
    suspend fun processStoredImage(stored: StoredDocumentFile) {
        var ocrError: String? = null
        val rawText = try {
            OfflineOcr.recognize(context, stored.uri)
        } catch (_: Exception) {
            ocrError = "OCR is unavailable or the image is too unclear. Review and enter the fields manually; the photo is saved."
            ""
        }
        onReview(ReceiptCapture(stored.uri, rawText, ocrError))
    }

    fun processImageUri(uri: Uri) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                val stored = store.importImage(uri)
                processStoredImage(stored)
            } catch (exception: Exception) {
                error = exception.message ?: "Unable to import this image"
            } finally {
                busy = false
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) processImageUri(uri) }
    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) processImageUri(uri) }

    fun takePicture() {
        val capture = imageCapture ?: return
        if (busy) return
        busy = true
        error = null
        val temporary = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(temporary).build()
        capture.takePicture(
            options,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    scope.launch {
                        try {
                            val stored = store.importCameraFile(temporary)
                            processStoredImage(stored)
                        } catch (exception: Exception) {
                            error = exception.message ?: "Unable to save this photo"
                        } finally {
                            temporary.delete()
                            busy = false
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    temporary.delete()
                    busy = false
                    error = exception.message ?: "Camera capture failed"
                }
            }
        )
    }

    DisposableEffect(permissionGranted) {
        var provider: ProcessCameraProvider? = null
        var disposed = false
        imageCapture = null
        if (!permissionGranted) {
            cameraLoading = false
        } else {
            cameraLoading = true
            error = null
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                try {
                    val cameraProvider = providerFuture.get()
                    provider = cameraProvider
                    if (disposed) {
                        cameraProvider.unbindAll()
                        return@addListener
                    }
                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                    if (!cameraProvider.hasCamera(cameraSelector)) {
                        cameraLoading = false
                        error = "No camera is available on this device."
                        return@addListener
                    }
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        capture
                    )
                    imageCapture = capture
                    cameraLoading = false
                } catch (exception: Exception) {
                    if (!disposed) {
                        imageCapture = null
                        cameraLoading = false
                        error = "Camera could not start. " +
                            (exception.message ?: "Camera binding failed; check camera availability.")
                    }
                }
            }, ContextCompat.getMainExecutor(context))
        }
        onDispose {
            disposed = true
            provider?.unbindAll()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Scan receipt", onBack = onBack)
        if (!permissionGranted) {
            CameraPermissionNotice(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = { openAppSettings(context) },
                onGalleryFallback = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
        } else {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (cameraLoading) {
                    Row(
                        horizontalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Starting camera…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (busy) CircularProgressIndicator()
                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = ::takePicture,
                    enabled = !busy && imageCapture != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Capture receipt") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Photo picker") }
                    TextButton(
                        onClick = { documentPicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Import image") }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Images stay in app-private storage. OCR runs offline on this device.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
