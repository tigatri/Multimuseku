package com.museai.container.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * Warm Coral-Orange Editorial palette inspired by the user's visual reference:
 * Alabaster canvas (#F6F5F1), pure white rounded cards (#FFFFFF),
 * vibrant tangerine-orange hero & primary accent (#EC6619),
 * and deep obsidian bottom navigation bar (#111113).
 */
/** Pilihan mode tampilan: mengikuti sistem, selalu terang, atau selalu gelap. */
enum class ThemeMode(val prefValue: String, val label: String) {
    SYSTEM("system", "Sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromPref(value: String?): ThemeMode =
            entries.firstOrNull { it.prefValue == value } ?: SYSTEM
    }
}

object MuseColors {
    /**
     * Diatur oleh [MuseVaultTheme]. Karena backed by snapshot state, semua
     * pembacaan token warna di bawah ikut ter-recompose saat mode berubah,
     * sehingga ratusan pemakaian MuseColors.* lama otomatis beradaptasi.
     */
    var isDark by mutableStateOf(false)
        internal set

    private fun pick(light: Color, dark: Color): Color = if (isDark) dark else light

    // Surfaces
    val CanvasBg: Color get() = pick(Color(0xFFF7F8FA), Color(0xFF101216))
    val SurfaceWhite: Color get() = pick(Color(0xFFFFFFFF), Color(0xFF171A1F))
    val SurfaceSoft: Color get() = pick(Color(0xFFF0F2F5), Color(0xFF1F232A))
    val SurfaceMuted: Color get() = pick(Color(0xFFE4E8EE), Color(0xFF2A2F37))

    // Borders
    val BorderSubtle: Color get() = pick(Color(0xFFE3E7ED), Color(0xFF2A2F37))
    val BorderStrong: Color get() = pick(Color(0xFFD2D8E4), Color(0xFF3A404D))

    // Text hierarchy
    val TextPrimary: Color get() = pick(Color(0xFF141519), Color(0xFFF2F4F8))
    val TextSecondary: Color get() = pick(Color(0xFF565C6B), Color(0xFFB4BBC8))
    val TextMuted: Color get() = pick(Color(0xFF6B7282), Color(0xFF8B93A3))

    // Primary Cobalt Accent (aksen tetap sama di kedua mode)
    val Accent = Color(0xFF0B4FD6)
    val AccentSoft: Color get() = pick(Color(0xFFE8EFFC), Color(0xFF16283F))
    val AccentBorder: Color get() = pick(Color(0xFFC2DAFE), Color(0xFF2A4A73))
    val AccentText: Color get() = pick(Color(0xFF0B4FD6), Color(0xFF8FBEFF))
    // ATURAN PASANGAN WARNA (jangan dilanggar lagi):
    // - Latar Accent/StatusDanger/preset avatar (tetap gelap di kedua mode)
    //   -> isi InkOnAccent/InkOnDanger (putih).
    // - Latar InkButtonBg/TextPrimary (berbalik mengikuti mode)
    //   -> isi InkOnInkButton. DILARANG Color.White tetap di atasnya:
    //   di mode gelap latarnya terang sehingga putih tidak terbaca
    //   (terjadi di chip filter v1.5.1 dan tombol Cek Update v1.8.0).
    // - Latar permukaan tema (SurfaceWhite/SurfaceSoft/NavBarBg)
    //   -> isi TextPrimary/TextSecondary/TextMuted/AccentText.
    val InkOnAccent = Color(0xFFFFFFFF)
    val InkOnDanger = Color(0xFFFFFFFF)

    // Tombol/chip "tinta" terbalik: latar gelap di mode terang, latar
    // terang di mode gelap. Warna isinya WAJIB memakai InkOnInkButton,
    // bukan putih tetap (putih di atas latar terang mode gelap tidak terbaca).
    val InkButtonBg: Color get() = pick(Color(0xFF141519), Color(0xFFF2F4F8))
    val InkOnInkButton: Color get() = pick(Color(0xFFFFFFFF), Color(0xFF141519))

    // Bottom nav bar
    val NavBarBg: Color get() = pick(Color(0xFFFFFFFF), Color(0xFF16181D))
    val NavIconActive: Color get() = pick(Color(0xFF0B4FD6), Color(0xFF8FBEFF))
    val NavIconInactive: Color get() = pick(Color(0xFF8C93A4), Color(0xFF7D8592))

    // Kaca melayang (konsep iOS 27): permukaan tembus pandang di atas
    // konten, isi WAJIB TextPrimary/TextSecondary/AccentText agar kontras
    // di kedua mode. Blur latar hanya di kapsul navigasi/drawer kecil.
    val GlassBg: Color get() = pick(Color(0xB8FFFFFF), Color(0xB81E242C))
    val GlassBorder: Color get() = pick(Color(0xE6FFFFFF), Color(0x33FFFFFF))
    val GlassPanel: Color get() = pick(Color(0xD9FFFFFF), Color(0xD91A1F26))
    val GlassSelectedBg: Color get() = Accent
    val GlassSelectedInk: Color get() = InkOnAccent

    // Semantic status tokens
    val StatusLive = Color(0xFF189E68)
    val StatusLiveBg: Color get() = pick(Color(0xFFE6F7F0), Color(0xFF123527))
    val StatusLiveText: Color get() = pick(Color(0xFF0E6E47), Color(0xFF5ED6A5))

    val StatusInfo = Color(0xFF0B4FD6)
    val StatusInfoBg: Color get() = pick(Color(0xFFEAF2FF), Color(0xFF16283F))
    val StatusInfoText: Color get() = pick(Color(0xFF1657B8), Color(0xFF8FBEFF))

    val StatusDanger = Color(0xFFE03E59)
    val StatusDangerBg: Color get() = pick(Color(0xFFFDECEF), Color(0xFF3D1620))
    val StatusDangerText: Color get() = pick(Color(0xFFA31B33), Color(0xFFFF8FA3))

    // Chart capsule accents
    val BarViolet = Color(0xFF0B4FD6)
    val BarBlue = Color(0xFF0B4FD6)
    val BarOlive = Color(0xFF7A8699)
    val BarOchre = Color(0xFFB6BECB)
    val BarOrange = Color(0xFF0B4FD6)

    // Dark WebView workspace overlay tokens (selalu gelap di kedua mode)
    val ObsidianBg = Color(0xFF0B0D0F)
    val SurfaceGlass = Color(0xF0141619)
    val SurfaceElevated = Color(0xFF1C1F24)
    val SurfaceHigh = Color(0xFF242830)
    val WorkspaceBorder = Color(0xFF313742)
    val WorkspaceTextPrimary = Color(0xFFF5F6F8)
    val WorkspaceTextSecondary = Color(0xFFA8B0BC)
    val WorkspaceTextMuted = Color(0xFF7D8592)
}

private val MuseEditorialColorScheme = lightColorScheme(
    primary = MuseColors.Accent,
    onPrimary = Color.White,
    primaryContainer = MuseColors.AccentSoft,
    onPrimaryContainer = MuseColors.AccentText,
    secondary = MuseColors.StatusLive,
    onSecondary = Color.White,
    background = MuseColors.CanvasBg,
    onBackground = MuseColors.TextPrimary,
    surface = MuseColors.SurfaceWhite,
    onSurface = MuseColors.TextPrimary,
    surfaceVariant = MuseColors.SurfaceSoft,
    onSurfaceVariant = MuseColors.TextSecondary,
    outline = MuseColors.BorderSubtle,
    error = MuseColors.StatusDanger,
    onError = Color.White
)

val MuseTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

private val MuseEditorialDarkColorScheme = darkColorScheme(
    primary = MuseColors.Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF16283F),
    onPrimaryContainer = Color(0xFF8FBEFF),
    secondary = MuseColors.StatusLive,
    onSecondary = Color.White,
    background = Color(0xFF0E1013),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF1A1D22),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF22262E),
    onSurfaceVariant = Color(0xFFB4BBC8),
    outline = Color(0xFF2A2F38),
    error = MuseColors.StatusDanger,
    onError = Color.White
)

