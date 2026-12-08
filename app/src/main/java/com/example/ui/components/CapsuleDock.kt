package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MainTab
import com.example.ui.theme.LocalBamperColors

@Composable
fun CapsuleDockBar(
    selectedTab: MainTab,
    isAdminPortal: Boolean,
    isSuperAdmin: Boolean = false,
    onSelectTab: (MainTab) -> Unit,
    onScanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bamperColors = LocalBamperColors.current
    val centerActionDesc = if (isSuperAdmin) {
        "Kelola agenda dan buat kode QR"
    } else {
        stringResource(R.string.cd_scan_qr_button)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(36.dp),
            color = bamperColors.dockContainer.copy(alpha = if (bamperColors.isDark) 0.96f else 0.98f),
            tonalElevation = if (bamperColors.isDark) 10.dp else 2.dp,
            shadowElevation = if (bamperColors.isDark) 14.dp else 10.dp,
            border = BorderStroke(
                1.dp,
                bamperColors.dockBorder.copy(alpha = if (bamperColors.isDark) 0.6f else 0.9f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DockTabItem(
                    tab = MainTab.HOME,
                    label = MainTab.HOME.labelId,
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    isSelected = selectedTab == MainTab.HOME,
                    onClick = { onSelectTab(MainTab.HOME) },
                    modifier = Modifier.weight(1f)
                )

                DockTabItem(
                    tab = MainTab.FINANCE,
                    label = MainTab.FINANCE.labelId,
                    selectedIcon = Icons.Filled.AccountBalanceWallet,
                    unselectedIcon = Icons.Outlined.AccountBalanceWallet,
                    isSelected = selectedTab == MainTab.FINANCE,
                    onClick = { onSelectTab(MainTab.FINANCE) },
                    modifier = Modifier.weight(1f)
                )

                // Prominent Central Action Button (Scan QR for members/pengurus, Agenda & QR Generator for Super Admin)
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .minimumInteractiveComponentSize()
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    bamperColors.dockCenterStart,
                                    bamperColors.dockCenterEnd
                                )
                            )
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = onScanClick
                        )
                        .testTag(MainTab.SCAN.testTag)
                        .semantics {
                            contentDescription = centerActionDesc
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSuperAdmin) Icons.Filled.QrCode2 else Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        tint = bamperColors.dockCenterIconTint,
                        modifier = Modifier.size(28.dp)
                    )
                }

                DockTabItem(
                    tab = MainTab.POLLS,
                    label = MainTab.POLLS.labelId,
                    selectedIcon = Icons.Filled.HowToVote,
                    unselectedIcon = Icons.Outlined.HowToVote,
                    isSelected = selectedTab == MainTab.POLLS,
                    onClick = { onSelectTab(MainTab.POLLS) },
                    modifier = Modifier.weight(1f)
                )

                DockTabItem(
                    tab = MainTab.AGENDA,
                    label = if (isAdminPortal) "Kelola" else MainTab.AGENDA.labelId,
                    selectedIcon = Icons.Filled.EventNote,
                    unselectedIcon = Icons.Outlined.EventNote,
                    isSelected = selectedTab == MainTab.AGENDA,
                    onClick = { onSelectTab(MainTab.AGENDA) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DockTabItem(
    tab: MainTab,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bamperColors = LocalBamperColors.current
    val pillColor by animateColorAsState(
        targetValue = if (isSelected) bamperColors.dockActivePill else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock_pill_color"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) bamperColors.dockActiveContent else bamperColors.dockInactiveContent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock_content_color"
    )
    val pillPadding by animateDpAsState(
        targetValue = if (isSelected) 12.dp else 4.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dock_pill_padding"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = bamperColors.dockActiveContent),
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 4.dp)
            .testTag(tab.testTag)
            .semantics {
                selected = isSelected
                stateDescription = if (isSelected) "Tab aktif" else "Tidak aktif"
                contentDescription = "Menu $label"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(pillColor)
                .padding(horizontal = pillPadding, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isSelected) selectedIcon else unselectedIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                if (isSelected) {
                    Spacer(Modifier.width(2.dp))
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
