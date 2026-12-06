package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.FileManagerScreen
import com.example.ui.FileManagerViewModel
import com.example.ui.theme.FolioTheme

class MainActivity : ComponentActivity() {
  private val fileManagerViewModel: FileManagerViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      FolioTheme {
        FileManagerScreen(viewModel = fileManagerViewModel)
      }
    }
  }
}
