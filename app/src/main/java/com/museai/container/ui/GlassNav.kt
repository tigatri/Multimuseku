package com.museai.container.ui

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.museai.container.R

/**
 * Navigasi kaca melayang konsep iOS 27.
 *
 * Blur latar sungguhan: konten di belakang direkam ke [GraphicsLayer]
 * oleh pemanggil, lalu permukaan kaca menggambar potongan layer itu
 * dengan BlurEffect (API 31+). Di bawah API 31, atau bila layer tidak
 * diberikan, tampilannya kapsul tembus pandang biasa. Blur hanya pada
 * permukaan kecil ini, tidak pernah layar penuh, demi performa.
 */
@Composable
internal fun GlassBackdrop(
    backdropLayer: GraphicsLayer?,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var posInRoot by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .onGloballyPositioned { posInRoot = it.positionInRoot() }
            .shadow(14.dp, shape, clip = false)
            .clip(shape)
            .border(BorderStroke(1.dp, MuseColors.GlassBorder), shape)
    ) {
        if (backdropLayer != null && Build.VERSION.SDK_INT >= 31) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(22f, 22f, TileMode.Clamp)
                    }
                    .drawBehind {
                        withTransform({ translate(-posInRoot.x, -posInRoot.y) }) {
                            drawLayer(backdropLayer)
                        }
                    }
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(MuseColors.GlassBg)
        )
        content()
    }
}

private data class GlassNavItem(val tab: HomeTab, val icon: ImageVector, val label: String)

private val phoneNavItems = listOf(
    GlassNavItem(HomeTab.ACCOUNTS, Icons.Rounded.Home, "Akun"),
    GlassNavItem(HomeTab.GROUPS, Icons.Rounded.Groups, "Grup"),
    GlassNavItem(HomeTab.MONITOR, Icons.Rounded.QueryStats, "Monitor")
)

private val drawerNavItems = phoneNavItems + GlassNavItem(
    HomeTab.SETTINGS, Icons.Rounded.Settings, "Pengaturan"
)

/**
 * Kapsul navigasi ponsel. Saat [minimized], menyusut jadi pil ringkas
 * berisi menu aktif; ketuk pil untuk membuka lagi.
 */
@Composable
internal fun GlassCapsuleNav(
    selectedTab: HomeTab,
    totalUnread: Int,
    minimized: Boolean,
    reducedMotion: Boolean,
    backdropLayer: GraphicsLayer?,
    onTabSelected: (HomeTab) -> Unit,
    onAddClick: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animMs = if (reducedMotion) 0 else 260
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassBackdrop(
            backdropLayer = backdropLayer,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.animateContentSize(tween(animMs))
        ) {
            if (minimized) {
                val current = drawerNavItems.firstOrNull { it.tab == selectedTab }
                    ?: phoneNavItems.first()
                Row(
                    modifier = Modifier
                        .clickable(onClick = onExpand)
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = current.icon,
                        contentDescription = "Buka navigasi",
                        tint = MuseColors.AccentText,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = current.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary
                    )
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    phoneNavItems.forEach { item ->
                        val selected = item.tab == selectedTab
                        val badge = if (item.tab == HomeTab.ACCOUNTS) totalUnread else 0
                        Surface(
                            onClick = { onTabSelected(item.tab) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MuseColors.GlassSelectedBg else Color.Transparent,
                            modifier = Modifier.semantics { this.selected = selected }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (selected) {
                                            MuseColors.GlassSelectedInk
                                        } else {
                                            MuseColors.TextSecondary
                                        },
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (badge > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MuseColors.StatusDanger)
                                        )
                                    }
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MuseColors.GlassSelectedInk
                                    } else {
                                        MuseColors.TextSecondary
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        onClick = onAddClick,
                        shape = CircleShape,
                        color = MuseColors.AccentSoft
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Tambah Akun",
                                tint = MuseColors.AccentText,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Tombol Pengaturan lingkaran kaca di pojok atas layar ponsel. */
@Composable
internal fun GlassSettingsButton(
    hasUpdateAvailable: Boolean,
    backdropLayer: GraphicsLayer?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassBackdrop(
        backdropLayer = backdropLayer,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Pengaturan",
                tint = MuseColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
            if (hasUpdateAvailable) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MuseColors.StatusDanger)
                )
            }
        }
    }
}

