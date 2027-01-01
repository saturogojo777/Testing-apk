package com.assetguard.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.assetguard.app.ui.common.CameraPermissionNotice
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.common.openAppSettings
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.IOException
import java.util.concurrent.Executors

@androidx.annotation.OptIn(
    markerClass = [androidx.camera.core.ExperimentalGetImage::class]
)
private fun readMediaImage(proxy: androidx.camera.core.ImageProxy) = proxy.image

@Composable
fun BarcodeScanScreen(
    onBack: () -> Unit,
    onScan: (value: String, format: String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var permissionGranted by remember { mutableStateOf(hasCameraPermission(context)) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraLoading by remember { mutableStateOf(permissionGranted) }
    var torchEnabled by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var manualValue by remember { mutableStateOf("") }
    val scanner = remember(permissionGranted) {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_QR_CODE,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_CODE_39
                )
                .build()
        )
    }
    val analyzerExecutor = remember(permissionGranted) {
        Executors.newSingleThreadExecutor()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionGranted = it }

    DisposableEffect(permissionGranted, analyzerExecutor, scanner) {
        var provider: ProcessCameraProvider? = null
        var disposed = false
        camera = null
        torchEnabled = false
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
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    var lastScanAt = 0L
                    var lastValue = ""
                    var completed = false
                    analysis.setAnalyzer(analyzerExecutor) { proxy ->
                        val mediaImage = readMediaImage(proxy)
                        if (mediaImage == null || completed) {
                            proxy.close()
                            return@setAnalyzer
                        }
                        val input = InputImage.fromMediaImage(
                            mediaImage,
                            proxy.imageInfo.rotationDegrees
                        )
                        scanner.process(input)
                            .addOnSuccessListener { barcodes ->
                                val match = barcodes.firstOrNull {
                                    it.rawValue?.isNotBlank() == true && it.format in supportedFormats
                                }
                                val now = System.currentTimeMillis()
                                if (match != null && !completed &&
                                    (match.rawValue != lastValue || now - lastScanAt > 1_500L)
                                ) {
                                    if (now - lastScanAt >= 1_500L) {
                                        lastScanAt = now
                                        lastValue = match.rawValue.orEmpty()
                                        completed = true
                                        onScan(match.rawValue.orEmpty(), barcodeFormatName(match.format))
                                    }
                                }
                            }
                            .addOnFailureListener {
                                if (!disposed) error = it.message ?: "Barcode scan failed"
                            }
                            .addOnCompleteListener { proxy.close() }
                    }
                    cameraProvider.unbindAll()
                    camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        analysis
                    )
                    cameraLoading = false
                } catch (exception: Exception) {
                    if (!disposed) {
                        camera = null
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
            analyzerExecutor.shutdown()
            scanner.close()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Scan barcode / QR", onBack = onBack)
        if (!permissionGranted) {
            CameraPermissionNotice(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = { openAppSettings(context) },
                onGalleryFallback = { error = "Enter the code below, or use receipt capture for an image." },
                galleryLabel = "Enter code manually"
            )
        } else {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (cameraLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Starting camera…", style = MaterialTheme.typography.bodySmall)
                }
            }
            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (permissionGranted) {
                TextButton(
                    enabled = camera != null,
                    onClick = {
                        torchEnabled = !torchEnabled
                        camera?.cameraControl?.enableTorch(torchEnabled)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (torchEnabled) "Turn torch off" else "Turn torch on") }
            }
            OutlinedTextField(
                value = manualValue,
                onValueChange = { manualValue = it },
                label = { Text("Manual code entry") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (manualValue.isNotBlank()) onScan(manualValue.trim(), "MANUAL")
                },
                enabled = manualValue.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Use entered code") }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "EAN-13/8, UPC-A/E, QR, Code 128 and Code 39 work offline. Scanned values can only fill serialNumber, SKU, or model; no online product or warranty lookup is performed.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private val supportedFormats = setOf(
    Barcode.FORMAT_EAN_13,
    Barcode.FORMAT_EAN_8,
    Barcode.FORMAT_UPC_A,
    Barcode.FORMAT_UPC_E,
    Barcode.FORMAT_QR_CODE,
    Barcode.FORMAT_CODE_128,
    Barcode.FORMAT_CODE_39
)

private fun barcodeFormatName(format: Int): String = when (format) {
    Barcode.FORMAT_QR_CODE -> "QR_CODE"
    Barcode.FORMAT_EAN_13 -> "EAN_13"
    Barcode.FORMAT_EAN_8 -> "EAN_8"
    Barcode.FORMAT_UPC_A -> "UPC_A"
    Barcode.FORMAT_UPC_E -> "UPC_E"
    Barcode.FORMAT_CODE_128 -> "CODE_128"
    Barcode.FORMAT_CODE_39 -> "CODE_39"
    else -> format.toString()
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
