package com.movieshelf.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.movieshelf.app.ui.navigation.MovieShelfApp
import com.movieshelf.app.ui.theme.MovieShelfTheme
import com.movieshelf.app.ui.theme.MsBg

/** Host UI — logika w ViewModelach + Room / Firebase */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Od tego miejsca cały wygląd rysuje Jetpack Compose
        setContent {
            MovieShelfTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MsBg
                ) {
                    // Główny widok: sam wybiera, który ekran pokazać
                    MovieShelfApp()
                }
            }
        }
    }
}
