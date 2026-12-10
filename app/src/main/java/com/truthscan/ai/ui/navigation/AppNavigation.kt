package com.truthscan.ai.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.truthscan.ai.ui.components.GlassScaffoldBackground
import com.truthscan.ai.ui.screens.AboutPrivacyScreen
import com.truthscan.ai.ui.screens.BookmarksScreen
import com.truthscan.ai.ui.screens.ClaimVerifyScreen
import com.truthscan.ai.ui.screens.ComparisonScreen
import com.truthscan.ai.ui.screens.DeveloperScreen
import com.truthscan.ai.ui.screens.FactCheckExplorerScreen
import com.truthscan.ai.ui.screens.HistoryScreen
import com.truthscan.ai.ui.screens.HomeScreen
import com.truthscan.ai.ui.screens.LiveSearchScreen
import com.truthscan.ai.ui.screens.OcrScreen
import com.truthscan.ai.ui.screens.ResultScreen
import com.truthscan.ai.ui.screens.ScannerScreen
import com.truthscan.ai.ui.screens.SettingsScreen
import com.truthscan.ai.ui.screens.UrlVerifyScreen
import com.truthscan.ai.ui.theme.LocalGlassPalette
import com.truthscan.ai.ui.viewmodel.TruthScanViewModel

object Routes {
    const val HOME = "home"
    const val SCANNER = "scanner"
    const val URL_VERIFY = "url_verify"
    const val CLAIM_VERIFY = "claim_verify"
    const val OCR = "ocr"
    const val LIVE_SEARCH = "live_search"
    const val RESULT = "result"
    const val COMPARISON = "comparison"
    const val FACT_CHECKS = "fact_checks"
    const val HISTORY = "history"
    const val BOOKMARKS = "bookmarks"
    const val SETTINGS = "settings"
    const val DEVELOPER = "developer"
    const val ABOUT_PRIVACY = "about_privacy"
}

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val mainTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Rounded.Home),
    BottomTab(Routes.SCANNER, "Scan", Icons.Rounded.Radar),
    BottomTab(Routes.LIVE_SEARCH, "Search", Icons.Rounded.Search),
    BottomTab(Routes.FACT_CHECKS, "Debunks", Icons.Rounded.FactCheck),
    BottomTab(Routes.BOOKMARKS, "Library", Icons.Rounded.Bookmark)
)

