package com.gf.ballet_wiki.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.ui.theme.PlusJakartaSansFontFamily

/**
 * Reusable Horizontal Filter Chip Row Component
 */
@Composable
fun FilterChipRow(
        availableStyles: Set<String>,
        selectedStyles: Set<String>,
        onStyleToggle: (String) -> Unit,
        onClearStyles: () -> Unit,
        modifier: Modifier = Modifier
                 ) {
    if (availableStyles.isNotEmpty()) {
        Row(
                modifier = modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
           ) {
            val isAllSelected = selectedStyles.isEmpty()
            FilterChip(
                    selected = isAllSelected,
                    onClick = onClearStyles,
                    label = {
                        Text(
                                text = "Todos",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                    },
                    leadingIcon = null,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                            1.dp,
                            if (isAllSelected) colorResource(
                                    id = R.color.ballet_chip_stroke_active
                                                            )
                            else colorResource(id = R.color.ballet_chip_stroke_inactive)
                                         ),
                    colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colorResource(
                                    id = R.color.ballet_chip_bg_active
                                                                  ),
                            selectedLabelColor = colorResource(
                                    id = R.color.ballet_chip_text_active
                                                              ),
                            containerColor = colorResource(id = R.color.ballet_chip_bg_inactive),
                            labelColor = colorResource(id = R.color.ballet_chip_text_inactive)
                                                                )
                      )

            Spacer(modifier = Modifier.width(8.dp))

            availableStyles.sorted().forEach { style ->
                val isSelected = selectedStyles.contains(style)
                FilterChip(
                        selected = isSelected,
                        onClick = { onStyleToggle(style) },
                        label = {
                            Text(
                                    text = style,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                        },
                        leadingIcon = null,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                                1.dp,
                                if (isSelected) colorResource(
                                        id = R.color.ballet_chip_stroke_active
                                                             )
                                else colorResource(id = R.color.ballet_chip_stroke_inactive)
                                             ),
                        colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorResource(
                                        id = R.color.ballet_chip_bg_active
                                                                      ),
                                selectedLabelColor = colorResource(
                                        id = R.color.ballet_chip_text_active
                                                                  ),
                                containerColor = colorResource(
                                        id = R.color.ballet_chip_bg_inactive
                                                              ),
                                labelColor = colorResource(id = R.color.ballet_chip_text_inactive)
                                                                    ),
                        modifier = Modifier.padding(end = 6.dp)
                          )
            }
        }
    }
}
