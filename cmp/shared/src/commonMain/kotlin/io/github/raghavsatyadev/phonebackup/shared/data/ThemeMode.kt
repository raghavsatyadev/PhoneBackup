package io.github.raghavsatyadev.phonebackup.shared.data

/** Light, dark, or whatever the phone or PC uses. */
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK;

  /** Whether this mode shows dark colours, given the system's own setting. */
  fun isDark(systemDark: Boolean) =
    when (this) {
      SYSTEM -> systemDark
      LIGHT -> false
      DARK -> true
    }
}
