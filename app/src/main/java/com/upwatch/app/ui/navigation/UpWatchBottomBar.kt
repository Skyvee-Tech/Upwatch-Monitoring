package com.upwatch.app.ui.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/** Bottom bar 3 tab; stateless biar gampang di-preview dan dites. */
@Composable
fun UpWatchBottomBar(
    currentRoute: String?,
    onNavigate: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentRoute == destination.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        // Label di bawah ikon sudah kebaca TalkBack, jadi ikon nggak perlu deskripsi dobel.
                        contentDescription = null,
                    )
                },
                label = { Text(text = stringResource(destination.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.upWatchColors.accent,
                    selectedTextColor = MaterialTheme.upWatchColors.accent,
                    indicatorColor = MaterialTheme.upWatchColors.accent.copy(alpha = 0.14f),
                    unselectedIconColor = MaterialTheme.upWatchColors.onSurfaceMuted,
                    unselectedTextColor = MaterialTheme.upWatchColors.onSurfaceMuted,
                ),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun UpWatchBottomBarPreview() {
    UpWatchTheme {
        UpWatchBottomBar(
            currentRoute = TopLevelDestination.DASHBOARD.route,
            onNavigate = {},
        )
    }
}
