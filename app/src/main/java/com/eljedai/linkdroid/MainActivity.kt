package com.eljedai.linkdroid

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.viewModels
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val vm: AdbViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestDiscoveryPermission()
        setContent {
            LinkDroidRoot(vm) { finish() }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onAppForeground()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            vm.restartDiscovery()
        }
    }

    private fun requestDiscoveryPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.NEARBY_WIFI_DEVICES
        } else {
            Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission), 7)
        }
    }
}

@Composable
private fun LinkDroidRoot(vm: AdbViewModel, onExit: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("linkdroid-settings", Context.MODE_PRIVATE)
    }
    var lightMode by rememberSaveable {
        mutableStateOf(preferences.getBoolean("light_mode", false))
    }
    var manualEnabled by rememberSaveable {
        mutableStateOf(preferences.getBoolean("manual_enabled", false))
    }
    LinkDroidTheme(light = lightMode) {
        LinkDroidApp(
            vm = vm,
            lightMode = lightMode,
            manualEnabled = manualEnabled,
            onManualEnabledChange = { enabled ->
                manualEnabled = enabled
                preferences.edit().putBoolean("manual_enabled", enabled).apply()
            },
            onToggleTheme = {
                val next = !lightMode
                lightMode = next
                preferences.edit().putBoolean("light_mode", next).apply()
            },
            onExit = onExit,
        )
    }
}

