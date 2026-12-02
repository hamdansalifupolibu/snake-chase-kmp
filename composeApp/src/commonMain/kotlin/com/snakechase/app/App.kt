package com.snakechase.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.snakechase.app.domain.model.GamePhase
import com.snakechase.app.domain.model.SoundId
import com.snakechase.app.hunt.HuntProgress
import com.snakechase.app.network.ConnectivityMonitor
import com.snakechase.app.network.OnlineRooms
import com.snakechase.app.online.OnlineDuelRepository
import com.snakechase.app.online.UploadQueue
import com.snakechase.app.platform.AudioManager
import com.snakechase.app.platform.HapticsManager
import com.snakechase.app.presentation.GameIntent
import com.snakechase.app.presentation.GameViewModel
import com.snakechase.app.profile.PlayerCard
import com.snakechase.app.share.ShareCardData
import com.snakechase.app.share.ShareCards
import com.snakechase.app.share.ShareIdentity
import com.snakechase.app.ui.components.DailyRewardDialog
import com.snakechase.app.ui.components.LaunchScreen
import com.snakechase.app.ui.components.LevelArt
import com.snakechase.app.ui.components.OfflineBanner
import com.snakechase.app.ui.components.ProfileEditor
import com.snakechase.app.ui.components.ProfilePage
import com.snakechase.app.ui.components.RotateDeviceGuard
import com.snakechase.app.ui.components.WelcomeTour
import com.snakechase.app.ui.components.levelLook
import com.snakechase.app.ui.screens.DeathReplayView
import com.snakechase.app.ui.screens.GameOverScreen
import com.snakechase.app.ui.screens.GameScreen
import com.snakechase.app.ui.screens.LevelVictoryScreen
import com.snakechase.app.ui.screens.MenuScreen
import com.snakechase.app.ui.screens.MultiplayerScreen
import com.snakechase.app.ui.screens.SnakeHuntScreen
import com.snakechase.app.ui.share.SharePage
import com.snakechase.app.ui.theme.BaseNavy
import com.snakechase.app.ui.theme.LocalButtonSound
import com.snakechase.app.ui.theme.LocalPanelAccent
import com.snakechase.app.ui.theme.LocalPanelFill
import com.snakechase.app.ui.theme.SnakeChaseTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    SnakeChaseTheme {
        // safeDrawing keeps UI clear of status bar, nav bar and camera cutouts on
        // Android/iOS; on desktop the insets are zero so this is a no-op.
        Surface(
            // Paint navy first (fills behind the system bars), then inset the content.
            modifier = Modifier
                .fillMaxSize()
                .background(BaseNavy)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = BaseNavy,
        ) {
            // Start loading the five level paintings now, while the launch screen is up (see LevelArt).
            LevelArt.preload()
            val viewModel = koinViewModel<GameViewModel>()
            val audioManager = koinInject<AudioManager>()
            val hapticsManager = koinInject<HapticsManager>()
            val state by viewModel.state.collectAsState()

            // App-wide online services: reachability checks and the offline upload queue.
            val connectivity = koinInject<ConnectivityMonitor>()
            val uploads = koinInject<UploadQueue>()
            val appScope = rememberCoroutineScope()
            LaunchedEffect(Unit) {
                connectivity.start(appScope)
                uploads.start(appScope)
            }
            val isOffline = connectivity.online.collectAsState().value == false
            val pendingUploads by uploads.pending.collectAsState()
            var editingProfile by remember { mutableStateOf(false) }
            var profileShare by remember { mutableStateOf<ShareCardData?>(null) }

            CompositionLocalProvider(
                LocalButtonSound provides { audioManager.playSfx(SoundId.BUTTON_CLICK) },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.phase) {
                        GamePhase.MENU -> {
                            MenuScreen(state = state, viewModel = viewModel)
                        }
                        GamePhase.COUNTDOWN,
                        GamePhase.PLAYING,
                        GamePhase.PAUSED,
                        -> InLevelTheme(state.levelId) {
                            GameScreen(state = state, viewModel = viewModel)
                        }
                        GamePhase.LEVEL_VICTORY -> InLevelTheme(state.levelId) {
                            LevelVictoryScreen(state = state, viewModel = viewModel)
                        }
                        GamePhase.GAME_OVER,
                        GamePhase.LEVEL_COMPLETE,
                        -> InLevelTheme(state.levelId) {
                            val replay by viewModel.deathReplay.collectAsState()
                            val r = replay
                            if (r != null && state.phase == GamePhase.GAME_OVER) {
                                DeathReplayView(r) { viewModel.handleIntent(GameIntent.DeathReplayDone) }
                            } else {
                                GameOverScreen(state = state, viewModel = viewModel)
                            }
                        }
                        GamePhase.MULTIPLAYER_PLAYING,
                        GamePhase.MULTIPLAYER_QUEUE,
                        -> {
                            MultiplayerScreen(
                                audioManager = audioManager,
                                hapticsManager = hapticsManager,
                                playerName = state.settings.playerName,
                                onlineRepository = koinInject<OnlineDuelRepository>(),
                                onlineRooms = koinInject<OnlineRooms>(),
                                profiles = koinInject(),
                                connectivity = koinInject(),
                                uploads = koinInject(),
                                steeringMode = state.settings.steeringMode,
                                onReturnToMenu = { viewModel.handleIntent(GameIntent.ReturnToMenu) },
                            )
                        }
                        GamePhase.SNAKE_HUNT -> {
                            SnakeHuntScreen(
                                playerName = state.profile.name,
                                steeringMode = state.settings.steeringMode,
                                progress = koinInject(),
                                audioManager = audioManager,
                                hapticsManager = hapticsManager,
                                profiles = koinInject(),
                                onExit = { viewModel.handleIntent(GameIntent.ReturnToMenu) },
                            )
                        }
                        else -> {
                            MenuScreen(state = state, viewModel = viewModel)
                        }
                    }

                    val inGame = state.phase in setOf(
                        GamePhase.COUNTDOWN,
                        GamePhase.PLAYING,
                        GamePhase.PAUSED,
                        GamePhase.MULTIPLAYER_PLAYING,
                        GamePhase.MULTIPLAYER_QUEUE,
                        GamePhase.SNAKE_HUNT,
                    )
                    if (isOffline && !inGame) {
                        OfflineBanner(pendingUploads, Modifier.align(Alignment.TopCenter))
                    }

                    // ─── Profile (first launch is mandatory: rivals and the leaderboard see this name) ───
                    val share = profileShare
                    val dailyClaim = state.dailyClaim
                    when {
                        !state.profile.isSetUp -> ProfileEditor(
                            profile = state.profile,
                            firstTime = true,
                            onSave = { name, avatar -> viewModel.handleIntent(GameIntent.SaveProfile(name, avatar)) },
                        )
                        editingProfile -> ProfileEditor(
                            profile = state.profile,
                            firstTime = false,
                            onSave = { name, avatar ->
                                viewModel.handleIntent(GameIntent.SaveProfile(name, avatar))
                                editingProfile = false
                            },
                            onClose = { editingProfile = false },
                        )
                        share != null -> SharePage(share) { profileShare = null }
                        state.showProfileOverlay && !inGame -> {
                            val hunts = koinInject<HuntProgress>()
                            val card = PlayerCard(
                                profile = state.profile,
                                levelStars = state.levelStarRatings,
                                huntStars = (1..5).associateWith { hunts.stars(it) },
                            )
                            ProfilePage(
                                card = card,
                                skin = state.activeSnakeSkin,
                                orb = state.activeOrbSkin,
                                isOffline = isOffline,
                                pendingUploads = pendingUploads,
                                onEdit = { editingProfile = true },
                                onShare = {
                                    profileShare = ShareCards.profile(
                                        card,
                                        ShareIdentity(state.profile.name, state.profile.avatar, state.activeSnakeSkin, state.activeOrbSkin),
                                    )
                                },
                                onClose = { viewModel.handleIntent(GameIntent.CloseProfile) },
                            )
                        }
                        dailyClaim != null && state.phase == GamePhase.MENU -> DailyRewardDialog(
                            claim = dailyClaim,
                            onClose = { viewModel.handleIntent(GameIntent.DismissDailyReward) },
                        )
                    }

                    // Welcome tour, once, after the name is set and any daily reward is collected.
                    if (state.phase == GamePhase.MENU && state.profile.isSetUp && !state.settings.tourSeen && state.dailyClaim == null) {
                        WelcomeTour(onDone = {
                            viewModel.handleIntent(GameIntent.UpdateSettings { it.copy(tourSeen = true) })
                        })
                    }

                    // Phone browsers held upright: guide the player to turn the phone (web only).
                    RotateDeviceGuard()

                    // Opening moment: the Snake Chase painting, the logo and a bead loader, then fade in.
                    var showLaunch by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        // Stay up until the five level paintings are ready, so the menu opens complete;
                        // on a slow connection, open anyway after a while (late paintings fade in).
                        delay(LAUNCH_SCREEN_MS)
                        withTimeoutOrNull(LAUNCH_ART_WAIT_MS) {
                            LevelArt.loaded.first { it.size == LevelArt.COUNT }
                        }
                        showLaunch = false
                    }
                    AnimatedVisibility(
                        visible = showLaunch,
                        enter = EnterTransition.None,
                        exit = fadeOut(tween(450)),
                    ) {
                        LaunchScreen()
                    }
                }
            }
        }
    }
}

/** Inside a level, every panel and title plate takes that level's own colours. */
@Composable
private fun InLevelTheme(levelId: Int, content: @Composable () -> Unit) {
    val look = levelLook(levelId)
    CompositionLocalProvider(
        LocalPanelFill provides look.panel,
        LocalPanelAccent provides look.accent,
        content = content,
    )
}

/** The shortest time the launch screen stays up before fading into the game. */
private const val LAUNCH_SCREEN_MS = 2_000L

/** After that, how much longer it may wait for the level paintings on a slow connection. */
private const val LAUNCH_ART_WAIT_MS = 8_000L
