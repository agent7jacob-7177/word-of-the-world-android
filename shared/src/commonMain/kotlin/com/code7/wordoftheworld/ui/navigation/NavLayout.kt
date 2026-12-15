package com.code7.wordoftheworld.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.app_name
import com.code7.wordoftheworld.ui.res.stringResource
import org.jetbrains.compose.resources.StringResource

/** Top-level navigation chrome adapted to the current window dimensions. */
enum class NavLayout {
    BottomBar,
    Rail,
    Sidebar,
}

private object NavLayoutThresholds {
    const val SIDEBAR_MIN_WIDTH_DP = 1100f
    const val RAIL_MIN_WIDTH_DP = 600f
    const val EXPANDED_MIN_HEIGHT_DP = 480f
}

/** Chooses the navigation shell layout for a window of [widthDp] by [heightDp]. */
fun navLayoutFor(
    widthDp: Float,
    heightDp: Float,
): NavLayout =
    when {
        widthDp >= NavLayoutThresholds.SIDEBAR_MIN_WIDTH_DP &&
            heightDp >= NavLayoutThresholds.EXPANDED_MIN_HEIGHT_DP -> NavLayout.Sidebar

        widthDp >= NavLayoutThresholds.RAIL_MIN_WIDTH_DP &&
            heightDp >= NavLayoutThresholds.EXPANDED_MIN_HEIGHT_DP -> NavLayout.Rail

        else -> NavLayout.BottomBar
    }

/** Current navigation shell layout for the window, provided by [WotwNavHost]. */
val LocalNavLayout = staticCompositionLocalOf { NavLayout.BottomBar }

internal data class NavItem(
    val route: Any,
    val label: StringResource,
    val icon: ImageVector,
    val index: Int,
)

private object BottomBarStyle {
    /** Tab labels stop growing here, so "Explore" and "Settings" stay on one line on a 320dp phone. */
    const val MAX_LABEL_FONT_SCALE = 1.3f
}

private object NavChromeStyle {
    val sidebarWidth = 260.dp
    val sidebarHorizontalPadding = 16.dp
    val sidebarVerticalPadding = 24.dp
    val sidebarHeaderStartPadding = 12.dp
    val sidebarHeaderBottomPadding = 12.dp
    val sidebarItemSpacing = 4.dp
    val sidebarItemCorner = 12.dp
    val railTopSpacer = 8.dp
}

/** Test ids of the tabs, in bar order. */
internal val TabTags = listOf("tab-today", "tab-explore", "tab-passport", "tab-settings")

@Composable
internal fun BottomBar(
    items: List<NavItem>,
    selectedItem: Int,
    onSelect: (Int, NavItem) -> Unit,
) {
    val labelStyle = MaterialTheme.typography.labelMedium
    val scale = (BottomBarStyle.MAX_LABEL_FONT_SCALE / LocalDensity.current.fontScale).coerceAtMost(1f)
    val cappedStyle =
        labelStyle.copy(
            fontSize = labelStyle.fontSize * scale,
            lineHeight = labelStyle.lineHeight * scale,
        )
    NavigationBar {
        items.forEachIndexed { index, item ->
            NavigationBarItem(
                icon = { Icon(item.icon, stringResource(item.label)) },
                label = { Text(stringResource(item.label), style = cappedStyle, maxLines = 1) },
                selected = selectedItem == index,
                onClick = { onSelect(index, item) },
                modifier = Modifier.testTag(TabTags[item.index]),
            )
        }
    }
}

@Composable
internal fun AppNavigationRail(
    items: List<NavItem>,
    selectedItem: Int,
    onSelect: (Int, NavItem) -> Unit,
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Spacer(Modifier.height(NavChromeStyle.railTopSpacer))
            items.forEachIndexed { index, item ->
                NavigationRailItem(
                    selected = selectedItem == index,
                    onClick = { onSelect(index, item) },
                    icon = { Icon(item.icon, stringResource(item.label)) },
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    modifier = Modifier.testTag(TabTags[item.index]),
                )
            }
        }
        VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
internal fun NavigationSidebar(
    items: List<NavItem>,
    selectedItem: Int,
    onSelect: (Int, NavItem) -> Unit,
) {
    val sideInsets = WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
    Row(modifier = Modifier.fillMaxHeight()) {
        Surface(
            modifier = Modifier.width(NavChromeStyle.sidebarWidth).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(sideInsets)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = NavChromeStyle.sidebarHorizontalPadding,
                            vertical = NavChromeStyle.sidebarVerticalPadding,
                        ),
                verticalArrangement = Arrangement.spacedBy(NavChromeStyle.sidebarItemSpacing),
            ) {
                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier.padding(
                            start = NavChromeStyle.sidebarHeaderStartPadding,
                            bottom = NavChromeStyle.sidebarHeaderBottomPadding,
                        ),
                )
                items.forEachIndexed { index, item ->
                    SidebarNavItem(item = item, selected = selectedItem == index) {
                        onSelect(index, item)
                    }
                }
            }
        }
        VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
private fun SidebarNavItem(
    item: NavItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(item.icon, contentDescription = null) },
        label = {
            Text(
                text = stringResource(item.label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        },
        shape = RoundedCornerShape(NavChromeStyle.sidebarItemCorner),
        colors =
            NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedContainerColor = Color.Transparent,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        modifier = Modifier.testTag(TabTags[item.index]),
    )
}
