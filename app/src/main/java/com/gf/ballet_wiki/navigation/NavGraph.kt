package com.gf.ballet_wiki.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gf.ballet_wiki.screens.catalog.CatalogScreen
import com.gf.ballet_wiki.screens.detail.DetailScreen
import com.gf.ballet_wiki.screens.notes.NotesScreen

@Composable
fun EnPointeNavGraph(
        modifier: Modifier = Modifier,
        navController: NavHostController = rememberNavController(),
        startDestination: String = Screen.Catalog.route
                    ) {
    NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier
           ) {
        composable(Screen.Catalog.route) {
            CatalogScreen(
                    onBalletClick = { workId ->
                        navController.navigate(Screen.Detail.createRoute(workId))
                    },
                    onOpenNotesClick = {
                        navController.navigate(Screen.Notes.createRoute(-1, ""))
                    }
                         )
        }

        composable(
                route = Screen.Detail.route,
                arguments = listOf(
                        navArgument("workId") { type = NavType.IntType }
                                  )
                  ) { backStackEntry ->
            val workId = backStackEntry.arguments?.getInt("workId") ?: -1
            DetailScreen(
                    workId = workId,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenNotes = { id, title ->
                        navController.navigate(Screen.Notes.createRoute(id, title))
                    }
                        )
        }

        composable(
                route = Screen.Notes.route,
                arguments = listOf(
                        navArgument("workId") {
                            type = NavType.IntType
                            defaultValue = -1
                        },
                        navArgument("workTitle") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                                  )
                  ) { backStackEntry ->
            val workId = backStackEntry.arguments?.getInt("workId") ?: -1
            val workTitle = backStackEntry.arguments?.getString("workTitle").orEmpty()
            NotesScreen(
                    workId = workId,
                    workTitle = workTitle,
                    onNavigateBack = { navController.popBackStack() }
                       )
        }
    }
}
