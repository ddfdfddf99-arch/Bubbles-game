package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppRoute
import com.example.game.GameViewModel
import com.example.ui.DailyRewardsScreen
import com.example.ui.GameScreen
import com.example.ui.LevelMapScreen
import com.example.ui.MainMenuScreen
import com.example.ui.SettingsScreen
import com.example.ui.ShopScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val route by viewModel.route.collectAsStateWithLifecycle()
                val progress by viewModel.progress.collectAsStateWithLifecycle()
                val gameState by viewModel.gameState.collectAsStateWithLifecycle()

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                    viewModel.sound.notifyUserInteraction()
                                }
                            }
                        }
                ) {
                    AnimatedContent(
                        targetState = route,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith
                                fadeOut(animationSpec = tween(180))
                        },
                        label = "screen_transition"
                    ) { currentRoute ->
                        when (currentRoute) {
                            AppRoute.Menu -> MainMenuScreen(progress = progress, viewModel = viewModel)
                            AppRoute.LevelMap -> LevelMapScreen(progress = progress, viewModel = viewModel)
                            AppRoute.DailyRewards -> DailyRewardsScreen(progress = progress, viewModel = viewModel)
                            AppRoute.Shop -> ShopScreen(progress = progress, viewModel = viewModel)
                            AppRoute.Settings -> SettingsScreen(progress = progress, viewModel = viewModel)
                            is AppRoute.Gameplay -> {
                                val live = gameState
                                if (live != null) {
                                    GameScreen(state = live, progress = progress, viewModel = viewModel)
                                } else {
                                    MainMenuScreen(progress = progress, viewModel = viewModel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppPause()
    }
}
