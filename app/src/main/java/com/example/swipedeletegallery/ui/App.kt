package com.example.swipedeletegallery.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.swipedeletegallery.ui.screens.FolderScreen
import com.example.swipedeletegallery.ui.screens.HomeScreen
import com.example.swipedeletegallery.ui.screens.ViewerScreen

@Composable
fun App(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.Home,
        modifier = modifier,
    ) {
        composable(Routes.Home) {
            HomeScreen(
                onOpenViewer = { startIndex, bucketId ->
                    navController.navigate("${Routes.Viewer}?startIndex=$startIndex&bucketId=$bucketId")
                },
                onOpenFolder = { bucketId ->
                    navController.navigate("${Routes.Folder}/$bucketId")
                },
            )
        }

        composable(
            route = "${Routes.Folder}/{bucketId}",
            arguments = listOf(navArgument("bucketId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val bucketId = backStackEntry.arguments?.getLong("bucketId") ?: -1L
            FolderScreen(
                bucketId = bucketId,
                onBack = { navController.popBackStack() },
                onOpenViewer = { startIndex ->
                    navController.navigate("${Routes.Viewer}?startIndex=$startIndex&bucketId=$bucketId")
                },
            )
        }

        composable(
            route = "${Routes.Viewer}?startIndex={startIndex}&bucketId={bucketId}",
            arguments = listOf(
                navArgument("startIndex") { type = NavType.IntType },
                navArgument("bucketId") { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val startIndex = backStackEntry.arguments?.getInt("startIndex") ?: 0
            val bucketId = backStackEntry.arguments?.getLong("bucketId") ?: -1L

            ViewerScreen(
                startIndex = startIndex,
                bucketId = bucketId,
                onExit = { navController.popBackStack() },
            )
        }
    }
}

object Routes {
    const val Home = "home"
    const val Folder = "folder"
    const val Viewer = "viewer"
}
