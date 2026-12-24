package id.laukpauk.data.repository

/** What the splash screen needs from the stored flags: first run, pending OTP confirmation. */
class StartupRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    /** Where the splash screen goes: intro on the first run, the OTP screen while registration is unconfirmed. */
    fun decideDestination(): Int = when {
        !prefs.getBool("isAppStarted", false) -> GO_INTRO
        session.isRegistrationOtpPassed -> GO_HOME
        prefs.getBool("otpHasSent", false) && !prefs.getBool("otpHasConfirmed", false) -> GO_REGISTRATION_OTP
        else -> GO_HOME
    }

    /** The intro's "Belanja Sekarang". */
    fun markAppStarted() {
        prefs.setBool("isAppStarted", true)
    }

    companion object {
        const val GO_INTRO = 0
        const val GO_HOME = 1
        const val GO_REGISTRATION_OTP = 2
    }
}
