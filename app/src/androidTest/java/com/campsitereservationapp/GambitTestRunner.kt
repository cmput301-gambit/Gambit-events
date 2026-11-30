package com.campsitereservationapp

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

/**
 * The instrumentation runner for the intent tests.
 *
 * **Purpose:** starts the test process with a plain [Application] instead of
 * [CampsiteApp], so running the tests never touches live Firestore.
 *
 * **Design rationale:** `CampsiteApp.onCreate` seeds sample data, creates
 * this device's user and draws due lotteries, all on the real Firestore
 * database. The intent tests build their ViewModels from mock repositories
 * and never need `CampsiteApp`, so swapping it out is the smallest way to
 * keep test runs away from the shared data. Set as `testInstrumentationRunner`
 * in `app/build.gradle.kts`.
 *
 * **Outstanding issues:** none.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; test file written with AI.
 */
class GambitTestRunner : AndroidJUnitRunner() {

    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, Application::class.java.name, context)
}
