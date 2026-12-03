package com.gf.ballet_wiki.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.ui.theme.PlusJakartaSansFontFamily

/**
 * Reusable Bottom Navigation Bar Component
 */
@Composable
fun AppBottomBar(
        isFavoritesFilterActive: Boolean,
        onRepertoireClick: () -> Unit,
        onSelectionClick: () -> Unit,
        onNotesClick: () -> Unit,
        modifier: Modifier = Modifier
                ) {
    NavigationBar(
            modifier = modifier,
            containerColor = colorResource(id = R.color.ballet_bottom_nav_bg),
            tonalElevation = 8.dp
                 ) {
        // Tab 1: Repertoire
        NavigationBarItem(
                selected = !isFavoritesFilterActive,
                onClick = onRepertoireClick,
                icon = {
                    Icon(
                            painter = painterResource(id = R.drawable.ic_nav_repertoire),
                            contentDescription = "Repertorio",
                            modifier = Modifier.size(24.dp)
                        )
                },
                label = {
                    Text(
                            text = "Repertorio",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                },
                colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_active
                                                         ),
                        selectedTextColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_active
                                                         ),
                        unselectedIconColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_inactive
                                                           ),
                        unselectedTextColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_inactive
                                                           ),
                        indicatorColor = colorResource(id = R.color.ballet_bottom_nav_indicator)
                                                         )
                         )

        // Tab 2: Selection (Favorites)
        NavigationBarItem(
                selected = isFavoritesFilterActive,
                onClick = onSelectionClick,
                icon = {
                    Icon(
                            painter = painterResource(id = R.drawable.ic_filter_heart),
                            contentDescription = "Selección",
                            modifier = Modifier.size(24.dp)
                        )
                },
                label = {
                    Text(
                            text = "Selección",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                },
                colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_active
                                                         ),
                        selectedTextColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_active
                                                         ),
                        unselectedIconColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_inactive
                                                           ),
                        unselectedTextColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_inactive
                                                           ),
                        indicatorColor = colorResource(id = R.color.ballet_bottom_nav_indicator)
                                                         )
                         )

        // Tab 3: Notes
        NavigationBarItem(
                selected = false,
                onClick = onNotesClick,
                icon = {
                    Icon(
                            painter = painterResource(id = R.drawable.ic_nav_notes),
                            contentDescription = "Notas",
                            modifier = Modifier.size(24.dp)
                        )
                },
                label = {
                    Text(
                            text = "Notas",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                },
                colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_inactive
                                                           ),
                        unselectedTextColor = colorResource(
                                id = R.color.ballet_bottom_nav_item_inactive
                                                           )
                                                         )
                         )
    }
}
