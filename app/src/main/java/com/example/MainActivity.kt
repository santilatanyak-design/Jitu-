package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.CatalogSeedData
import com.example.data.JituRepository
import com.example.data.PdfDocumentGenerator
import com.example.data.SecureDownload
import com.example.data.UiState
import com.example.data.signOutFromGoogle
import com.example.ui.StoreViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.StorefrontScreen
import com.example.ui.theme.JituDigitalTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val STORE = "store"
    const val LIBRARY = "library"
    const val DASHBOARD = "dashboard"
    const val COURSE_DETAIL = "course/{courseId}"
    const val CHECKOUT = "checkout/{courseId}"
    const val READER = "reader/{downloadId}"

    fun courseDetail(id: String) = "course/$id"
    fun checkout(id: String) = "checkout/$id"
    fun reader(downloadId: String) = "reader/$downloadId"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JituDigitalTheme {
                JituAppRoot()
            }
        }
    }
}

@Composable
private fun JituAppRoot() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        val verifiedAdmin = user.email.equals(CatalogSeedData.ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
        key(uid) {
            val vm: StoreViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        StoreViewModel(
                            repository = JituRepository(db),
                            currentUserId = uid,
                            userDisplayName = user.displayName ?: "Reader",
                            userEmail = user.email ?: "",
                            isVerifiedAdmin = verifiedAdmin,
                        )
                    }
                },
            )
            AuthenticatedAppShell(viewModel = vm)
        }
    }
}

