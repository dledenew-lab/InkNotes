package com.example.inknotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.inknotes.ui.EditorScreen
import com.example.inknotes.ui.NotesListScreen
import com.example.inknotes.ui.theme.InkNotesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            InkNotesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val nav = rememberNavController()
                    NavHost(navController = nav, startDestination = "list") {
                        composable("list") {
                            NotesListScreen(
                                onOpen = { id -> nav.navigate("editor/$id") },
                                onCreate = { nav.navigate("editor/0") }
                            )
                        }
                        composable(
                            route = "editor/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                            EditorScreen(id = id, onBack = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