@Composable
fun MuseVaultTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    // Token MuseColors.* membaca state ini; menulisnya di sini membuat
    // seluruh UI beralih mode seketika tanpa restart.
    MuseColors.isDark = dark
    MaterialTheme(
        colorScheme = if (dark) MuseEditorialDarkColorScheme else MuseEditorialColorScheme,
        typography = MuseTypography,
        content = content
    )
}

@Composable
fun MonitorCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    if (MuseColors.isDark) {
                        listOf(Color(0xFF10141A), Color(0xFF0C0F13))
                    } else {
                        listOf(Color(0xFFF5F8FC), Color(0xFFE7EEF7))
                    }
                )
            ),
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    containerColor: Color = MuseColors.GlassPanel,
    borderColor: Color = MuseColors.GlassBorder,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null || onLongClick != null) {
        Surface(
            modifier = modifier.combinedClickable(
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick
            ),
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    }
}

fun avatarPresetVector(preset: AvatarIconPreset): ImageVector? = when (preset) {
    AvatarIconPreset.INITIALS -> null
    AvatarIconPreset.PERSON -> Icons.Rounded.Person
    AvatarIconPreset.HEADPHONES -> Icons.Rounded.Headphones
    AvatarIconPreset.WORK -> Icons.Rounded.WorkOutline
    AvatarIconPreset.CODE -> Icons.Rounded.Code
    AvatarIconPreset.FACE -> Icons.Rounded.Face
    AvatarIconPreset.BOLT -> Icons.Rounded.Bolt
}

@Composable
fun AccountAvatar(
    account: MuseAccount,
    size: Dp = 46.dp,
    showLiveDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(account.avatarPath) {
        account.avatarPath?.takeIf { File(it).exists() }?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }
    val iconVector = avatarPresetVector(AvatarIconPreset.fromId(account.avatarIconId))

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Avatar ${account.label}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(1.5.dp, account.accentColor.copy(alpha = 0.45f), CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(account.accentColor),
                contentAlignment = Alignment.Center
            ) {
                if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = "Avatar ${account.label}",
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.48f)
                    )
                } else {
                    Text(
                        text = account.initials,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.value * 0.33f).sp
                        ),
                        color = Color.White
                    )
                }
            }
        }

        if (showLiveDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(MuseColors.SurfaceWhite)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(MuseColors.StatusLive)
            )
        }
    }
}
