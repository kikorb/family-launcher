package com.familyboard.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.familyboard.phone.ui.FamilyBoardRoot
import com.familyboard.phone.ui.theme.FamilyBoardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FamilyBoardTheme {
                FamilyBoardRoot()
            }
        }
    }
}