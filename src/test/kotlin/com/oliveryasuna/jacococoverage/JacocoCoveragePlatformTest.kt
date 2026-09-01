package com.oliveryasuna.jacococoverage

import com.intellij.notification.NotificationGroupManager
import com.intellij.openapi.options.Configurable
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.oliveryasuna.jacococoverage.coverage.ExternalJacocoSuiteFactory
import com.oliveryasuna.jacococoverage.coverage.JacocoCoverageReloader
import com.oliveryasuna.jacococoverage.notification.JacocoCoverageNotifier
import com.oliveryasuna.jacococoverage.settings.JacocoWatchConfigurable
import com.oliveryasuna.jacococoverage.settings.JacocoWatchSettings
import com.oliveryasuna.jacococoverage.settings.JacocoWatchState
import com.oliveryasuna.jacococoverage.watch.JacocoExecWatcher

/**
 * The assumptions that only a running IDE can confirm.
 *
 * The unit tests deliberately avoid the platform, which makes them fast but leaves the integration untested.
 * These checks cover the handful of places where being wrong would mean the plugin silently does nothing:
 * a runner id that no longer resolves, a notification group that does not match `plugin.xml`, or a service
 * that cannot be instantiated.
 */
class JacocoCoveragePlatformTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()

        // BasePlatformTestCase reuses one light project for every test in the class, so project level service
        // state survives between them. Reset it, or whichever test runs after testWatcherDoesNotStartWhenDisabled
        // inherits a disabled watcher.
        JacocoWatchSettings.getInstance(project).loadState(JacocoWatchState())
    }

    fun testTheFactoryResolvesTheJacocoRunner() {
        // Goes through the factory rather than the platform directly, so this covers the lookup the plugin
        // actually performs. The identity assertions catch the runner being swapped for a different one.
        val runner = ExternalJacocoSuiteFactory(project).runner()

        assertNotNull("The bundled Coverage plugin should register the JaCoCo runner", runner)
        assertEquals(ExternalJacocoSuiteFactory.JACOCO_RUNNER_ID, runner!!.id)
        assertEquals("exec", runner.dataFileExtension)
    }

    fun testNotificationGroupMatchesThePluginDescriptor() {
        val group = NotificationGroupManager.getInstance()
            .getNotificationGroup(JacocoCoverageNotifier.GROUP_ID)

        assertNotNull("Notification group '${JacocoCoverageNotifier.GROUP_ID}' should be declared", group)
    }

    fun testServicesCanBeInstantiated() {
        assertNotNull(JacocoWatchSettings.getInstance(project))
        assertNotNull(JacocoCoverageReloader.getInstance(project))
        assertNotNull(JacocoCoverageNotifier.getInstance(project))
        assertNotNull(JacocoExecWatcher.getInstance(project))
    }

    fun testSettingsDefaultsAndRoundTrip() {
        val settings = JacocoWatchSettings.getInstance(project)

        assertTrue(settings.enabled)
        assertEquals(listOf(JacocoWatchState.DEFAULT_PATTERN), settings.patterns)

        settings.patterns = listOf(" build/jacoco/*.exec ", "", "  ")
        assertEquals(listOf("build/jacoco/*.exec"), settings.patterns)

        // Out of range values are clamped rather than trusted, including on the way back out.
        settings.pollIntervalSeconds = -5
        assertEquals(JacocoWatchState.MIN_POLL_INTERVAL_SECONDS, settings.pollIntervalSeconds)

        settings.debounceMillis = Int.MAX_VALUE
        assertEquals(JacocoWatchState.MAX_DEBOUNCE_MILLIS, settings.debounceMillis)
    }

    fun testReloadPolicyIsDerivedFromSettings() {
        val settings = JacocoWatchSettings.getInstance(project)
        settings.debounceMillis = 250
        settings.pollIntervalSeconds = 7

        val policy = settings.toReloadPolicy()

        assertEquals(250L, policy.debounceMillis)
        assertEquals(7_000L, policy.pollIntervalMillis)
    }

    fun testWatcherStartsAndStopsCleanly() {
        val watcher = JacocoExecWatcher.getInstance(project)

        watcher.start()
        assertTrue("Watching is enabled by default, so a session should exist", watcher.isRunning)

        watcher.stop()
        assertFalse(watcher.isRunning)
    }

    fun testWatcherDoesNotStartWhenDisabled() {
        JacocoWatchSettings.getInstance(project).enabled = false

        val watcher = JacocoExecWatcher.getInstance(project)
        watcher.start()

        assertFalse(watcher.isRunning)
    }

    fun testSettingsPanelBuilds() {
        val configurable: Configurable = JacocoWatchConfigurable(project)
        try {
            assertNotNull(configurable.createComponent())
            assertFalse("A freshly built panel should match the stored settings", configurable.isModified)
        } finally {
            configurable.disposeUIResources()
        }
    }

    override fun tearDown() {
        try {
            JacocoExecWatcher.getInstance(project).stop()
        } finally {
            super.tearDown()
        }
    }
}
