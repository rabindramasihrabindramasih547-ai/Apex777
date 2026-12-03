package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.CloudSyncRepository
import com.example.data.LanguageOption
import com.example.data.LocalPreferencesRepository
import com.example.data.MemoryItem
import com.example.data.ThemePreset
import com.example.data.UiState
import com.example.data.VoicePreset
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.ui.CloudSyncViewModel
import com.example.ui.HomeViewModel
import com.example.ui.components.MyLoveBottomNavBar
import com.example.ui.components.NavRoutes
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyLoveTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MyLoveApp()
        }
    }
}

@Composable
fun MyLoveApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val homeViewModel: HomeViewModel = viewModel()
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    MyLoveTheme(themeMode = homeUiState.preferences.themeMode) {
        if (currentUser != null) {
            val user = currentUser!!
            key(user.uid) {
                val cloudViewModel: CloudSyncViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            CloudSyncViewModel(
                                repository = CloudSyncRepository(db),
                                localPrefsRepo = LocalPreferencesRepository(app),
                                currentUserId = user.uid,
                                displayName = user.displayName.orEmpty(),
                                initialDefaults = homeUiState.preferences
                            )
                        }
                    }
                )
                // Observe profile so cloud settings sync into DataStore automatically
                cloudViewModel.profileState.collectAsStateWithLifecycle()
                val memoriesState by cloudViewModel.memoriesState.collectAsStateWithLifecycle()
                val actionMessage by cloudViewModel.actionMessage.collectAsStateWithLifecycle()

                LaunchedEffect(memoriesState) {
                    val items = (memoriesState as? UiState.Success)?.data ?: emptyList()
                    homeViewModel.updateSyncedMemories(items)
                }

                MyLoveScaffold(
                    homeViewModel = homeViewModel,
                    currentUser = user,
                    memoriesState = memoriesState,
                    actionMessage = actionMessage,
                    cloudViewModel = cloudViewModel,
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    }
                )
            }
        } else {
            LaunchedEffect(Unit) {
                homeViewModel.updateSyncedMemories(emptyList())
            }
            MyLoveScaffold(
                homeViewModel = homeViewModel,
                currentUser = null,
                memoriesState = UiState.Success(emptyList()),
                actionMessage = null,
                cloudViewModel = null,
                onSignOut = {}
            )
        }
    }
}

@Composable
private fun MyLoveScaffold(
    homeViewModel: HomeViewModel,
    currentUser: FirebaseUser?,
    memoriesState: UiState<List<MemoryItem>>,
    actionMessage: String?,
    cloudViewModel: CloudSyncViewModel?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME

    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMicPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var startCallAfterGrant by remember { mutableStateOf(false) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted && startCallAfterGrant) {
            startCallAfterGrant = false
            homeViewModel.startVoiceCall()
        } else {
            startCallAfterGrant = false
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(NavRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            MyLoveBottomNavBar(
                currentRoute = currentRoute,
                onNavigate = navigateTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = NavRoutes.HOME
            ) {
                composable(NavRoutes.HOME) {
                    HomeScreen(
                        uiState = homeUiState,
                        hasMicPermission = hasMicPermission,
                        onRequestMicPermission = {
                            startCallAfterGrant = true
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onStartCall = {
                            if (hasMicPermission) {
                                homeViewModel.startVoiceCall()
                            } else {
                                startCallAfterGrant = true
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onEndCall = { homeViewModel.endVoiceCall() },
                        onToggleMute = { homeViewModel.toggleMute() },
                        onToggleSpeaker = {
                            homeViewModel.toggleSpeaker()
                            cloudViewModel?.updateProfileField(
                                mapOf("speakerEnabled" to !homeUiState.isSpeakerOn)
                            )
                        },
                        onOpenSettings = { navigateTab(NavRoutes.SETTINGS) },
                        onDismissError = { homeViewModel.dismissError() }
                    )
                }

                composable(NavRoutes.SETTINGS) {
                    SettingsScreen(
                        preferences = homeUiState.preferences,
                        hasMicPermission = hasMicPermission,
                        currentUser = currentUser,
                        onSelectVoice = { preset: VoicePreset ->
                            homeViewModel.setSelectedVoice(preset.apiVoiceName)
                            cloudViewModel?.updateProfileField(
                                mapOf("selectedVoice" to preset.apiVoiceName)
                            )
                        },
                        onSelectLanguage = { lang: LanguageOption ->
                            homeViewModel.setPreferredLanguage(lang.code)
                            cloudViewModel?.updateProfileField(
                                mapOf("preferredLanguage" to lang.code)
                            )
                        },
                        onRequestMicPermission = {
                            startCallAfterGrant = false
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onToggleSpeakerDefault = { enabled ->
                            homeViewModel.setSpeakerDefault(enabled)
                            cloudViewModel?.updateProfileField(
                                mapOf("speakerEnabled" to enabled)
                            )
                        },
                        onToggleMemory = { enabled ->
                            homeViewModel.setMemoryEnabled(enabled)
                            cloudViewModel?.updateProfileField(
                                mapOf("memoryEnabled" to enabled)
                            )
                        },
                        onOpenMemoryScreen = { navigateTab(NavRoutes.MEMORY) },
                        onToggleRawAudioStorage = { enabled ->
                            homeViewModel.setRawAudioStorageEnabled(enabled)
                            cloudViewModel?.updateProfileField(
                                mapOf("rawAudioStorageEnabled" to enabled)
                            )
                        },
                        onClearAllMemories = {
                            cloudViewModel?.deleteAllMemories()
                        },
                        onSelectTheme = { theme: ThemePreset ->
                            homeViewModel.setThemeMode(theme.key)
                            cloudViewModel?.updateProfileField(
                                mapOf("themeMode" to theme.key)
                            )
                        },
                        onSignOut = onSignOut
                    )
                }

                composable(NavRoutes.MEMORY) {
                    MemoryScreen(
                        memoryEnabled = homeUiState.preferences.memoryEnabled,
                        preferredName = homeUiState.preferences.preferredName,
                        currentUser = currentUser,
                        memoriesState = memoriesState,
                        actionMessage = actionMessage,
                        onToggleMemoryEnabled = { enabled ->
                            homeViewModel.setMemoryEnabled(enabled)
                            cloudViewModel?.updateProfileField(
                                mapOf("memoryEnabled" to enabled)
                            )
                        },
                        onUpdatePreferredName = { name ->
                            homeViewModel.setPreferredName(name)
                            cloudViewModel?.updateProfileField(
                                mapOf("preferredName" to name)
                            )
                        },
                        onAddMemory = { cat, label, content, approved ->
                            cloudViewModel?.addMemory(cat, label, content, approved)
                        },
                        onUpdateMemory = { id, cat, label, content, approved ->
                            cloudViewModel?.updateMemory(id, cat, label, content, approved)
                        },
                        onDeleteMemory = { id ->
                            cloudViewModel?.deleteMemory(id)
                        },
                        onDeleteAllMemories = {
                            cloudViewModel?.deleteAllMemories()
                        },
                        onDismissActionMessage = {
                            cloudViewModel?.clearActionMessage()
                        }
                    )
                }

                composable(NavRoutes.PROFILE) {
                    ProfileScreen(
                        preferences = homeUiState.preferences,
                        currentUser = currentUser,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}
