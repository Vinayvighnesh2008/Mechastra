package com.mechastra.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.mechastra.app.navigation.MechastraNavGraph
import com.mechastra.app.theme.MECHASTRATheme
import com.mechastra.app.util.Constants
import com.mechastra.app.util.TokenManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Constants.initFromPrefs(this)
        TokenManager.init(this)
        setContent {
            MECHASTRATheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    MechastraNavGraph(navController = navController)
                }
            }
        }
    }
}
