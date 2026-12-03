package com.gf.ballet_wiki.navigation

sealed class Screen(val route: String) {
    object Catalog : Screen("catalog")

    object Detail : Screen("detail/{workId}") {
        fun createRoute(workId: Int): String = "detail/$workId"
    }

    object Notes : Screen("notes?workId={workId}&workTitle={workTitle}") {
        fun createRoute(workId: Int = -1, workTitle: String = ""): String {
            return "notes?workId=$workId&workTitle=$workTitle"
        }
    }
}