@Composable
private fun AuthenticatedAppShell(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val courses by viewModel.catalogCourses.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val lastCheckoutResult by viewModel.lastCheckoutResult.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val downloadsState by viewModel.downloadsState.collectAsStateWithLifecycle()
    val emailDeliveriesState by viewModel.emailDeliveriesState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val downloads = (downloadsState as? UiState.Success)?.data.orEmpty()
    val emailDeliveries = (emailDeliveriesState as? UiState.Success)?.data.orEmpty()
    val bookmarkedIds = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val ownedCourseIds = remember(orders) { orders.map { it.courseId }.toSet() }

    var pendingExportDownload by remember { mutableStateOf<SecureDownload?>(null) }
    var dashboardInitialTab by remember { mutableIntStateOf(0) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val download = pendingExportDownload
        pendingExportDownload = null
        if (uri != null && download != null) {
            viewModel.exportPdfToUri(context, download, uri)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val topTabs = remember {
        listOf(
            TopTab(Routes.STORE, "Store", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_store"),
            TopTab(Routes.LIBRARY, "Library", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_library"),
            TopTab(Routes.DASHBOARD, "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelChrome = currentRoute in topTabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (showTopLevelChrome && !useNavRail) {
                    NavigationBar {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelChrome && useNavRail) {
                    NavigationRail {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("${tab.testTag}_rail"),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.STORE,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(Routes.STORE) {
                        StorefrontScreen(
                            courses = courses,
                            ownedCourseIds = ownedCourseIds,
                            bookmarkedIds = bookmarkedIds,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            userFirstName = viewModel.userDisplayName.substringBefore(" ").ifBlank { "Reader" },
                            onSelectCategory = viewModel::selectCategory,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onOpenCourse = { course ->
                                navController.navigate(Routes.courseDetail(course.id))
                            },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onOpenBundle = {
                                navController.navigate(Routes.courseDetail("full_stack_marketing_bundle"))
                            },
                        )
                    }

                    composable(Routes.LIBRARY) {
                        LibraryScreen(
                            downloads = downloads,
                            isBusy = isBusy,
                            onBrowseStore = {
                                navController.navigate(Routes.STORE) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onReadInApp = { download ->
                                navController.navigate(Routes.reader(download.id))
                            },
                            onDownloadAndOpenPdf = { download ->
                                viewModel.generateAndTrackPdf(context, download) { pdfFile ->
                                    val openIntent = PdfDocumentGenerator.createOpenPdfIntent(context, pdfFile)
                                    val launched = runCatching { context.startActivity(openIntent) }.isSuccess
                                    if (!launched) {
                                        val share = Intent.createChooser(
                                            PdfDocumentGenerator.createSharePdfIntent(context, pdfFile, download.courseTitle),
                                            "Open or Share PDF",
                                        )
                                        runCatching { context.startActivity(share) }
                                    }
                                    viewModel.showMessage("Generated licensed PDF (${download.fileName})")
                                }
                            },
                            onSaveToDevice = { download ->
                                pendingExportDownload = download
                                savePdfLauncher.launch(download.fileName.ifBlank { "jitu_guide.pdf" })
                            },
                            onSharePdf = { download ->
                                viewModel.generateAndTrackPdf(context, download) { pdfFile ->
                                    val chooser = Intent.createChooser(
                                        PdfDocumentGenerator.createSharePdfIntent(context, pdfFile, download.courseTitle),
                                        "Share PDF Playbook",
                                    )
                                    runCatching { context.startActivity(chooser) }
                                }
                            },
                            onRotateLink = viewModel::rotateLink,
                        )
                    }

                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            displayName = viewModel.userDisplayName,
                            userEmail = viewModel.userEmail,
                            profile = profile,
                            orders = orders,
                            downloads = downloads,
                            emailDeliveries = emailDeliveries,
                            isVerifiedAdmin = viewModel.isVerifiedAdmin,
                            initialTab = dashboardInitialTab,
                            isBusy = isBusy,
                            onCopyLink = { url ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Secure PDF Link", url))
                                viewModel.showMessage("Secure download link copied")
                            },
                            onRotateLink = viewModel::rotateLink,
                            onRevokeLink = viewModel::revokeLink,
                            onResendEmail = { delivery, targetEmail ->
                                viewModel.resendEmail(delivery, targetEmail, downloads)
                            },
                            onOpenInMailApp = { delivery ->
                                val chooser = Intent.createChooser(
                                    PdfDocumentGenerator.createEmailReceiptIntent(delivery),
                                    "Send Email Receipt",
                                )
                                runCatching { context.startActivity(chooser) }
                                    .onFailure { viewModel.showMessage("No email app found on this device") }
                            },
                            onUpdateProfile = viewModel::updateCustomerProfile,
                            onPublishCourse = viewModel::publishNewCourse,
                            onSignOut = {
                                signOutFromGoogle(credentialManager, scope)
                            },
                        )
                    }

                    composable(
                        route = Routes.COURSE_DETAIL,
                        arguments = listOf(navArgument("courseId") { type = NavType.StringType }),
                    ) { backStack ->
                        val courseId = backStack.arguments?.getString("courseId").orEmpty()
                        val course = viewModel.findCourseById(courseId) ?: courses.first()
                        CourseDetailScreen(
                            course = course,
                            owned = course.id in ownedCourseIds,
                            bookmarked = course.id in bookmarkedIds,
                            onBack = { navController.popBackStack() },
                            onToggleBookmark = { viewModel.toggleBookmark(course, course.id in bookmarkedIds) },
                            onBuyNow = {
                                viewModel.clearLastCheckoutResult()
                                navController.navigate(Routes.checkout(course.id))
                            },
                            onOpenLibrary = {
                                navController.navigate(Routes.LIBRARY) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(
                        route = Routes.CHECKOUT,
                        arguments = listOf(navArgument("courseId") { type = NavType.StringType }),
                    ) { backStack ->
                        val courseId = backStack.arguments?.getString("courseId").orEmpty()
                        val course = viewModel.findCourseById(courseId) ?: courses.first()
                        CheckoutScreen(
                            course = course,
                            defaultEmail = profile?.deliveryEmail?.ifBlank { viewModel.userEmail } ?: viewModel.userEmail,
                            isBusy = isBusy,
                            checkoutResult = lastCheckoutResult,
                            onBack = {
                                viewModel.clearLastCheckoutResult()
                                navController.popBackStack()
                            },
                            onSubmitPayment = { method, ref, promo, email ->
                                viewModel.completeCheckout(course, method, ref, promo, email) {}
                            },
                            onGoToLibrary = {
                                viewModel.clearLastCheckoutResult()
                                navController.navigate(Routes.LIBRARY) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = false }
                                    launchSingleTop = true
                                }
                            },
                            onGoToDashboardEmails = {
                                viewModel.clearLastCheckoutResult()
                                dashboardInitialTab = 2
                                navController.navigate(Routes.DASHBOARD) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = false }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(
                        route = Routes.READER,
                        arguments = listOf(navArgument("downloadId") { type = NavType.StringType }),
                    ) { backStack ->
                        val downloadId = backStack.arguments?.getString("downloadId").orEmpty()
                        val download = downloads.firstOrNull { it.id == downloadId }
                        val course = download?.let { viewModel.findCourseById(it.courseId) }
                        if (download != null && course != null) {
                            PdfReaderScreen(
                                course = course,
                                download = download,
                                recipientEmail = profile?.deliveryEmail?.ifBlank { viewModel.userEmail } ?: viewModel.userEmail,
                                onBack = { navController.popBackStack() },
                                onExportPdf = {
                                    pendingExportDownload = download
                                    savePdfLauncher.launch(download.fileName.ifBlank { "jitu_guide.pdf" })
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
