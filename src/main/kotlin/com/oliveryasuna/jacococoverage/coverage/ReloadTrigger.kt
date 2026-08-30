package com.oliveryasuna.jacococoverage.coverage

/**
 * What caused a reload attempt.
 *
 * Mostly this decides how loud the plugin is allowed to be. A reload the user explicitly asked for always
 * reports back, including when the answer is "nothing matched"; an automatic one stays quiet unless it has
 * something to say.
 */
enum class ReloadTrigger(val userInitiated: Boolean) {

    /** The project was opened, or watching was just switched on. */
    STARTUP(false),

    /** The virtual file system reported a change under a watched root. */
    FILE_SYSTEM(false),

    /** The poll loop noticed the files no longer match the last reload. */
    POLL(false),

    /** Someone invoked the reload action. */
    MANUAL(true),
}
