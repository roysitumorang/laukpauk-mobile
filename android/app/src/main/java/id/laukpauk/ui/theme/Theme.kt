package id.laukpauk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R

/** The design system's colours, the same as `values/colors_design.xml` (used by the screens still in XML). */
object LaukpaukColors {
    /** For accents only (icons, indicators, tints), never behind white text: the contrast is 2.0:1. */
    val Brand = Color(0xFF66CC99)
    /** Buttons and links; white text on it has 5.9:1. */
    val BrandDark = Color(0xFF18732D)
    val BrandTint = Color(0xFFE3F5EB)
    val Ink = Color(0xFF17262A)
    val InkSecondary = Color(0xFF5B6770)
    val Surface = Color(0xFFFFFFFF)
    /** Grey, behind white cards. */
    val Background = Color(0xFFF3F5F6)
    val Divider = Color(0xFFE3E7EA)
    val Outline = Color(0xFFD5DBDF)
    val Badge = Color(0xFFC62828)
    val Discount = Color(0xFFB3261E)
    val DiscountTint = Color(0xFFFBE7E7)
}

private val Colors = lightColorScheme(
    primary = LaukpaukColors.BrandDark,
    onPrimary = Color.White,
    primaryContainer = LaukpaukColors.BrandTint,
    onPrimaryContainer = LaukpaukColors.Ink,
    secondary = LaukpaukColors.BrandDark,
    onSecondary = Color.White,
    secondaryContainer = LaukpaukColors.BrandTint,
    onSecondaryContainer = LaukpaukColors.Ink,
    tertiary = LaukpaukColors.BrandDark,
    onTertiary = Color.White,
    background = LaukpaukColors.Surface,
    onBackground = LaukpaukColors.Ink,
    surface = LaukpaukColors.Surface,
    onSurface = LaukpaukColors.Ink,
    surfaceVariant = LaukpaukColors.Background,
    onSurfaceVariant = LaukpaukColors.InkSecondary,
    surfaceTint = LaukpaukColors.Surface,
    // dialogs, sheets and menus: white, not Material's tinted greys
    surfaceBright = LaukpaukColors.Surface,
    surfaceContainerLowest = LaukpaukColors.Surface,
    surfaceContainerLow = LaukpaukColors.Surface,
    surfaceContainer = LaukpaukColors.Surface,
    surfaceContainerHigh = LaukpaukColors.Surface,
    surfaceContainerHighest = LaukpaukColors.Background,
    outline = LaukpaukColors.Outline,
    outlineVariant = LaukpaukColors.Divider,
    error = LaukpaukColors.Discount,
    onError = Color.White,
    errorContainer = LaukpaukColors.DiscountTint,
    onErrorContainer = LaukpaukColors.Discount,
)

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

private fun poppins(size: TextUnit, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Poppins, fontWeight = weight, fontSize = size)

/** The text styles of `values/styles_design.xml` under Material's names. */
private val Type = Typography(
    displayLarge = poppins(34.sp, FontWeight.Bold),
    displayMedium = poppins(30.sp, FontWeight.Bold),
    displaySmall = poppins(26.sp, FontWeight.Bold),
    headlineLarge = poppins(24.sp, FontWeight.SemiBold),
    headlineMedium = poppins(22.sp, FontWeight.SemiBold),
    headlineSmall = poppins(18.sp, FontWeight.SemiBold), // dialog titles
    titleLarge = poppins(16.sp, FontWeight.SemiBold),
    titleMedium = poppins(15.sp, FontWeight.SemiBold), // TextAppearance.Laukpauk.Title
    titleSmall = poppins(14.sp, FontWeight.Bold), // TextAppearance.Laukpauk.Price
    bodyLarge = poppins(16.sp), // text fields
    bodyMedium = poppins(13.sp), // TextAppearance.Laukpauk.Body
    bodySmall = poppins(12.sp),
    labelLarge = poppins(14.sp, FontWeight.SemiBold), // buttons
    labelMedium = poppins(12.sp, FontWeight.SemiBold), // TextAppearance.Laukpauk.Link
    labelSmall = poppins(11.sp), // TextAppearance.Laukpauk.Caption
)

private val CornerShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp), // buttons and fields
    large = RoundedCornerShape(12.dp), // cards
)

/** The app's look for Compose screens. Light only, like `AppTheme`. */
@Composable
fun LaukpaukTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, shapes = CornerShapes, content = content)
}
