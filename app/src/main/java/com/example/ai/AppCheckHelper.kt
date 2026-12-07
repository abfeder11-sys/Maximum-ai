package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

enum class AppCheckProviderStatus(val labelHe: String) {
    DEBUG_TOKEN("App Check במצב פיתוח (Debug Provider)"),
    PLAY_INTEGRITY("Play Integrity מופעל"),
    RECAPTCHA("reCAPTCHA Enterprise מופעל"),
    NOT_CONFIGURED("Firebase טרם אותחל")
}

object AppCheckStatusHolder {
    @Volatile
    var status: AppCheckProviderStatus = AppCheckProviderStatus.NOT_CONFIGURED
        private set

    @Volatile
    var lastError: String? = null
        private set

    fun update(newStatus: AppCheckProviderStatus, error: String? = null) {
        status = newStatus
        lastError = error
    }
}

fun isFirebaseConfigured(context: Context): Boolean {
    return runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            val reason = "FIREBASE_NOT_INITIALIZED: קובץ google-services.json לא נכלל ב-APK או אינו תקין."
            AppCheckStatusHolder.update(AppCheckProviderStatus.NOT_CONFIGURED, reason)
            Log.w(TAG, "FirebaseApp could not be initialized (google-services.json may be missing).")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory reads it
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra; using SDK-generated debug token if enforced.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            AppCheckStatusHolder.update(AppCheckProviderStatus.DEBUG_TOKEN, null)
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            val recaptchaKey = if (resId != 0) context.getString(resId) else ""
            if (recaptchaKey.isNotBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(recaptchaKey)
                )
                AppCheckStatusHolder.update(AppCheckProviderStatus.RECAPTCHA, null)
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance()
                )
                AppCheckStatusHolder.update(AppCheckProviderStatus.PLAY_INTEGRITY, null)
                Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed.")
            }
        }
    } catch (e: Exception) {
        val reason = "${e::class.simpleName}: ${e.localizedMessage ?: "App Check init error"}"
        AppCheckStatusHolder.update(AppCheckProviderStatus.NOT_CONFIGURED, reason)
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
