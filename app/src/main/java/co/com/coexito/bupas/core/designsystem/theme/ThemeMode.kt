package co.com.coexito.bupas.core.designsystem.theme

import androidx.annotation.StringRes
import co.com.coexito.bupas.R

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}
