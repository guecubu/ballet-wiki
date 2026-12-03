package com.gf.ballet_wiki.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import coil.Coil
import com.gf.ballet_wiki.navigation.EnPointeNavGraph
import com.gf.ballet_wiki.ui.theme.EnPointeTheme
import com.gf.ballet_wiki.utils.CoilImageLoader

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Configure custom Coil ImageLoader globally (safe against multiple calls on recreation)
        try {
            Coil.setImageLoader(CoilImageLoader.get(this))
        }
        catch (_: Exception) {
            // ImageLoader already set
        }

        setContent {
            EnPointeTheme {
                EnPointeNavGraph()
            }
        }
    }
}
