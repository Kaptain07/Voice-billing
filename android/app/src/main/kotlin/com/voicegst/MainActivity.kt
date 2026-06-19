package com.voicegst

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.voicegst.feature.voicebilling.VoiceBillingScreen
import dagger.hilt.android.AndroidEntryPoint

/** Single-activity + Compose Navigation host (implementguide.md §3). */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    val nav = rememberNavController()
                    NavHost(navController = nav, startDestination = "billing") {
                        composable("billing") { VoiceBillingScreen() }
                        // composable("inventory") { ... }
                        // composable("invoice/{uuid}") { ... }
                    }
                }
            }
        }
    }
}