@Composable
private fun LinkDroidApp(
    vm: AdbViewModel,
    lightMode: Boolean,
    manualEnabled: Boolean,
    onManualEnabledChange: (Boolean) -> Unit,
    onToggleTheme: () -> Unit,
    onExit: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingUninstall by remember { mutableStateOf<String?>(null) }
    var renameOpen by remember { mutableStateOf(false) }
    var infoOpen by remember { mutableStateOf(false) }
    var exitOpen by remember { mutableStateOf(false) }
    var manualOpen by remember { mutableStateOf(false) }
    var manualWarningOpen by remember { mutableStateOf(false) }
    val hazeState = rememberHazeState()
    val snackbarHostState = remember { SnackbarHostState() }
    var lastMessage by remember { mutableStateOf(state.message) }
    val showBar = state.connected && state.screen != Screen.SCAN

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.installApk(uri)
    }

    LaunchedEffect(state.message) {
        if (state.message.isNotBlank() && state.message != lastMessage) {
            lastMessage = state.message
            if (state.screen != Screen.SCAN) {
                snackbarHostState.showSnackbar(state.message)
            }
        }
    }

    BackHandler {
        exitOpen = true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState),
            ) {
                when (state.screen) {
                    Screen.SCAN -> ScanScreen(
                        state = state,
                        contentPadding = padding,
                        onSelect = vm::selectCandidate,
                        onDisconnect = vm::disconnect,
                        onRename = { renameOpen = true },
                        onRescan = vm::rescan,
                        onOpenDevice = { vm.openScreen(Screen.DEVICE) },
                    )

                    Screen.DEVICE -> DeviceScreen(
                        state = state,
                        contentPadding = padding,
                        onRefresh = { vm.loadDeviceStatus(silent = true) },
                    )

                    Screen.APPS -> AppsScreen(
                        state = state,
                        contentPadding = padding,
                        onInstall = {
                            picker.launch(
                                arrayOf(
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                ),
                            )
                        },
                        onRefresh = vm::refreshPackages,
                        onQuery = vm::setQuery,
                        onUninstall = { pendingUninstall = it },
                        onToggleHidden = vm::toggleHidden,
                        onReEnable = vm::reEnableApp,
                    )

                    Screen.SCREEN -> DisplayScreen(
                        vm = vm,
                        state = state,
                        contentPadding = padding,
                    )

                    Screen.SOUNDS -> SoundsScreen(
                        vm = vm,
                        state = state,
                        contentPadding = padding,
                    )

                    Screen.FILES -> FilesScreen(
                        vm = vm,
                        state = state,
                        contentPadding = padding,
                    )
                }
            }

            GlassTopBar(
                lightMode = lightMode,
                onToggleTheme = onToggleTheme,
                onInfo = { infoOpen = true },
                onScan = vm::goToScan,
                manualEnabled = manualEnabled,
                onManualCode = { manualOpen = true },
                screen = state.screen,
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.9f)
                    .padding(top = padding.calculateTopPadding() + 10.dp),
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        bottom = padding.calculateBottomPadding() + if (showBar) 96.dp else 24.dp,
                    ),
            )

            if (showBar) {
                GlassNavBar(
                    screen = state.screen,
                    hazeState = hazeState,
                    onSelect = { screen -> vm.openScreen(screen) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.9f)
                        .padding(bottom = padding.calculateBottomPadding() + 14.dp),
                )
            }
        }
    }

    if (infoOpen) {
        InfoDialog(
            manualEnabled = manualEnabled,
            onToggleManual = {
                val next = !manualEnabled
                onManualEnabledChange(next)
                infoOpen = false
                if (next) {
                    manualWarningOpen = true
                } else {
                    Toast.makeText(context, "Código manual desactivado", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { infoOpen = false },
        )
    }

    if (manualWarningOpen) {
        AlertDialog(
            onDismissRequest = { manualWarningOpen = false },
            containerColor = Surface,
            title = { Text("Código manual habilitado") },
            text = {
                Text(
                    "Está en el menú de tres puntos → Código manual.\n" +
                        "Se ejecuta como shell, sin root.\n" +
                        "Para desactivarlo, toca 3 veces la versión en Información.",
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = { manualWarningOpen = false }) { Text("Entendido") }
            },
        )
    }

    if (manualOpen && manualEnabled) {
        ManualCodeDialog(
            vm = vm,
            state = state,
            onClose = { manualOpen = false },
            onDisable = {
                onManualEnabledChange(false)
                manualOpen = false
                Toast.makeText(context, "Código manual desactivado", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (exitOpen) {
        AlertDialog(
            onDismissRequest = { exitOpen = false },
            containerColor = Surface,
            title = { Text("Cerrar LinkDroid") },
            text = {
                Text(
                    "¿Cerrar la app y desconectar todos los dispositivos?",
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        exitOpen = false
                        vm.shutdown()
                        onExit()
                    },
                ) { Text("Salir", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { exitOpen = false }) { Text("Cancelar") }
            },
        )
    }

    state.pairPrompt?.let { prompt ->
        PairDialog(
            name = prompt.name,
            host = prompt.host,
            port = prompt.port,
            busy = state.busy,
            onDismiss = vm::dismissPair,
            onConfirm = vm::submitPair,
        )
    }

    if (renameOpen && state.device != null) {
        RenameDialog(
            initial = state.deviceAlias.orEmpty(),
            onDismiss = { renameOpen = false },
            onConfirm = { alias ->
                vm.renameDevice(alias)
                renameOpen = false
            },
        )
    }

    pendingUninstall?.let { packageName ->
        AlertDialog(
            onDismissRequest = { pendingUninstall = null },
            containerColor = Surface,
            title = { Text("Desinstalar") },
            text = {
                Text(
                    "¿Quitar $packageName del dispositivo?",
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUninstall = null
                        vm.uninstall(packageName)
                    },
                ) { Text("Desinstalar", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingUninstall = null }) { Text("Cancelar") }
            },
        )
    }

    state.hidePrompt?.let { packageName ->
        AlertDialog(
            onDismissRequest = vm::dismissHidePrompt,
            containerColor = Surface,
            title = { Text("Ocultar aplicación") },
            text = {
                Text(
                    "El sistema no permite desinstalar $packageName. ¿Quieres ocultarla? Se borrarán su caché y sus datos, y se desactivará. Podrás reactivarla desde \"Ocultas\".",
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.hideApp(packageName) }) {
                    Text("Ocultar", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissHidePrompt) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun glassStyle(): HazeStyle = HazeStyle(
    backgroundColor = Surface,
    tint = HazeTint(Surface.copy(alpha = 0.45f)),
    blurRadius = 30.dp,
    noiseFactor = 0.08f,
)

@Composable
private fun GlassTopBar(
    lightMode: Boolean,
    onToggleTheme: () -> Unit,
    onInfo: () -> Unit,
    onScan: () -> Unit,
    manualEnabled: Boolean,
    onManualCode: () -> Unit,
    screen: Screen,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .hazeEffect(state = hazeState, style = glassStyle())
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), shape)
            .padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "LinkDroid",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, "Ajustes", tint = TextMuted)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Scan") },
                    onClick = {
                        menuOpen = false
                        onScan()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (screen == Screen.SCAN) Icon(Icons.Rounded.Check, null, tint = Cyan)
                    },
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Modo diurno") },
                    onClick = {
                        menuOpen = false
                        onToggleTheme()
                    },
                    leadingIcon = {
                        Icon(
                            if (lightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (lightMode) Icon(Icons.Rounded.Check, null, tint = Cyan)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Información") },
                    onClick = {
                        menuOpen = false
                        onInfo()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                )
                if (manualEnabled) {
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Código manual") },
                        onClick = {
                            menuOpen = false
                            onManualCode()
                        },
                        leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassNavBar(
    screen: Screen,
    hazeState: HazeState,
    onSelect: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .hazeEffect(state = hazeState, style = glassStyle())
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), shape)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavChip("Device", Icons.Rounded.PhoneAndroid, screen == Screen.DEVICE) {
            onSelect(Screen.DEVICE)
        }
        NavChip("Apps", Icons.Rounded.Apps, screen == Screen.APPS) {
            onSelect(Screen.APPS)
        }
        NavChip("Screen", Icons.Rounded.Screenshot, screen == Screen.SCREEN) {
            onSelect(Screen.SCREEN)
        }
        NavChip(
            "Sonido",
            Icons.AutoMirrored.Rounded.VolumeUp,
            screen == Screen.SOUNDS,
        ) {
            onSelect(Screen.SOUNDS)
        }
        NavChip("Archivos", Icons.Rounded.Folder, screen == Screen.FILES) {
            onSelect(Screen.FILES)
        }
    }
}

@Composable
private fun RowScope.NavChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (selected) Cyan else TextMuted
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(26.dp))
            .background(if (selected) Cyan.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = tint,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun InfoDialog(
    manualEnabled: Boolean,
    onToggleManual: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
    }
    var taps by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Text("Información") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "LinkDroid $version",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            taps += 1
                            if (taps >= 3) {
                                taps = 0
                                onToggleManual()
                            } else {
                                val left = 3 - taps
                                val action = if (manualEnabled) "desactivar" else "habilitar"
                                Toast.makeText(
                                    context,
                                    "Te ${if (left == 1) "queda" else "quedan"} $left " +
                                        "toque${if (left == 1) "" else "s"} para $action el código manual",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                        .padding(vertical = 4.dp),
                )
                Text(
                    "Gestión de Android: Wear OS, VR, Móvil..",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Desarrollado por elJedAi",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Betatester: brautecno",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
    )
}

@Composable
private fun ManualCodeDialog(
    vm: AdbViewModel,
    state: UiState,
    onClose: () -> Unit,
    onDisable: () -> Unit,
) {
    val context = LocalContext.current
    var command by rememberSaveable { mutableStateOf("") }
    val outputScroll = rememberScrollState()
    val shape = RoundedCornerShape(14.dp)

    LaunchedEffect(state.manualOutput) {
        withFrameNanos { }
        outputScroll.animateScrollTo(outputScroll.maxValue)
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = Cyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Código manual",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, "Cerrar", tint = TextMuted)
                    }
                }

                Text(
                    "Se ejecuta como usuario shell, sin root. Máximo 20 s y 64 KB de salida.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )

                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("Comando") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { vm.runManual(command) },
                        enabled = command.isNotBlank() && !state.manualRunning && state.connected,
                        modifier = Modifier.height(46.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Cyan,
                            contentColor = Background,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (state.manualRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Background,
                            )
                        } else {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.manualRunning) "Ejecutando…" else "Ejecutar")
                    }
                    TextButton(
                        onClick = vm::clearManualOutput,
                        enabled = state.manualOutput.isNotBlank(),
                    ) { Text("Limpiar salida") }
                }

                if (state.manualHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.manualHistory.forEach { item ->
                            AssistChip(
                                onClick = { command = item },
                                label = { Text(item.take(40), maxLines = 1) },
                            )
                        }
                    }
                }

                Text("Salida", color = TextMuted, style = MaterialTheme.typography.labelMedium)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape,
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(outputScroll)
                            .padding(12.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                state.manualOutput.ifBlank { "Sin salida todavía." },
                                color = if (state.manualOutput.isBlank()) TextMuted else TextPrimary,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("LinkDroid", state.manualOutput),
                            )
                            Toast.makeText(context, "Salida copiada", Toast.LENGTH_SHORT).show()
                        },
                        enabled = state.manualOutput.isNotBlank(),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar")
                    }
                    TextButton(
                        onClick = vm::clearManualHistory,
                        enabled = state.manualHistory.isNotEmpty(),
                    ) { Text("Limpiar historial") }
                    TextButton(onClick = onDisable) {
                        Text("Desactivar", color = Danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanScreen(
    state: UiState,
    contentPadding: PaddingValues,
    onSelect: (DeviceCandidate) -> Unit,
    onDisconnect: () -> Unit,
    onRename: () -> Unit,
    onRescan: () -> Unit,
    onOpenDevice: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .imePadding(),
        contentPadding = PaddingValues(start = 18.dp, top = 84.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ConnectionCard(
                state = state,
                onDisconnect = onDisconnect,
                onRename = onRename,
                onRescan = onRescan,
                onOpenDevice = onOpenDevice,
            )
        }

        val others = if (state.connected) {
            state.candidates.filter {
                it.address != state.device?.address && it.serial != state.device?.serial
            }
        } else {
            state.candidates
        }
        if (others.isNotEmpty()) {
            item {
                CandidatesCard(
                    candidates = others,
                    scanning = state.scanning,
                    connectedName = if (state.connected) {
                        state.deviceAlias ?: state.device?.title
                    } else {
                        null
                    },
                    onSelect = onSelect,
                )
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun AppsScreen(
    state: UiState,
    contentPadding: PaddingValues,
    onInstall: () -> Unit,
    onRefresh: () -> Unit,
    onQuery: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onToggleHidden: () -> Unit,
    onReEnable: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .imePadding(),
        contentPadding = PaddingValues(start = 18.dp, top = 84.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = state.deviceAlias ?: state.device?.title.orEmpty(),
                color = Cyan,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        item {
            AppsToolbar(
                state = state,
                onInstall = onInstall,
                onRefresh = onRefresh,
                onQuery = onQuery,
                onToggleHidden = onToggleHidden,
            )
        }
        if (state.filteredPackages.isEmpty()) {
            item {
                Text(
                    text = when {
                        state.showHidden -> "No hay aplicaciones ocultas."
                        state.packages.isEmpty() -> "Aún no hay aplicaciones cargadas."
                        else -> "Ninguna aplicación coincide con la búsqueda."
                    },
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(8.dp),
                )
            }
        } else {
            items(state.filteredPackages, key = { it }) { packageName ->
                if (state.showHidden) {
                    PackageRow(packageName, hidden = true) { onReEnable(packageName) }
                } else {
                    PackageRow(packageName, hidden = false) { onUninstall(packageName) }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun DisplayScreen(
    vm: AdbViewModel,
    state: UiState,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val initialDpi = state.dpiCurrent?.takeIf { it in 160..340 } ?: 300
    var dpi by remember(state.dpiCurrent) {
        mutableFloatStateOf(initialDpi.toFloat())
    }
    var dpiText by remember(state.dpiCurrent) {
        mutableStateOf(initialDpi.toString())
    }

    var secondsText by rememberSaveable { mutableStateOf("30") }
    val seconds = secondsText.toIntOrNull()
    var viewerPath by remember { mutableStateOf<String?>(null) }

    var pendingSave by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val savePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pending = pendingSave
        pendingSave = null
        if (granted && pending != null) vm.saveMedia(pending.first, pending.second)
    }
    val saveMedia: (String, Boolean) -> Unit = { path, video ->
        val needsPermission = Build.VERSION.SDK_INT < 29 &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingSave = path to video
            savePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            vm.saveMedia(path, video)
        }
    }

    LaunchedEffect(state.captureFresh) {
        val path = state.capturePath
        if (state.captureFresh && path != null) {
            viewerPath = path
            vm.consumeCapture()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 18.dp, top = 84.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Pantalla",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.captureBusy || state.recordBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Cyan,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = vm::captureScreen,
                            enabled = state.connected && !state.captureBusy && !state.recording,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Captura")
                        }

                        if (state.recording) {
                            Button(
                                onClick = vm::stopRecording,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Danger,
                                    contentColor = Background,
                                ),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Close, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Detener")
                            }
                        } else {
                            Button(
                                onClick = { seconds?.let(vm::startRecording) },
                                enabled = state.connected &&
                                    !state.recordBusy &&
                                    state.recordAvailable != false &&
                                    seconds != null &&
                                    seconds in 5..180,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Cyan,
                                    contentColor = Background,
                                ),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Videocam, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Grabar ${seconds ?: 30}s")
                            }
                        }
                    }

                    if (state.recording) {
                        Text(
                            "Grabando ${state.recordElapsed} / ${state.recordSeconds} s",
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        LinearProgressIndicator(
                            progress = {
                                (state.recordElapsed.toFloat() / state.recordSeconds.coerceAtLeast(1))
                                    .coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = Danger,
                            trackColor = SurfaceRaised,
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(10, 30, 60, 120).forEach { preset ->
                                AssistChip(
                                    onClick = { secondsText = preset.toString() },
                                    label = { Text("${preset}s") },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = secondsText,
                            onValueChange = { value ->
                                if (value.length <= 3 && value.all(Char::isDigit)) secondsText = value
                            },
                            label = { Text("Segundos de grabación (5–180)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                        if (state.recordAvailable == false) {
                            Text(
                                "Este dispositivo no admite grabación de pantalla.",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    state.capturePath?.let { path ->
                        MediaRow(
                            title = "Última captura",
                            subtitle = File(path).name,
                            video = false,
                            path = path,
                            onOpen = { viewerPath = path },
                            onShare = { shareMedia(context, path, video = false) },
                            onSave = { saveMedia(path, false) },
                        )
                    }

                    state.recordPath?.let { path ->
                        MediaRow(
                            title = "Última grabación",
                            subtitle = File(path).name,
                            video = true,
                            path = path,
                            onOpen = { openMedia(context, path, video = true) },
                            onShare = { shareMedia(context, path, video = true) },
                            onSave = { saveMedia(path, true) },
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Densidad de pantalla",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.dpiLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Cyan,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DpiValue(
                            label = "DPI actual",
                            value = state.dpiCurrent?.toString() ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        DpiValue(
                            label = "DPI original",
                            value = state.dpiPhysical?.toString() ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        "Un DPI más alto hace la interfaz del dispositivo más pequeña; uno más bajo la agranda. Si algo deja de verse bien, restaura el original.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Ajuste de DPI",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(160, 200, 240, 280, 320, 340).forEach { preset ->
                            AssistChip(
                                onClick = {
                                    dpi = preset.toFloat()
                                    dpiText = preset.toString()
                                },
                                label = { Text(preset.toString()) },
                            )
                        }
                    }
                    Text(
                        "DPI: ${dpi.roundToInt()}",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = dpi.coerceIn(160f, 340f),
                        onValueChange = { value ->
                            val rounded = ((value / 20f).roundToInt() * 20).coerceIn(160, 340)
                            dpi = rounded.toFloat()
                            dpiText = rounded.toString()
                        },
                        valueRange = 160f..340f,
                        steps = 8,
                    )
                    OutlinedTextField(
                        value = dpiText,
                        onValueChange = { value ->
                            if (value.length <= 3 && value.all(Char::isDigit)) {
                                dpiText = value
                                value.toIntOrNull()?.let { parsed ->
                                    if (parsed in 160..340) dpi = parsed.toFloat()
                                }
                            }
                        },
                        label = { Text("DPI personalizado") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = vm::restoreDpi,
                            enabled = !state.busy && state.dpiPhysical != null,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Restore, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restaurar")
                        }
                        val typedDpi = dpiText.toIntOrNull()
                        Button(
                            onClick = { typedDpi?.let(vm::applyDpi) },
                            enabled = !state.busy && typedDpi != null && typedDpi in 160..340,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Cyan,
                                contentColor = Background,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Aplicar DPI", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    viewerPath?.let { path ->
        ImageViewerDialog(
            path = path,
            onDismiss = { viewerPath = null },
            onShare = { shareMedia(context, path, video = false) },
            onSave = { saveMedia(path, false) },
        )
    }
}

@Composable
private fun DeviceScreen(
    state: UiState,
    contentPadding: PaddingValues,
    onRefresh: () -> Unit,
) {
    LaunchedEffect(Unit) {
        while (true) {
            onRefresh()
            kotlinx.coroutines.delay(15_000)
        }
    }

    val device = state.device
    val battery = state.battery
    val stats = state.stats

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 18.dp, top = 84.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Cyan.copy(alpha = 0.18f), Violet.copy(alpha = 0.14f)),
                            ),
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(Cyan.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = iconFor(device?.kind ?: DeviceKind.OTHER),
                                contentDescription = null,
                                tint = Cyan,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = state.deviceAlias ?: device?.title ?: "Dispositivo",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = listOfNotNull(
                                    device?.manufacturer?.takeIf { it.isNotBlank() },
                                    device?.release?.takeIf { it.isNotBlank() }?.let { "Android $it" },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                        AssistChip(
                            onClick = {},
                            label = { Text("WiFi") },
                            leadingIcon = { Icon(Icons.Rounded.Wifi, null, Modifier.size(16.dp)) },
                        )
                    }
                    device?.serial?.takeIf { it.isNotBlank() }?.let { serial ->
                        Text(
                            serial,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextMuted,
                        )
                    }
                    device?.address?.takeIf { it.isNotBlank() }?.let { address ->
                        Text(
                            address,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextMuted,
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.BatteryFull,
                            contentDescription = null,
                            tint = Cyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Batería",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.statsLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Cyan,
                            )
                        } else {
                            battery?.levelPercent?.let { level ->
                                Text(
                                    "$level%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Cyan,
                                )
                            }
                        }
                    }

                    if (battery == null) {
                        Text(
                            "Leyendo el estado del dispositivo…",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        battery.levelPercent?.let { level ->
                            LinearProgressIndicator(
                                progress = { level / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (battery.status == "Cargando" || battery.status == "Llena") {
                                    Success
                                } else {
                                    Cyan
                                },
                                trackColor = SurfaceRaised,
                            )
                        }
                        Text(
                            listOf(battery.status, battery.source, battery.technology)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )

                        val cells = buildList {
                            battery.temperatureC?.let {
                                add("Temperatura" to String.format(Locale.getDefault(), "%.1f °C", it))
                            }
                            battery.voltageMv?.let {
                                add("Voltaje" to String.format(Locale.getDefault(), "%.2f V", it / 1000f))
                            }
                            battery.health.takeIf { it.isNotBlank() }?.let { add("Estado" to it) }
                            battery.healthPercent?.let { add("Salud" to "$it%") }
                            battery.cycles?.let { add("Ciclos" to it.toString()) }
                            battery.capacityMah?.let { add("Capacidad" to "$it mAh") }
                            battery.designMah?.let { add("Diseño" to "$it mAh") }
                            battery.chargeCounterMah?.let { add("Carga actual" to "$it mAh") }
                            battery.currentMa?.let { add("Corriente" to "${it.roundToInt()} mA") }
                        }
                        cells.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { (label, value) ->
                                    DpiValue(label, value, Modifier.weight(1f))
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }

                        formatRemaining(battery.remainingMinutes).takeIf { it.isNotBlank() }?.let {
                            Text(it, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Sistema",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )

                    val storage = if (stats?.storageFreeBytes != null && stats.storageTotalBytes != null) {
                        "${formatBytes(stats.storageFreeBytes)} libres de " +
                            formatBytes(stats.storageTotalBytes)
                    } else {
                        null
                    }
                    val ram = if (stats?.ramFreeKb != null && stats.ramTotalKb != null) {
                        "${formatBytes(stats.ramFreeKb * 1024)} libres de " +
                            formatBytes(stats.ramTotalKb * 1024)
                    } else {
                        null
                    }

                    val cells = listOfNotNull(
                        device?.release?.takeIf { it.isNotBlank() }?.let { release ->
                            val sdk = device.sdk.takeIf { it.isNotBlank() }
                            "Android" to if (sdk != null) "$release (SDK $sdk)" else release
                        },
                        formatUptime(stats?.uptimeSeconds).takeIf { it != "—" }?.let { "Uptime" to it },
                        storage?.let { "Almacenamiento" to it },
                        ram?.let { "RAM" to it },
                        device?.address?.takeIf { it.isNotBlank() }?.let { "Dirección" to it },
                    )
                    cells.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (label, value) ->
                                DpiValue(label, value, Modifier.weight(1f))
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Datos leídos por ADB; se actualizan cada 15 s.",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onRefresh, enabled = !state.statsLoading) {
                            Icon(Icons.Rounded.Refresh, "Actualizar", tint = TextMuted)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun MediaRow(
    title: String,
    subtitle: String,
    video: Boolean,
    path: String,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val thumbnail = remember(path) {
            if (video) null else BitmapFactory.decodeFile(path)?.asImageBitmap()
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceRaised),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    if (video) Icons.Rounded.Videocam else Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = Cyan,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onOpen) {
            Icon(Icons.Rounded.Visibility, "Abrir", tint = TextMuted)
        }
        IconButton(onClick = onShare) {
            Icon(Icons.Rounded.Share, "Compartir", tint = TextMuted)
        }
        IconButton(onClick = onSave) {
            Icon(Icons.Rounded.SaveAlt, "Guardar", tint = TextMuted)
        }
    }
}

@Composable
private fun ImageViewerDialog(
    path: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    val image = remember(path) { BitmapFactory.decodeFile(path)?.asImageBitmap() }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF2000000)),
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 6f)
                                offset = if (scale <= 1f) Offset.Zero else offset + pan
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y,
                        ),
                )
            } else {
                Text(
                    "No se pudo abrir la captura.",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(8.dp),
            ) {
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, "Compartir", tint = Color.White)
                }
                IconButton(onClick = onSave) {
                    Icon(Icons.Rounded.SaveAlt, "Guardar", tint = Color.White)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Cerrar", tint = Color.White)
                }
            }
        }
    }
}

private fun mediaUri(context: Context, path: String): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.files", File(path))

private fun shareMedia(context: Context, path: String, video: Boolean) {
    runCatching {
        val uri = mediaUri(context, path)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (video) "video/mp4" else "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir"))
    }
}

private fun openMedia(context: Context, path: String, video: Boolean) {
    runCatching {
        val uri = mediaUri(context, path)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, if (video) "video/mp4" else "image/png")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}

@Composable
private fun DpiValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceRaised)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Text(value, color = Cyan, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun SoundsScreen(
    vm: AdbViewModel,
    state: UiState,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioName by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var resetOpen by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            audioUri = uri
            audioName = uriDisplayName(context, uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 18.dp, top = 84.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Aplicar sonido",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        "Elige un MP3, OGG o WAV y envíalo al dispositivo como tono de llamada o de notificación.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            audioName ?: "Elegir archivo de audio",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { audioUri?.let(vm::setRingtone) },
                            enabled = audioUri != null && !state.busy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Cyan,
                                contentColor = Background,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Phone, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tono")
                        }
                        Button(
                            onClick = { audioUri?.let(vm::setNotificationSound) },
                            enabled = audioUri != null && !state.busy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Violet,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Notifications, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Notificación")
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Sonidos instalados",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (state.soundsLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Cyan,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(onClick = vm::loadSounds, enabled = !state.busy) {
                    Icon(Icons.Rounded.Refresh, "Actualizar sonidos", tint = TextMuted)
                }
            }
        }

        item {
            SoundSection(
                title = "Tonos de llamada",
                icon = Icons.Rounded.Phone,
                paths = state.ringtoneSounds,
                onDelete = { pendingDelete = it },
            )
        }
        item {
            SoundSection(
                title = "Notificaciones",
                icon = Icons.Rounded.Notifications,
                paths = state.notificationSounds,
                onDelete = { pendingDelete = it },
            )
        }

        item {
            OutlinedButton(
                onClick = { resetOpen = true },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Restore, null, Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Restaurar sonidos del sistema")
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    if (resetOpen) {
        AlertDialog(
            onDismissRequest = { resetOpen = false },
            containerColor = Surface,
            title = { Text("Restaurar sonidos") },
            text = {
                Text(
                    "¿Volver a los tonos de llamada y notificación por defecto del sistema?",
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.resetSounds()
                        resetOpen = false
                    },
                ) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { resetOpen = false }) { Text("Cancelar") }
            },
        )
    }

    pendingDelete?.let { path ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Surface,
            title = { Text("Eliminar sonido") },
            text = {
                Text(
                    "¿Quitar ${path.substringAfterLast('/')} del dispositivo?",
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteSound(path)
                        pendingDelete = null
                    },
                ) { Text("Eliminar", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun SoundSection(
    title: String,
    icon: ImageVector,
    paths: List<String>,
    onDelete: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Cyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "$title (${paths.size})",
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (paths.isEmpty()) {
            Text(
                "No hay sonidos en esta carpeta.",
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 26.dp),
            )
        } else {
            paths.forEach { path ->
                SoundRow(path, onDelete = { onDelete(path) })
            }
        }
    }
}

@Composable
private fun SoundRow(path: String, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Rounded.AudioFile,
            contentDescription = null,
            tint = Cyan,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                path.substringAfterLast('/'),
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                path,
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, "Eliminar", tint = Danger)
        }
    }
}

@Composable
private fun FilesScreen(
    vm: AdbViewModel,
    state: UiState,
    contentPadding: PaddingValues,
) {
    var pendingDownload by remember { mutableStateOf<String?>(null) }
    var newFolderOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<DeviceFile?>(null) }

    val uploadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.uploadFile(uri)
    }
    val downloadPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val name = pendingDownload
        if (uri != null && name != null) vm.downloadFile(name, uri)
        pendingDownload = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 18.dp, top = 84.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = vm::filesGoUp,
                            enabled = state.filePath != "/sdcard/",
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, "Subir nivel", tint = TextMuted)
                        }
                        IconButton(onClick = vm::refreshFiles, enabled = !state.filesLoading) {
                            Icon(Icons.Rounded.Refresh, "Actualizar", tint = TextMuted)
                        }
                        IconButton(onClick = { newFolderOpen = true }, enabled = !state.busy) {
                            Icon(Icons.Rounded.CreateNewFolder, "Nueva carpeta", tint = TextMuted)
                        }
                        IconButton(
                            onClick = { uploadPicker.launch(arrayOf("*/*")) },
                            enabled = !state.busy,
                        ) {
                            Icon(Icons.Rounded.UploadFile, "Subir archivo", tint = TextMuted)
                        }
                        Spacer(Modifier.weight(1f))
                        if (state.filesLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Cyan,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FolderOpen, null, tint = Violet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            state.filePath,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${state.files.size}",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        if (!state.filesLoading && state.files.isEmpty()) {
            item {
                Text(
                    "Carpeta vacía",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(8.dp),
                )
            }
        } else {
            items(state.files) { file ->
                FileRow(
                    file = file,
                    onOpen = { if (file.directory) vm.openDirectory(file.name) },
                    onRename = { renameTarget = file.name },
                    onDownload = {
                        pendingDownload = file.name
                        downloadPicker.launch(file.name)
                    },
                    onDelete = { deleteTarget = file },
                )
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    if (newFolderOpen) {
        TextPromptDialog(
            title = "Nueva carpeta",
            label = "Nombre",
            initial = "",
            confirmLabel = "Crear",
            onDismiss = { newFolderOpen = false },
            onConfirm = { name ->
                vm.createFolder(name)
                newFolderOpen = false
            },
        )
    }

    renameTarget?.let { name ->
        TextPromptDialog(
            title = "Renombrar",
            label = "Nuevo nombre",
            initial = name,
            confirmLabel = "Renombrar",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                vm.renameFile(name, newName)
                renameTarget = null
            },
        )
    }

    deleteTarget?.let { file ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Surface,
            title = { Text("Eliminar") },
            text = {
                Text(
                    "¿Eliminar ${file.name} del dispositivo?",
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteFile(file.name, file.directory)
                        deleteTarget = null
                    },
                ) { Text("Eliminar", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun FileRow(
    file: DeviceFile,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .clickable { onOpen() }
            .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (file.directory) Icons.Rounded.Folder else iconForFile(file.name),
            contentDescription = null,
            tint = if (file.directory) Violet else Cyan,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                file.name,
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!file.directory) {
                Text(
                    formatFileSize(file.size),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, "Opciones", tint = TextMuted)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Renombrar") },
                    onClick = {
                        menuOpen = false
                        onRename()
                    },
                )
                if (!file.directory) {
                    DropdownMenuItem(
                        text = { Text("Descargar") },
                        onClick = {
                            menuOpen = false
                            onDownload()
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Eliminar", color = Danger) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(18.dp), tint = Danger)
                    },
                )
            }
        }
    }
}

@Composable
private fun TextPromptDialog(
    title: String,
    label: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { if (it.length <= 80) value = it },
                label = { Text(label) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank(),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

private fun uriDisplayName(context: Context, uri: Uri): String? =
    context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

private fun iconForFile(name: String): ImageVector = when (
    name.substringAfterLast('.', "").lowercase()
) {
    "apk" -> Icons.Rounded.Apps
    "mp3", "ogg", "wav", "m4a", "aac", "flac" -> Icons.Rounded.AudioFile
    else -> Icons.AutoMirrored.Rounded.InsertDriveFile
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    else -> "%.1f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}

@Composable
private fun RadarScan(active: Boolean, modifier: Modifier = Modifier) {
    val accent = if (active) Cyan else TextMuted
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
        ),
        label = "sweep",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
        ),
        label = "pulse",
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 2.dp.toPx()

        listOf(0.34f, 0.66f, 1f).forEach { fraction ->
            drawCircle(
                color = accent.copy(alpha = 0.16f),
                radius = radius * fraction,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        drawLine(
            color = accent.copy(alpha = 0.10f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = accent.copy(alpha = 0.10f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx(),
        )

        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(accent.copy(alpha = 0f), accent.copy(alpha = 0.55f)),
                center = center,
            ),
            startAngle = sweep - 72f,
            sweepAngle = 72f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
        )

        drawCircle(
            color = accent.copy(alpha = (1f - pulse) * 0.5f),
            radius = radius * pulse,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(color = accent, radius = 4.dp.toPx(), center = center)
        drawCircle(
            color = accent.copy(alpha = 0.7f),
            radius = 2.5.dp.toPx(),
            center = Offset(center.x + radius * 0.62f, center.y - radius * 0.2f),
        )
        drawCircle(
            color = accent.copy(alpha = 0.5f),
            radius = 2.dp.toPx(),
            center = Offset(center.x - radius * 0.26f, center.y + radius * 0.58f),
        )
    }
}

@Composable
private fun ConnectionCard(
    state: UiState,
    onDisconnect: () -> Unit,
    onRename: () -> Unit,
    onRescan: () -> Unit,
    onOpenDevice: () -> Unit,
) {
    val device = state.device
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Cyan.copy(alpha = 0.18f), Violet.copy(alpha = 0.14f)),
                    ),
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (device == null) {
                Text(
                    text = "Escaneo",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(Cyan.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = iconFor(device.kind),
                            contentDescription = null,
                            tint = Cyan,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = state.deviceAlias ?: device.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "${device.manufacturer} · Android ${device.release} · ${device.transport}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                    AssistChip(
                        onClick = {},
                        label = { Text("WiFi") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Wifi, null, Modifier.size(16.dp))
                        },
                    )
                }

                Text(
                    device.serial,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = TextMuted,
                )
            }

            if (device == null && state.phase != Phase.ERROR && !state.busy) {
                RadarScan(
                    active = state.scanning,
                    modifier = Modifier
                        .size(if (state.candidates.isEmpty()) 132.dp else 88.dp)
                        .align(Alignment.CenterHorizontally),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Cyan,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = state.message,
                    color = when (state.phase) {
                        Phase.ERROR -> Danger
                        Phase.CONNECTED -> Success
                        else -> TextMuted
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (state.phase == Phase.ERROR && !state.busy) {
                TextButton(
                    onClick = onRescan,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                ) {
                    Text("Buscar de nuevo", color = Cyan)
                }
            }

            if (device != null) {
                OutlinedButton(
                    onClick = onOpenDevice,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ver ficha del dispositivo")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onRename,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("Renombrar") }
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("Desconectar") }
                }
            } else {
                Text(
                    text = when {
                        state.busy -> "Conectando…"
                        !state.mdnsReady -> "Preparando el descubrimiento en la red…"
                        state.nearby > 0 -> "${state.nearby} dispositivo(s) anunciados en la red"
                        else -> "Esperando a que un dispositivo se anuncie en la red…"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
        }
    }
}

@Composable
private fun CandidatesCard(
    candidates: List<DeviceCandidate>,
    scanning: Boolean,
    connectedName: String?,
    onSelect: (DeviceCandidate) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (connectedName != null) "Otros dispositivos" else "Dispositivos encontrados",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Cyan,
                    )
                }
            }
            Text(
                text = if (connectedName != null) {
                    "Conectado a $connectedName. Toca otro dispositivo para cambiar."
                } else {
                    "Toca un dispositivo para conectar. Si necesita código, aparecerá el diálogo."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
            candidates.forEach { candidate ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceRaised)
                        .clickable { onSelect(candidate) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.DevicesOther,
                        contentDescription = null,
                        tint = Cyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            candidate.displayName,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            buildString {
                                if (!candidate.alias.isNullOrBlank() && !candidate.model.isNullOrBlank()) {
                                    append(candidate.model)
                                    append(" · ")
                                }
                                append("Serial ")
                                append(candidate.serial)
                                append(" · ")
                                append(candidate.address)
                            },
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        )
                    }
                    if (candidate.pairing) {
                        Text(
                            "Código",
                            color = Violet,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppsToolbar(
    state: UiState,
    onInstall: () -> Unit,
    onRefresh: () -> Unit,
    onQuery: (String) -> Unit,
    onToggleHidden: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (state.showHidden) "Ocultas" else "Aplicaciones",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${state.currentPackages.size}",
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
            IconButton(onClick = onRefresh, enabled = !state.busy) {
                Icon(Icons.Rounded.Refresh, "Actualizar lista", tint = TextMuted)
            }
        }

        Button(
            onClick = onInstall,
            enabled = !state.busy,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Violet,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Rounded.Add, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Instalar APK", fontWeight = FontWeight.SemiBold)
        }

        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(if (state.showHidden) "Buscar oculta" else "Buscar paquete") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
        )

        AssistChip(
            onClick = onToggleHidden,
            enabled = !state.busy,
            label = {
                Text(
                    if (state.showHidden) {
                        "Ver instaladas"
                    } else {
                        "Ocultas (${state.hiddenPackages.size})"
                    },
                )
            },
            leadingIcon = {
                Icon(
                    if (state.showHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )
    }
}

@Composable
private fun PackageRow(
    packageName: String,
    hidden: Boolean,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface)
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Apps,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = packageName,
            color = TextPrimary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (hidden) {
            TextButton(onClick = onAction) {
                Text("Reactivar", color = Cyan)
            }
        } else {
            IconButton(onClick = onAction) {
                Icon(Icons.Rounded.DeleteOutline, "Desinstalar", tint = Danger)
            }
        }
    }
}

@Composable
private fun RenameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var alias by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Text("Renombrar dispositivo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Este nombre se guarda para este dispositivo y se mostrará en la lista.",
                    color = TextMuted,
                )
                OutlinedTextField(
                    value = alias,
                    onValueChange = { if (it.length <= 40) alias = it },
                    label = { Text("Nombre") },
                    placeholder = { Text("Reloj de Juan") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(alias) },
                enabled = alias.isNotBlank(),
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun PairDialog(
    name: String,
    host: String,
    port: Int,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var code by remember(host, port) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Surface,
        title = { Text("Emparejar dispositivo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Escribe el código de 6 dígitos que muestra el reloj o el visor.",
                    color = TextMuted,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { value ->
                        if (value.length <= 8 && value.all(Char::isDigit)) code = value
                    },
                    label = { Text("Código") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                )
                Text(
                    "Dispositivo: $name · $host:$port",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(code) },
                enabled = code.length >= 4 && !busy,
            ) { Text(if (busy) "Emparejando…" else "Emparejar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancelar") }
        },
    )
}

private fun iconFor(kind: DeviceKind): ImageVector = when (kind) {
    DeviceKind.WATCH -> Icons.Rounded.Watch
    DeviceKind.VR -> Icons.Rounded.ViewInAr
    DeviceKind.PHONE -> Icons.Rounded.PhoneAndroid
    DeviceKind.TABLET -> Icons.Rounded.DevicesOther
    DeviceKind.TV -> Icons.Rounded.Tv
    DeviceKind.OTHER -> Icons.Rounded.DevicesOther
}
