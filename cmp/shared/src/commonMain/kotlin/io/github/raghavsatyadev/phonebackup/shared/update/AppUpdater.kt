package io.github.raghavsatyadev.phonebackup.shared.update

/** The self-updater of builds distributed outside a store. Only the Android app offers one. */
interface AppUpdater {
  /** False where the app is updated by something else (the Play Store, the desktop installer). */
  val available: Boolean

  /** Looks for a newer release now and shows the answer. */
  fun checkNow()
}

/** No self-update. */
object NoAppUpdater : AppUpdater {
  override val available = false

  override fun checkNow() {}
}
