package com.oliveryasuna.jacococoverage

import com.intellij.DynamicBundle
import org.jetbrains.annotations.Nls
import org.jetbrains.annotations.PropertyKey

private const val BUNDLE = "messages.JacocoCoverageBundle"

/**
 * Message bundle for user visible strings of the JaCoCo coverage auto-reload plugin.
 */
object JacocoCoverageBundle : DynamicBundle(BUNDLE) {

    @Nls
    fun message(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any): String =
        getMessage(key, *params)
}