@Composable
fun TruthScanRoot(viewModel: TruthScanViewModel) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    LaunchedEffect(state.pendingScanInput) {
        if (state.pendingScanInput.isNotBlank() && currentRoute != Routes.SCANNER) {
            navController.navigate(Routes.SCANNER) { launchSingleTop = true }
        }
    }

    val showBottomBar = currentRoute in mainTabs.map { it.route }

    GlassScaffoldBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    LiquidGlassBottomBar(
                        currentRoute = currentRoute,
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    enterTransition = { fadeIn(tween(200)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(200)) },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(200)) },
                    popExitTransition = { fadeOut(tween(160)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(200)) }
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            state = state,
                            onNavigate = { navController.navigate(it) },
                            onQuickVerify = { text ->
                                viewModel.startVerification(text, "HEADLINE") {
                                    navController.navigate(Routes.RESULT)
                                }
                            },
                            onOpenReport = { report ->
                                viewModel.openReport(report)
                                navController.navigate(Routes.RESULT)
                            }
                        )
                    }
                    composable(Routes.SCANNER) {
                        ScannerScreen(
                            state = state,
                            onRegionChange = viewModel::setRegion,
                            onToggleAi = viewModel::setUseAiAnalysis,
                            onClearError = viewModel::clearError,
                            onStartScan = { input, type ->
                                viewModel.startVerification(input, type) {
                                    navController.navigate(Routes.RESULT)
                                }
                            },
                            onNavigate = { navController.navigate(it) }
                        )
                    }
                    composable(Routes.URL_VERIFY) {
                        UrlVerifyScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onInspectUrl = viewModel::inspectUrl,
                            onVerifyArticle = { text, url, headline ->
                                viewModel.startVerification(text, "URL", sourceUrl = url, headlineOverride = headline) {
                                    navController.navigate(Routes.RESULT)
                                }
                            }
                        )
                    }
                    composable(Routes.CLAIM_VERIFY) {
                        ClaimVerifyScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onRegionChange = viewModel::setRegion,
                            onVerifyClaim = { text, type ->
                                viewModel.startVerification(text, type) {
                                    navController.navigate(Routes.RESULT)
                                }
                            }
                        )
                    }
                    composable(Routes.OCR) {
                        OcrScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onImageSelected = viewModel::runOcrOnImage,
                            onTextEdited = viewModel::updateOcrText,
                            onVerifyText = { text ->
                                viewModel.startVerification(text, "OCR") {
                                    navController.navigate(Routes.RESULT)
                                }
                            }
                        )
                    }
                    composable(Routes.LIVE_SEARCH) {
                        LiveSearchScreen(
                            state = state,
                            onRegionChange = viewModel::setRegion,
                            onSearch = { q -> viewModel.runLiveWebSearch(q) },
                            onVerifyStory = { item ->
                                viewModel.startVerification(
                                    input = "${item.title}. ${item.snippet}",
                                    inputType = "HEADLINE",
                                    sourceUrl = item.url,
                                    headlineOverride = item.title
                                ) {
                                    navController.navigate(Routes.RESULT)
                                }
                            }
                        )
                    }
                    composable(Routes.RESULT) {
                        ResultScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onToggleBookmark = { id -> viewModel.toggleBookmark(id) },
                            onOpenComparison = { navController.navigate(Routes.COMPARISON) },
                            onReverify = { report ->
                                viewModel.startVerification(report.rawInput, report.inputType, report.regionScope, report.sourceUrl, report.headline)
                            }
                        )
                    }
                    composable(Routes.COMPARISON) {
                        ComparisonScreen(
                            report = state.currentReport,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.FACT_CHECKS) {
                        FactCheckExplorerScreen(
                            state = state,
                            onRefresh = viewModel::refreshFactCheckExplorer,
                            onVerifyFactCheck = { item ->
                                viewModel.startVerification(
                                    input = item.title,
                                    inputType = "CLAIM",
                                    sourceUrl = item.url,
                                    headlineOverride = item.title
                                ) {
                                    navController.navigate(Routes.RESULT)
                                }
                            }
                        )
                    }
                    composable(Routes.HISTORY) {
                        HistoryScreen(
                            reports = state.history,
                            onBack = { navController.popBackStack() },
                            onOpenReport = { report ->
                                viewModel.openReport(report)
                                navController.navigate(Routes.RESULT)
                            },
                            onDelete = viewModel::deleteReport,
                            onClearAll = { viewModel.clearHistory(keepBookmarks = true) }
                        )
                    }
                    composable(Routes.BOOKMARKS) {
                        BookmarksScreen(
                            bookmarks = state.bookmarks,
                            onOpenReport = { report ->
                                viewModel.openReport(report)
                                navController.navigate(Routes.RESULT)
                            },
                            onRemoveBookmark = viewModel::toggleBookmark,
                            onOpenHistory = { navController.navigate(Routes.HISTORY) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            state = state,
                            adapters = viewModel.allAdapters,
                            onBack = { navController.popBackStack() },
                            onToggleDark = viewModel::toggleDarkMode,
                            onRegionChange = viewModel::setRegion,
                            onUpdateWorkerUrl = viewModel::updateWorkerUrl,
                            onUpdateGeminiKey = viewModel::updateOptionalGeminiKey,
                            onToggleAi = viewModel::setUseAiAnalysis,
                            onChangeCacheTtl = viewModel::setCacheTtlMinutes,
                            onClearCache = viewModel::clearApiCache,
                            onToggleSource = viewModel::toggleSourceAdapter,
                            onOpenDeveloper = { navController.navigate(Routes.DEVELOPER) },
                            onOpenAbout = { navController.navigate(Routes.ABOUT_PRIVACY) }
                        )
                    }
                    composable(Routes.DEVELOPER) {
                        DeveloperScreen(onBack = { navController.popBackStack() })
                    }
                    composable(Routes.ABOUT_PRIVACY) {
                        AboutPrivacyScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassBottomBar(
    currentRoute: String,
    onSelect: (String) -> Unit
) {
    val glass = LocalGlassPalette.current
    val capsuleShape = RoundedCornerShape(50)
    val rimBrush = Brush.verticalGradient(
        colors = if (glass.isDark) {
            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
        } else {
            listOf(Color.Black.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.05f))
        }
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(capsuleShape)
                .background(glass.navBarFill)
                .border(width = 1.dp, brush = rimBrush, shape = capsuleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            mainTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) glass.textPrimary else glass.textSecondary
                val pillShape = RoundedCornerShape(50)
                val interaction = remember { MutableInteractionSource() }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(if (selected) glass.navPillFill else Color.Transparent)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 0.8.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            glass.textPrimary.copy(alpha = 0.28f),
                                            Color.Transparent
                                        )
                                    ),
                                    shape = pillShape
                                )
                            } else Modifier
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(tab.route) }
                        )
                        .padding(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint
                    )
                }
            }
        }
    }
}
