package com.opengemini.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.opengemini.app.ui.ChatViewModel
import com.opengemini.app.ui.components.GeminiDrawerContent
import com.opengemini.app.ui.screens.ApiKeysScreen
import com.opengemini.app.ui.screens.ChatScreen
import com.opengemini.app.ui.screens.SettingsScreen
import com.opengemini.app.ui.screens.VoiceSettingsScreen
import com.opengemini.app.ui.theme.GeminiTheme
import com.opengemini.app.ui.theme.OpenGeminiTheme
import kotlinx.coroutines.launch

private enum class Route {
    CHAT,
    SETTINGS,
    API_KEYS,
    VOICE_SETTINGS,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )

        setContent {
            val vm: ChatViewModel = viewModel()
            val state by vm.state.collectAsState()
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            var currentRoute by remember { mutableStateOf(Route.CHAT) }
            var previousRoute by remember { mutableStateOf(Route.CHAT) }

            LaunchedEffect(state.toastMessage) {
                val msg = state.toastMessage ?: return@LaunchedEffect
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                vm.clearToast()
            }

            BackHandler(enabled = drawerState.isOpen || currentRoute != Route.CHAT) {
                when {
                    drawerState.isOpen -> scope.launch { drawerState.close() }
                    currentRoute == Route.API_KEYS -> currentRoute = previousRoute
                    currentRoute == Route.VOICE_SETTINGS -> currentRoute = Route.SETTINGS
                    currentRoute == Route.SETTINGS -> currentRoute = Route.CHAT
                }
            }

            OpenGeminiTheme(themeMode = state.settings.themeMode) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = currentRoute == Route.CHAT,
                    scrimColor = GeminiTheme.colors.drawerScrim,
                    drawerContent = {
                        GeminiDrawerContent(
                            conversations = state.conversations,
                            activeConversationId = state.activeConversationId,
                            searchQuery = state.searchQuery,
                            onSearchChange = vm::setSearchQuery,
                            onOpenConversation = { id -> vm.openConversation(id) },
                            onNewChat = { vm.startNewChat(temporary = false) },
                            onNewNotebook = { vm.createNotebook("Новый блокнот") },
                            onOpenSettings = {
                                previousRoute = Route.CHAT
                                currentRoute = Route.SETTINGS
                            },
                            onOpenApiKeys = {
                                previousRoute = Route.CHAT
                                currentRoute = Route.API_KEYS
                            },
                            onTogglePin = vm::togglePin,
                            onDeleteConversation = vm::deleteConversation,
                            onClose = { scope.launch { drawerState.close() } },
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            if (targetState != Route.CHAT && initialState == Route.CHAT) {
                                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith fadeOut()
                            } else {
                                fadeIn() togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
                            }
                        },
                        label = "routeTransition",
                    ) { route ->
                        when (route) {
                            Route.CHAT -> ChatScreen(
                                state = state,
                                viewModel = vm,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenSettings = {
                                    previousRoute = Route.CHAT
                                    currentRoute = Route.SETTINGS
                                },
                                onOpenApiKeys = {
                                    previousRoute = Route.CHAT
                                    currentRoute = Route.API_KEYS
                                },
                            )
                            Route.SETTINGS -> SettingsScreen(
                                state = state,
                                viewModel = vm,
                                onBack = { currentRoute = Route.CHAT },
                                onOpenApiKeys = {
                                    previousRoute = Route.SETTINGS
                                    currentRoute = Route.API_KEYS
                                },
                                onOpenVoiceSettings = {
                                    currentRoute = Route.VOICE_SETTINGS
                                },
                            )
                            Route.API_KEYS -> ApiKeysScreen(
                                state = state,
                                viewModel = vm,
                                onBack = { currentRoute = previousRoute },
                            )
                            Route.VOICE_SETTINGS -> VoiceSettingsScreen(
                                state = state,
                                viewModel = vm,
                                onBack = { currentRoute = Route.SETTINGS },
                            )
                        }
                    }
                }
            }
        }
    }
}
