package com.examguard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.examguard.app.presentation.home.HomeScreen
import com.examguard.app.presentation.magnetic.MagneticScanScreen
import com.examguard.app.presentation.radar.RadarScreen
import com.examguard.app.presentation.theme.ExamGuardTheme
import dagger.hilt.android.AndroidEntryPoint

object Routes {
    const val HOME = "home"
    const val RADAR = "radar"
    const val MAGNETIC = "magnetic"
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExamGuardTheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = Routes.HOME) {

                    composable(Routes.HOME) {
                        HomeScreen(
                            onOpenRadar = { navController.navigate(Routes.RADAR) },
                            onOpenMagnetic = { navController.navigate(Routes.MAGNETIC) }
                        )
                    }

                    composable(Routes.RADAR) {
                        RadarScreen(onBack = { navController.popBackStack() })
                    }

                    composable(Routes.MAGNETIC) {
                        MagneticScanScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