/**
 * Drawer kaca melayang tablet. [collapsed] = rel ikon saja.
 * Tombol chevron menyembunyikan/membuka drawer.
 */
@Composable
internal fun TabletGlassDrawer(
    selectedTab: HomeTab,
    totalUnread: Int,
    hasUpdateAvailable: Boolean,
    accountCount: Int,
    activeCount: Int,
    collapsed: Boolean,
    reducedMotion: Boolean,
    searchQuery: String,
    backdropLayer: GraphicsLayer?,
    onSearchQueryChange: (String) -> Unit,
    onTabSelected: (HomeTab) -> Unit,
    onAddClick: () -> Unit,
    onToggleCollapsed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animMs = if (reducedMotion) 0 else 280
    val drawerWidth by animateDpAsState(
        targetValue = if (collapsed) 84.dp else 232.dp,
        animationSpec = tween(animMs),
        label = "drawer_width"
    )
    Box(
        modifier = modifier
            .padding(start = 16.dp, top = 16.dp, bottom = 16.dp)
            .fillMaxHeight()
    ) {
        GlassBackdrop(
            backdropLayer = backdropLayer,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .width(drawerWidth)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 18.dp),
                horizontalAlignment = if (collapsed) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_lulumuse),
                        contentDescription = "Logo Lulumuse",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(10.dp))
                    )
                    if (!collapsed) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lulumuse",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MuseColors.TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "Multi-akun Muse",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleCollapsed,
                        shape = CircleShape,
                        color = MuseColors.AccentSoft
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (collapsed) {
                                    Icons.Rounded.ChevronRight
                                } else {
                                    Icons.Rounded.ChevronLeft
                                },
                                contentDescription = if (collapsed) {
                                    "Buka drawer"
                                } else {
                                    "Sembunyikan drawer"
                                },
                                tint = MuseColors.AccentText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                if (!collapsed) {
                    // Pencarian akun, terhubung ke daftar akun.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MuseColors.AccentSoft)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MuseColors.TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari akun",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MuseColors.TextMuted
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MuseColors.TextPrimary,
                                    fontSize = 14.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                drawerNavItems.forEach { item ->
                    val selected = item.tab == selectedTab
                    val badge = when (item.tab) {
                        HomeTab.ACCOUNTS -> totalUnread
                        HomeTab.SETTINGS -> if (hasUpdateAvailable) 1 else 0
                        else -> 0
                    }
                    if (collapsed) {
                        Surface(
                            onClick = { onTabSelected(item.tab) },
                            shape = CircleShape,
                            color = if (selected) MuseColors.GlassSelectedBg else Color.Transparent,
                            modifier = Modifier.semantics { this.selected = selected }
                        ) {
                            Box(
                                modifier = Modifier.size(46.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) {
                                        MuseColors.GlassSelectedInk
                                    } else {
                                        MuseColors.TextSecondary
                                    },
                                    modifier = Modifier.size(21.dp)
                                )
                                if (badge > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MuseColors.StatusDanger)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = { onTabSelected(item.tab) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MuseColors.GlassSelectedBg else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { this.selected = selected }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) {
                                        MuseColors.GlassSelectedInk
                                    } else {
                                        MuseColors.TextSecondary
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        }
                                    ),
                                    color = if (selected) {
                                        MuseColors.GlassSelectedInk
                                    } else {
                                        MuseColors.TextPrimary
                                    },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                if (badge > 0) {
                                    Surface(shape = CircleShape, color = MuseColors.StatusDanger) {
                                        Text(
                                            text = badge.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MuseColors.InkOnDanger,
                                            modifier = Modifier.padding(
                                                horizontal = 7.dp,
                                                vertical = 2.dp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                if (collapsed) {
                    Surface(
                        onClick = onAddClick,
                        shape = CircleShape,
                        color = MuseColors.AccentSoft
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Tambah Akun",
                                tint = MuseColors.AccentText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(999.dp),
                        color = MuseColors.Accent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MuseColors.InkOnAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tambah Akun",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MuseColors.InkOnAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "$accountCount sesi \u00B7 $activeCount aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextMuted
                    )
                }
            }
        }
    }
}
