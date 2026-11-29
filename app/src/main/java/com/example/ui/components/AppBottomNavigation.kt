package com.example.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

enum class NavTab(val title: String, val icon: ImageVector) {
    DICTIONARY("Словарь", Icons.Default.MenuBook),
    FLASHCARDS("Карточки", Icons.Default.Style),
    QUIZ("Викторина", Icons.Default.Quiz),
    SETTINGS("Настройки", Icons.Default.Settings)
}

@Composable
fun AppBottomNavigation(
    selectedTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier.windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 8.dp
    ) {
        NavTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = (selectedTab == tab),
                onClick = { onTabSelected(tab) },
                icon = { Icon(imageVector = tab.icon, contentDescription = tab.title) },
                label = { Text(text = tab.title) },
                modifier = Modifier.testTag("nav_tab_${tab.name}")
            )
        }
    }
}
