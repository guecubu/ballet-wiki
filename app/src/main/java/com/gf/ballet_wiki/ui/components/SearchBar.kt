package com.gf.ballet_wiki.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.ui.theme.PlusJakartaSansFontFamily

/**
 * Reusable Search Bar Component (Pill Style, 42dp height)
 */
@Composable
fun SearchBar(
        searchQuery: String,
        onQueryChange: (String) -> Unit,
        modifier: Modifier = Modifier,
        placeholderText: String = "Buscar por título o compositor…"
             ) {
    Surface(
            modifier = modifier
                    .fillMaxWidth()
                    .height(42.dp),
            shape = CircleShape,
            color = colorResource(id = R.color.ballet_search_bg),
            border = BorderStroke(1.dp, colorResource(id = R.color.ballet_search_stroke))
           ) {
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
           ) {
            Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = "Buscar",
                    tint = colorResource(id = R.color.ballet_search_icon_tint),
                    modifier = Modifier.size(20.dp)
                )

            Spacer(modifier = Modifier.width(12.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                            text = placeholderText,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            color = colorResource(id = R.color.ballet_text_medium_emphasis)
                        )
                }
                BasicTextField(
                        value = searchQuery,
                        onValueChange = onQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                color = colorResource(id = R.color.ballet_text_high_emphasis)
                                                                            ),
                        cursorBrush = SolidColor(colorResource(id = R.color.ballet_gold_primary)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                              )
            }

            if (searchQuery.isNotEmpty()) {
                IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(24.dp)
                          ) {
                    Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Limpiar",
                            tint = colorResource(id = R.color.ballet_text_medium_emphasis),
                            modifier = Modifier.size(16.dp)
                        )
                }
            }
        }
    }
}
