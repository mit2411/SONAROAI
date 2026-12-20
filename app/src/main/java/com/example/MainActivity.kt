package com.example

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.FirestoreRepository
import com.example.data.model.AppRoute
import com.example.data.model.AudioQuality
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.ui.MainViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.LegalDocumentScreen
import com.example.ui.auth.PrivacyPolicySections
import com.example.ui.auth.TermsConditionsSections
import com.example.ui.auth.performSignOut
import com.example.ui.components.AdBannerCard
import com.example.ui.components.FullScreenNowPlayingOverlay
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SonaroDrawerContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MusicDnaScreen
import com.example.ui.screens.PremiumScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.SonicGold
import com.example.ui.theme.SonaroTheme
import com.example.ui.theme.TextSecondary
import androidx.compose.ui.text.style.TextAlign
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

import android.graphics.Color as AndroidColor
import androidx.activity.SystemBarStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            SonaroTheme {
                SonaroRootApp()
            }
        }
    }
}

private fun diagnoseFirebaseInit(context: Context): String? {
    val appCtx = context.applicationContext
    return try {
        val hasAppId = appCtx.resources.getIdentifier("google_app_id", "string", appCtx.packageName) != 0
        val hasApiKey = appCtx.resources.getIdentifier("google_api_key", "string", appCtx.packageName) != 0
        val hasProjectId = appCtx.resources.getIdentifier("project_id", "string", appCtx.packageName) != 0
        if (!hasAppId || !hasApiKey || !hasProjectId) {
            return "Missing Firebase config resources in this APK (appId=$hasAppId, apiKey=$hasApiKey, projectId=$hasProjectId). Confirm app/google-services.json exists inside the app/ folder on GitHub and install the newly built APK."
        }
        val initialized = if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
            true
        } else {
            FirebaseApp.initializeApp(appCtx) != null
        }
        if (!initialized) {
            return "FirebaseApp.initializeApp returned null even though resources were found."
        }
        Firebase.auth
        null
    } catch (e: Throwable) {
        Log.e("SonaroFirebase", "Firebase initialization check failed", e)
        "${e.javaClass.simpleName}: ${e.message ?: "unknown error"}"
    }
}

