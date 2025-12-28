package com.localllm.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.localllm.app.data.database.AppDatabase
import com.localllm.app.data.repository.ChatRepository
import com.localllm.app.ui.screens.*
import com.localllm.app.ui.theme.LocalLLMTheme
import com.localllm.app.viewmodel.ChatViewModel
import com.localllm.app.viewmodel.ModelViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            LocalLLMTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LocalLLMApp()
                }
            }
        }
    }
}

@Composable
fun LocalLLMApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                onNavigateToDownload = {
                    navController.navigate("download")
                },
                onNavigateToChat = { modelId ->
                    navController.navigate("chat/$modelId")
                },
                onNavigateToSettings = {
                    navController.navigate("settings")
                }
            )
        }

        composable("download") {
            ModelDownloadScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "chat/{modelId}",
            arguments = listOf(navArgument("modelId") { type = NavType.StringType })
        ) { backStackEntry ->
            val modelId = backStackEntry.arguments?.getString("modelId") ?: return@composable

            // Create a new chat for this model
            val scope = rememberCoroutineScope()
            var chatId by remember { mutableStateOf<Long?>(null) }

            LaunchedEffect(modelId) {
                scope.launch {
                    // In a real app, you'd inject this properly
                    val database = AppDatabase.getDatabase(navController.context)
                    val chatRepository = ChatRepository(
                        database.chatDao(),
                        database.chatMessageDao()
                    )

                    // Create new chat
                    val newChatId = chatRepository.createChat(
                        modelId = modelId,
                        title = "New Chat"
                    )
                    chatId = newChatId
                }
            }

            chatId?.let { id ->
                ChatScreen(
                    chatId = id,
                    modelId = modelId,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }

        composable("settings") {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
