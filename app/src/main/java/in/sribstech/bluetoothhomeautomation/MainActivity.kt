package `in`.sribstech.bluetoothhomeautomation

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import `in`.sribstech.bluetoothhomeautomation.ui.screens.BluetoothDeviceScreen
import `in`.sribstech.bluetoothhomeautomation.ui.screens.HomeScreen
import `in`.sribstech.bluetoothhomeautomation.ui.theme.SbsHomeAutomationTheme
import `in`.sribstech.bluetoothhomeautomation.viewmodel.HomeViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            SbsHomeAutomationTheme {
                val homeViewModel: HomeViewModel = viewModel()
                val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    homeViewModel.snackbarMessages.collect { message ->
                        snackbarHostState.showSnackbar(message)
                    }
                }

                // Launches Android system dialog to enable Bluetooth if currently disabled.
                val enableBluetoothLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK || homeViewModel.isBluetoothEnabled()) {
                        homeViewModel.openDeviceSelection()
                    } else {
                        homeViewModel.onBluetoothEnableDeclined()
                    }
                }

                fun ensureBluetoothEnabledAndOpenPicker() {
                    if (!homeViewModel.isBluetoothSupported()) {
                        homeViewModel.onBluetoothEnableDeclined()
                        return
                    }
                    if (homeViewModel.isBluetoothEnabled()) {
                        homeViewModel.openDeviceSelection()
                    } else {
                        try {
                            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        } catch (_: SecurityException) {
                            homeViewModel.onPermissionDenied()
                        } catch (_: Exception) {
                            homeViewModel.onBluetoothEnableDeclined()
                        }
                    }
                }

                // Runtime permission launcher for Android 12+ (BLUETOOTH_CONNECT).
                val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        ensureBluetoothEnabledAndOpenPicker()
                    } else {
                        homeViewModel.onPermissionDenied()
                    }
                }

                fun startConnectWorkflow() {
                    if (!homeViewModel.isBluetoothSupported()) {
                        return
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        !homeViewModel.hasConnectPermission()
                    ) {
                        bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    } else {
                        ensureBluetoothEnabledAndOpenPicker()
                    }
                }

                AnimatedContent(
                    targetState = uiState.showDeviceScreen,
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 6 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 4 } + fadeOut())
                        }
                    },
                    label = "screen_transition"
                ) { showDevices ->
                    if (showDevices) {
                        BluetoothDeviceScreen(
                            pairedDevices = uiState.pairedDevices,
                            isLoading = uiState.isLoadingPairedDevices,
                            errorMessage = uiState.pairedDevicesError,
                            activeConnectedMac = uiState.connectionState.activeDevice
                                ?.takeIf { uiState.connectionState.isConnected }
                                ?.address,
                            onBack = homeViewModel::closeDeviceSelection,
                            onRefresh = homeViewModel::refreshPairedDevices,
                            onDeviceSelected = homeViewModel::selectAndConnectDevice
                        )
                    } else {
                        HomeScreen(
                            uiState = uiState,
                            snackbarHostState = snackbarHostState,
                            onConnectClick = ::startConnectWorkflow,
                            onDisconnectClick = homeViewModel::requestDisconnect,
                            onRetryClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    !homeViewModel.hasConnectPermission()
                                ) {
                                    bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                } else if (!homeViewModel.isBluetoothEnabled()) {
                                    ensureBluetoothEnabledAndOpenPicker()
                                } else {
                                    homeViewModel.retryConnection()
                                }
                            },
                            onRelayToggle = homeViewModel::requestRelayCommand,
                            onOpenActivityLog = homeViewModel::showActivityLog,
                            onCloseActivityLog = homeViewModel::hideActivityLog,
                            onClearActivityLog = homeViewModel::clearActivityLog,
                            onOpenSafetyDialog = homeViewModel::showSafetyDialog,
                            onCloseSafetyDialog = homeViewModel::hideSafetyDialog,
                            onConfirmDisconnect = homeViewModel::confirmDisconnect,
                            onCancelDisconnect = homeViewModel::dismissDisconnectDialog,
                            onConfirmMachineOn = homeViewModel::confirmMachineActivation,
                            onCancelMachineOn = homeViewModel::dismissMachineConfirmDialog
                        )
                    }
                }
            }
        }
    }
}
