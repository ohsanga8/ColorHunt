package com.example.colorhunt.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.ui.theme.swatch
import com.example.colorhunt.util.ColorMatcher
import com.example.colorhunt.util.ColorPhoto
import java.io.File
import java.util.UUID
import kotlinx.coroutines.delay

@Composable
fun CaptureScreen(
    targetColor: ColorItem,
    processing: Boolean,
    onPhoto: (File) -> Unit,
    onImport: (Uri) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun cameraAllowed() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(cameraAllowed()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onImport) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) granted = cameraAllowed() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) { if (!granted && !requested) { requested = true; permission.launch(Manifest.permission.CAMERA) } }

    BoxWithConstraints(modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 14.dp), contentAlignment = Alignment.TopCenter) {
        // A 3:4 viewfinder leaves room for the live score and the controls on short screens.
        val finderWidth = minOf(maxWidth, 460.dp, ((maxHeight - 120.dp) * .75f).coerceAtLeast(96.dp))
        Column(Modifier.width(finderWidth), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            var front by rememberSaveable { mutableStateOf(false) }
            var both by remember { mutableStateOf(false) }
            if (granted) {
                CameraPreview(Modifier.fillMaxWidth(), processing, onPhoto, onError, targetColor, front) { both = it }
            } else {
                Column(
                    Modifier.fillMaxWidth().aspectRatio(.75f).clip(RoundedCornerShape(22.dp)).background(HuntPalette.SkyPale).padding(24.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("카메라를 켜 볼까요?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text("색을 촬영하려면 카메라 권한이 필요해요.\n권한 없이 사진을 선택해도 시작할 수 있어요.", color = HuntPalette.Muted)
                    Spacer(Modifier.height(22.dp))
                    Button(onClick = { requested = true; permission.launch(Manifest.permission.CAMERA) }) { Text("카메라 권한 허용") }
                    TextButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                    }) { Text("권한 설정 열기") }
                }
            }
            val buttonColors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.White,
                contentColor = HuntPalette.Ink
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !processing,
                    modifier = Modifier.size(48.dp),
                    colors = buttonColors
                ) {
                    Icon(painterResource(R.drawable.ic_album), stringResource(R.string.choose_from_album))
                }
                Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    Row(
                        Modifier.background(Color.White, CircleShape).padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.size(30.dp).background(swatch(targetColor.hex), CircleShape))
                        Column {
                            Text(stringResource(R.string.capture_target), style = MaterialTheme.typography.labelSmall, color = HuntPalette.Muted)
                            Text(targetColor.name, color = HuntPalette.Ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                FilledIconButton(
                    onClick = { front = !front },
                    enabled = granted && both && !processing,
                    modifier = Modifier.size(48.dp),
                    colors = buttonColors
                ) {
                    Icon(painterResource(R.drawable.ic_camera_flip), stringResource(R.string.switch_camera))
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(modifier: Modifier, processing: Boolean, onPhoto: (File) -> Unit, onError: (String) -> Unit, target: ColorItem, front: Boolean, onBoth: (Boolean) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
    } }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    var ready by remember { mutableStateOf(false) }
    var capturing by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val latestPhoto by rememberUpdatedState(onPhoto)
    val latestError by rememberUpdatedState(onError)
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    DisposableEffect(lifecycleOwner, attempt, front) {
        var disposed = false
        var provider: ProcessCameraProvider? = null
        var boundPreview: Preview? = null
        ready = false; failure = null
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (!disposed) {
                try {
                    val cameraProvider = future.get(); provider = cameraProvider
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    boundPreview = preview
                    onBoth(cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) && cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA))
                    val selector = when {
                        front && cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> error("카메라가 없는 기기예요.")
                    }
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    ready = true
                } catch (_: Exception) { failure = "카메라를 열지 못했어요.\n사진을 선택해서 진행할 수도 있어요." }
            }
        }, mainExecutor)
        onDispose {
            disposed = true; ready = false
            boundPreview?.let { provider?.unbind(it, imageCapture) }
        }
    }
    var active by remember { mutableStateOf(true) }
    DisposableEffect(Unit) { active = true; onDispose { active = false } }
    var live by remember(target, front) { mutableStateOf<ColorMatcher.Match?>(null) }
    LaunchedEffect(ready, front, target) {
        if (!ready) return@LaunchedEffect
        val small = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        try {
            while (true) {
                val texture = previewView.findTexture()
                if (texture?.isAvailable == true && texture.getBitmap(small) != null) {
                    val region = ColorPhoto.region(32, 32, .5f, .5f)
                    // TextureView can return a transparent buffer before the first camera frame.
                    live = try {
                        ColorMatcher.compare(target.hex, ColorPhoto.extract(small, region))
                    } catch (_: IllegalArgumentException) { null }
                }
                delay(400)
            }
        } finally { small.recycle() }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(14.dp), color = Color.White, contentColor = HuntPalette.Ink) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(android.graphics.Color.parseColor(live?.foundHex ?: target.hex))))
                Text("닮은 정도", fontWeight = FontWeight.Bold)
                Text(live?.score?.toString() ?: "—")
                LinearProgressIndicator(progress = { (live?.score ?: 0) / 100f }, modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape), color = HuntPalette.Ink, trackColor = Color(0xFFEBEBEB), drawStopIndicator = {})
            }
        }
        Box(Modifier.fillMaxWidth().aspectRatio(.75f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF20323E))) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            if (ready && failure == null) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color.White, size.minDimension * .14f, style = Stroke(2.dp.toPx()))
                }
            }
            if (!ready) {
                Column(Modifier.align(Alignment.Center).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (failure == null) CircularProgressIndicator(color = Color.White)
                    else {
                        Text(failure.orEmpty(), color = Color.White)
                        TextButton(onClick = { attempt++ }) { Text("다시 연결", color = Color.White) }
                    }
                }
            }
        Button(
            onClick = {
                if (!ready || capturing || processing) return@Button
                capturing = true
                val file = File(context.cacheDir, "capture-${UUID.randomUUID()}.jpg")
                imageCapture.targetRotation = previewView.display?.rotation ?: android.view.Surface.ROTATION_0
                try {
                    imageCapture.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(), mainExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                capturing = false
                                if (active) latestPhoto(file) else file.delete()
                            }
                            override fun onError(exception: ImageCaptureException) {
                                capturing = false; file.delete()
                                if (active) latestError("촬영하지 못했어요. 카메라를 다시 열어 주세요.")
                            }
                        })
                } catch (_: Exception) { capturing = false; file.delete(); latestError("촬영을 시작하지 못했어요. 다시 시도해 주세요.") }
            }, enabled = ready && !capturing && !processing,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).size(64.dp).border(4.dp, Color.White, CircleShape)
                .semantics { contentDescription = "촬영하기" }, contentPadding = PaddingValues(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent), shape = CircleShape
        ) { Box(Modifier.size(48.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(target.hex)))) }
        }
    }
}

private fun View.findTexture(): TextureView? {
    if (this is TextureView) return this
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).findTexture()?.let { return it }
    return null
}