@Composable
private fun SonaroRootApp() {
    val context = LocalContext.current
    val firebaseInitError = remember(context) { diagnoseFirebaseInit(context) }
    var authLegalOverlay by remember { mutableStateOf<String?>(null) }

    if (firebaseInitError != null) {
        when (authLegalOverlay) {
            "privacy" -> LegalDocumentScreen(
                title = "Privacy Policy",
                sections = PrivacyPolicySections,
                onBack = { authLegalOverlay = null }
            )
            "terms" -> LegalDocumentScreen(
                title = "Terms & Conditions",
                sections = TermsConditionsSections,
                onBack = { authLegalOverlay = null }
            )
            else -> FirebaseSetupRequiredScreen(
                diagnosticMessage = firebaseInitError,
                onOpenPrivacy = { authLegalOverlay = "privacy" },
                onOpenTerms = { authLegalOverlay = "terms" }
            )
        }
        return
    }

    var currentUser by remember {
        mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
    }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { updatedAuth ->
            currentUser = updatedAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        when (authLegalOverlay) {
            "privacy" -> LegalDocumentScreen(
                title = "Privacy Policy",
                sections = PrivacyPolicySections,
                onBack = { authLegalOverlay = null }
            )
            "terms" -> LegalDocumentScreen(
                title = "Terms & Conditions",
                sections = TermsConditionsSections,
                onBack = { authLegalOverlay = null }
            )
            else -> AuthScreen(
                onAuthSuccess = {
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                },
                onOpenPrivacy = { authLegalOverlay = "privacy" },
                onOpenTerms = { authLegalOverlay = "terms" }
            )
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedSonaroShell(
                currentUserId = uid,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun FirebaseSetupRequiredScreen(
    diagnosticMessage: String,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ElevatedCard,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_sonara_logo,
                    contentDescription = "SONARA AI Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Text(
                    text = "Firebase Setup Needed",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = diagnosticMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onOpenPrivacy,
                        modifier = Modifier.testTag("setup_privacy_button")
                    ) {
                        Text("Privacy Policy", color = SonicEmerald)
                    }
                    TextButton(
                        onClick = onOpenTerms,
                        modifier = Modifier.testTag("setup_terms_button")
                    ) {
                        Text("Terms", color = SonicEmerald)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSonaroShell(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                MainViewModel(appCtx, FirestoreRepository(appCtx))
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoute.HOME.route

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val homeFeed by vm.homeFeed.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by vm.searchFilter.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val isSearching by vm.isSearching.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val likedState by vm.likedSongsState.collectAsStateWithLifecycle()
    val playlistsState by vm.playlistsState.collectAsStateWithLifecycle()
    val historyState by vm.historyState.collectAsStateWithLifecycle()
    val downloadsState by vm.downloadsState.collectAsStateWithLifecycle()
    val subscriptionsState by vm.subscriptionsState.collectAsStateWithLifecycle()
    val adEventsState by vm.adEventsState.collectAsStateWithLifecycle()
    val tasksState by vm.tasksState.collectAsStateWithLifecycle()
    val playback by vm.playbackState.collectAsStateWithLifecycle()
    val showAdBanner by vm.showAdBanner.collectAsStateWithLifecycle()
    val adBannerTitle by vm.adBannerSongTitle.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val downloadingIds by vm.downloadingSongIds.collectAsStateWithLifecycle()

    var showFullPlayer by remember { mutableStateOf(false) }
    var songForPlaylistPicker by remember { mutableStateOf<Song?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    val isPremium = profile?.premiumActive == true
    val isHighQuality = isPremium && profile?.quality == AudioQuality.HIGH
    val likedSongs = (likedState as? UiState.Success)?.data.orEmpty()
    val likedIds = remember(likedSongs) {
        likedSongs.flatMap { listOf(it.songId, it.id) }.toSet()
    }
    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    if (showFullPlayer) {
        BackHandler { showFullPlayer = false }
    }

    val navigateTo: (AppRoute) -> Unit = { dest ->
        scope.launch { drawerState.close() }
        navController.navigate(dest.route) {
            launchSingleTop = true
            if (dest in listOf(AppRoute.HOME, AppRoute.SEARCH, AppRoute.LIBRARY, AppRoute.TASKS)) {
                popUpTo(AppRoute.HOME.route) { saveState = true }
                restoreState = true
            }
        }
    }

    val isMainTab = currentRoute in listOf(AppRoute.HOME.route, AppRoute.SEARCH.route, AppRoute.LIBRARY.route, AppRoute.TASKS.route)
    val miniPlayerHeightDp = if (playback.currentSong != null) 78.dp else 0.dp

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                SonaroDrawerContent(
                    profile = profile,
                    currentRoute = currentRoute,
                    isAdmin = vm.isAdmin,
                    onNavigate = navigateTo,
                    onClose = { scope.launch { drawerState.close() } },
                    onSignOut = {
                        scope.launch { drawerState.close() }
                        performSignOut(credentialManager, scope, onSignedOut)
                    }
                )
            }
        ) {
            Scaffold(
                containerColor = ObsidianBlack,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (currentRoute != AppRoute.PRIVACY.route && currentRoute != AppRoute.TERMS.route) {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = R.drawable.img_sonara_logo,
                                        contentDescription = "SONARA AI Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "SONARA AI",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close()
                                            else drawerState.open()
                                        }
                                    },
                                    modifier = Modifier.testTag("hamburger_menu_button")
                                ) {
                                    Icon(
                                        imageVector = if (drawerState.isOpen) Icons.Rounded.Close else Icons.Rounded.Menu,
                                        contentDescription = if (drawerState.isOpen) "Close menu" else "Open menu",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navigateTo(AppRoute.PREMIUM) },
                                    modifier = Modifier.testTag("topbar_premium_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkspacePremium,
                                        contentDescription = "Premium UPI plans",
                                        tint = if (isPremium) SonicEmerald else SonicGold
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ObsidianBlack
                            )
                        )
                    }
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MidnightSurface)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        // Floating interstitial ad banner (shown after every 2-3 songs for free users)
                        AnimatedVisibility(visible = showAdBanner && !isPremium && !showFullPlayer) {
                            AdBannerCard(
                                title = "Enjoying SONARO-AI? Go Ad-Free",
                                subtitle = "Remove banners & unlock offline downloads for ₹99/mo.",
                                onUpgradeClick = {
                                    vm.dismissAdBanner()
                                    navigateTo(AppRoute.PREMIUM)
                                },
                                onDismiss = { vm.dismissAdBanner() },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        if (playback.currentSong != null && !showFullPlayer) {
                            MiniPlayerBar(
                                playback = playback,
                                onExpand = { showFullPlayer = true },
                                onTogglePlayPause = { vm.togglePlayPause() },
                                onNext = { vm.skipNext() }
                            )
                        }

                        if (isMainTab || currentRoute == AppRoute.MUSIC_DNA.route || currentRoute == AppRoute.PREMIUM.route || currentRoute == AppRoute.ANALYTICS.route) {
                            NavigationBar(
                                containerColor = MidnightSurface,
                                tonalElevation = 0.dp
                            ) {
                                NavigationBarItem(
                                    selected = currentRoute == AppRoute.HOME.route,
                                    onClick = { navigateTo(AppRoute.HOME) },
                                    icon = {
                                        Icon(
                                            if (currentRoute == AppRoute.HOME.route) Icons.Rounded.Home else Icons.Outlined.Home,
                                            contentDescription = "Home"
                                        )
                                    },
                                    label = { Text("Home") },
                                    colors = navItemColors(),
                                    modifier = Modifier.testTag("bottom_nav_home")
                                )
                                NavigationBarItem(
                                    selected = currentRoute == AppRoute.SEARCH.route,
                                    onClick = { navigateTo(AppRoute.SEARCH) },
                                    icon = {
                                        Icon(
                                            if (currentRoute == AppRoute.SEARCH.route) Icons.Rounded.Search else Icons.Outlined.Search,
                                            contentDescription = "Search"
                                        )
                                    },
                                    label = { Text("Search") },
                                    colors = navItemColors(),
                                    modifier = Modifier.testTag("bottom_nav_search")
                                )
                                NavigationBarItem(
                                    selected = currentRoute == AppRoute.LIBRARY.route,
                                    onClick = { navigateTo(AppRoute.LIBRARY) },
                                    icon = {
                                        Icon(
                                            if (currentRoute == AppRoute.LIBRARY.route) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                                            contentDescription = "Library"
                                        )
                                    },
                                    label = { Text("Library") },
                                    colors = navItemColors(),
                                    modifier = Modifier.testTag("bottom_nav_library")
                                )
                                NavigationBarItem(
                                    selected = currentRoute == AppRoute.TASKS.route,
                                    onClick = { navigateTo(AppRoute.TASKS) },
                                    icon = {
                                        Icon(
                                            if (currentRoute == AppRoute.TASKS.route) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                            contentDescription = "Tasks"
                                        )
                                    },
                                    label = { Text("Tasks") },
                                    colors = navItemColors(),
                                    modifier = Modifier.testTag("bottom_nav_tasks")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AppRoute.HOME.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(AppRoute.HOME.route) {
                        HomeScreen(
                            feedState = homeFeed,
                            currentSongId = playback.currentSong?.id,
                            likedSongIds = likedIds,
                            downloadingSongIds = downloadingIds,
                            isPremium = isPremium,
                            displayName = profile?.displayName ?: "Listener",
                            bottomPaddingDp = miniPlayerHeightDp,
                            onPlaySong = { song, queue -> vm.playSong(song, queue) },
                            onToggleLike = { vm.toggleLikeSong(it) },
                            onDownload = { vm.downloadSongForOffline(it) },
                            onAddToPlaylist = { songForPlaylistPicker = it },
                            onRetry = { vm.loadHomeTrending() },
                            onJumpToSearch = { navigateTo(AppRoute.SEARCH) },
                            onGoPremium = { navigateTo(AppRoute.PREMIUM) },
                            onHomeAdVisible = { vm.logHomeAdImpression() }
                        )
                    }

                    composable(AppRoute.SEARCH.route) {
                        SearchScreen(
                            query = searchQuery,
                            filter = searchFilter,
                            results = searchResults,
                            isSearching = isSearching,
                            currentSongId = playback.currentSong?.id,
                            likedSongIds = likedIds,
                            downloadingSongIds = downloadingIds,
                            bottomPaddingDp = miniPlayerHeightDp,
                            onQueryChange = { vm.onSearchQueryChange(it) },
                            onClearQuery = { vm.clearSearch() },
                            onFilterChange = { vm.onSearchFilterChange(it) },
                            onPlaySong = { song, queue -> vm.playSong(song, queue) },
                            onToggleLike = { vm.toggleLikeSong(it) },
                            onDownload = { vm.downloadSongForOffline(it) },
                            onAddToPlaylist = { songForPlaylistPicker = it }
                        )
                    }

                    composable(AppRoute.LIBRARY.route) {
                        LibraryScreen(
                            likedState = likedState,
                            playlistsState = playlistsState,
                            downloadsState = downloadsState,
                            historyState = historyState,
                            currentSongId = playback.currentSong?.id,
                            isPremium = isPremium,
                            bottomPaddingDp = miniPlayerHeightDp,
                            onPlaySong = { song, queue -> vm.playSong(song, queue) },
                            onToggleLike = { vm.toggleLikeSong(it) },
                            onCreatePlaylist = { n, d -> vm.createPlaylist(n, d) },
                            onDeletePlaylist = { vm.deletePlaylist(it) },
                            onDeleteDownload = { vm.deleteDownload(it) },
                            onGoPremium = { navigateTo(AppRoute.PREMIUM) }
                        )
                    }

                    composable(AppRoute.TASKS.route) {
                        TasksScreen(
                            tasksState = tasksState,
                            bottomPaddingDp = miniPlayerHeightDp,
                            onAddTask = { title, desc, priority, onDone ->
                                vm.addTask(title, desc, priority, onDone)
                            },
                            onToggleTask = { vm.toggleTaskCompleted(it) },
                            onUpdateTask = { id, title, desc, priority, onDone ->
                                vm.updateTask(id, title, desc, priority, onDone)
                            },
                            onDeleteTask = { vm.deleteTask(it) }
                        )
                    }

                    composable(AppRoute.MUSIC_DNA.route) {
                        MusicDnaScreen(
                            profile = profile,
                            historyState = historyState,
                            likedState = likedState,
                            downloadsState = downloadsState,
                            bottomPaddingDp = miniPlayerHeightDp
                        )
                    }

                    composable(AppRoute.PREMIUM.route) {
                        PremiumScreen(
                            profile = profile,
                            bottomPaddingDp = miniPlayerHeightDp,
                            onSubmitPayment = { plan, amount, utr, onDone ->
                                vm.submitUpiPayment(plan, amount, utr, onDone)
                            },
                            onShowMessage = { vm.postToast(it) }
                        )
                    }

                    composable(AppRoute.ANALYTICS.route) {
                        AnalyticsScreen(
                            isAdmin = vm.isAdmin,
                            profile = profile,
                            adEventsState = adEventsState,
                            subscriptionsState = subscriptionsState,
                            bottomPaddingDp = miniPlayerHeightDp,
                            onAdminReview = { req, approve -> vm.adminReviewPayment(req, approve) }
                        )
                    }

                    composable(AppRoute.PRIVACY.route) {
                        LegalDocumentScreen(
                            title = "Privacy Policy",
                            sections = PrivacyPolicySections,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoute.TERMS.route) {
                        LegalDocumentScreen(
                            title = "Terms & Conditions",
                            sections = TermsConditionsSections,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        // Full-screen Now Playing Overlay
        FullScreenNowPlayingOverlay(
            visible = showFullPlayer,
            playback = playback,
            isLiked = playback.currentSong?.let { likedIds.contains(it.id) || likedIds.contains(it.safeDocId) } == true,
            isPremium = isPremium,
            isHighQuality = isHighQuality,
            isDownloading = playback.currentSong?.let { downloadingIds.contains(it.id) } == true,
            showAdBanner = showAdBanner,
            adBannerTitle = adBannerTitle,
            onCollapse = { showFullPlayer = false },
            onTogglePlayPause = { vm.togglePlayPause() },
            onSeek = { vm.seekTo(it) },
            onNext = { vm.skipNext() },
            onPrevious = { vm.skipPrevious() },
            onToggleShuffle = { vm.toggleShuffle() },
            onToggleRepeat = { vm.toggleRepeat() },
            onToggleLike = { vm.toggleLikeSong(it) },
            onDownload = { vm.downloadSongForOffline(it) },
            onAddToPlaylist = { songForPlaylistPicker = it },
            onToggleQuality = { vm.toggleAudioQuality() },
            onDismissAd = { vm.dismissAdBanner() },
            onGoPremium = { navigateTo(AppRoute.PREMIUM) },
            onDismissError = { vm.dismissPlayerError() }
        )

        // Add-to-Playlist Picker Dialog
        songForPlaylistPicker?.let { song ->
            AlertDialog(
                onDismissRequest = { songForPlaylistPicker = null },
                containerColor = ElevatedCard,
                title = { Text("Add to Playlist") },
                text = {
                    if (playlists.isEmpty()) {
                        Text(
                            text = "Create a playlist in Library first, then add \"${song.title}\".",
                            color = TextSecondary
                        )
                    } else {
                        Column {
                            playlists.forEach { pl ->
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            vm.addSongToPlaylist(pl, song)
                                            songForPlaylistPicker = null
                                        }
                                ) {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { songForPlaylistPicker = null }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = SonicEmerald,
    selectedTextColor = SonicEmerald,
    indicatorColor = SonicEmerald.copy(alpha = 0.16f),
    unselectedIconColor = TextSecondary,
    unselectedTextColor = TextSecondary
)
