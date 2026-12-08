package com.example.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

// Named in PascalCase to match the UIKit factory convention the Swift entry point calls.
@Suppress("FunctionNaming")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
