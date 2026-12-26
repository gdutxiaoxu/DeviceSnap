package capture

import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

internal var uiLocale: Locale = Locale.getDefault()

internal fun tr(key: String, vararg args: Any?): String {
    val locale = if (uiLocale.language == "zh") Locale.SIMPLIFIED_CHINESE else Locale.ROOT
    val pattern = ResourceBundle.getBundle("messages.DeviceSnapBundle", locale, Options::class.java.classLoader).getString(key)
    return if (args.isEmpty()) pattern else MessageFormat(pattern, locale).format(args)
}
