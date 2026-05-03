package com.hiringintelligence.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class annotated with @HiltAndroidApp to trigger
 * Hilt's code generation for dependency injection.
 */
@HiltAndroidApp
class HiringApp : Application()
