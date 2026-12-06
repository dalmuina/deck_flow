package com.dalmuina.deckflow.leak

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import leakcanary.LeakCanary
import shark.AndroidReferenceMatchers
import shark.IgnoredReferenceMatcher
import shark.ReferencePattern

/**
 * Debug-only hook that adjusts the LeakCanary config at process start, so `main`
 * (and therefore release) never references LeakCanary. Declared in
 * `src/debug/AndroidManifest.xml`.
 *
 * Why this exception exists: some manufacturer Android forks keep the first
 * context that touches resources in the static `ResourcesImpl.mAppContext`. When
 * that context belongs to WorkManager's `SystemJobService`, the service is kept
 * alive after `onDestroy` (GC root -> ResourcesImpl.mAppContext ->
 * ContextImpl.mOuterContext -> SystemJobService). LeakCanary already flags it as a
 * library leak: it is a vendor bug, not something this app can fix.
 *
 * The field is not specific to WorkManager: it keeps whichever service context
 * last went through it. On a Xiaomi device (SDK 36) it was seen holding
 * SystemJobService, Firebase's JobInfoSchedulerService and our own
 * TimerForegroundService. It holds one context at a time, so it retains at most
 * one object.
 *
 * Expected side effect: ServiceWatcher still sees that service retained after
 * onDestroy, so the "retained objects" notification and heap dump still happen,
 * but the analysis ends with "Found 0 paths" and reports nothing. That is this
 * rule working as intended, not a missing report. An object that is also reachable
 * through any other path is still reported. Do not silence the notification by
 * excluding service classes from the watcher: that would hide real leaks of our
 * own services.
 *
 * Scope: this ignores exactly one static field, on top of the default matchers.
 * Do not widen it (no class, package or type-wide ignores) and do not add other
 * cases here: every other path through ContextImpl, any Service or androidx.work
 * must keep being reported.
 */
class LeakCanaryConfigProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        LeakCanary.config =
            LeakCanary.config.copy(
                referenceMatchers =
                    AndroidReferenceMatchers.appDefaults +
                        IgnoredReferenceMatcher(
                            pattern =
                                ReferencePattern.StaticFieldPattern(
                                    className = "android.content.res.ResourcesImpl",
                                    fieldName = "mAppContext",
                                ),
                        ),
            )
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
