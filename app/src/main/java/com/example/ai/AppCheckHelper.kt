package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume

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

data class FirebaseConfigDiagnostics(
    val packageName: String,
    val projectId: String?,
    val googleAppId: String?,
    val hasGoogleAppId: Boolean,
    val hasGoogleApiKey: Boolean,
    val hasProjectId: Boolean,
    val defaultAppInitialized: Boolean,
    val debugTokenSecret: String? = null
)

data class AppCheckProbeResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val debugTokenSecret: String? = null
)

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

    fun reset() {
        status = AppCheckProviderStatus.NOT_CONFIGURED
        lastError = null
    }
}

private val firebaseInitLock = Any()

private fun readStringResource(context: Context, name: String): String? {
    return runCatching {
        val id = context.resources.getIdentifier(name, "string", context.packageName)
        if (id != 0) context.getString(id).takeIf { it.isNotBlank() } else null
    }.getOrNull()
}

fun getDebugAppCheckTokenSecret(context: Context): String? {
    if (!BuildConfig.DEBUG) return null
    val appContext = context.applicationContext ?: context
    return runCatching {
        val app = FirebaseApp.getInstance()
        val prefs = appContext.getSharedPreferences(
            "$DEBUG_STORE_PREFIX${app.persistenceKey}",
            Context.MODE_PRIVATE
        )
        prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
    }.getOrNull()
}

fun diagnoseFirebaseConfig(context: Context): FirebaseConfigDiagnostics {
    val appContext = context.applicationContext ?: context
    val googleAppId = readStringResource(appContext, "google_app_id")
    val googleApiKey = readStringResource(appContext, "google_api_key")
    val projectId = readStringResource(appContext, "project_id")
    val initialized = isFirebaseConfigured(appContext)
    return FirebaseConfigDiagnostics(
        packageName = appContext.packageName,
        projectId = projectId,
        googleAppId = googleAppId,
        hasGoogleAppId = googleAppId != null,
        hasGoogleApiKey = googleApiKey != null,
        hasProjectId = projectId != null,
        defaultAppInitialized = initialized,
        debugTokenSecret = if (initialized) getDebugAppCheckTokenSecret(appContext) else null
    )
}

fun isFirebaseConfigured(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    return runCatching {
        FirebaseApp.getApps(appContext).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
    }.getOrDefault(false)
}

private fun initializeDefaultFirebaseApp(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    synchronized(firebaseInitLock) {
        if (isFirebaseConfigured(appContext)) return true

        val defaultInit = runCatching { FirebaseApp.initializeApp(appContext) }
            .onFailure { Log.w(TAG, "FirebaseApp.initializeApp(context) threw an exception", it) }
            .getOrNull()
        if (defaultInit != null || isFirebaseConfigured(appContext)) {
            return true
        }

        // Fallback: explicitly inspect compiled google-services resources and build FirebaseOptions
        val googleAppId = readStringResource(appContext, "google_app_id")
        val googleApiKey = readStringResource(appContext, "google_api_key")
        val projectId = readStringResource(appContext, "project_id")
        val senderId = readStringResource(appContext, "gcm_defaultSenderId")
        val storageBucket = readStringResource(appContext, "google_storage_bucket")

        if (!googleAppId.isNullOrBlank() && !googleApiKey.isNullOrBlank()) {
            val builder = FirebaseOptions.Builder()
                .setApplicationId(googleAppId)
                .setApiKey(googleApiKey)
            if (!projectId.isNullOrBlank()) builder.setProjectId(projectId)
            if (!senderId.isNullOrBlank()) builder.setGcmSenderId(senderId)
            if (!storageBucket.isNullOrBlank()) builder.setStorageBucket(storageBucket)

            val explicitInit = runCatching {
                FirebaseApp.initializeApp(appContext, builder.build())
            }.onFailure {
                Log.e(TAG, "Explicit FirebaseApp.initializeApp(context, options) failed", it)
            }.getOrNull()
            if (explicitInit != null || isFirebaseConfigured(appContext)) {
                return true
            }
        }

        val reason = "FIREBASE_NOT_INITIALIZED: לא ניתן לאתחל Firebase עבור החבילה ${appContext.packageName} " +
            "(google_app_id=${googleAppId != null}, google_api_key=${googleApiKey != null}, project_id=${projectId != null}). " +
            "יש לוודא ש-app/google-services.json תואם ל-applicationId ובנוי לתוך ה-APK."
        AppCheckStatusHolder.update(AppCheckProviderStatus.NOT_CONFIGURED, reason)
        Log.w(TAG, reason)
        return false
    }
}

fun ensureFirebaseInitialized(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    val ready = initializeDefaultFirebaseApp(appContext)
    if (ready && AppCheckStatusHolder.status == AppCheckProviderStatus.NOT_CONFIGURED) {
        configureAppCheck(appContext, null)
    }
    return ready
}

suspend fun probeAppCheckToken(context: Context): AppCheckProbeResult {
    val appContext = context.applicationContext ?: context
    if (!ensureFirebaseInitialized(appContext)) {
        return AppCheckProbeResult(
            success = false,
            errorMessage = AppCheckStatusHolder.lastError ?: "FIREBASE_NOT_INITIALIZED"
        )
    }
    return runCatching {
        withTimeout(12_000L) {
            suspendCancellableCoroutine { cont ->
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(false)
                    .addOnSuccessListener { token ->
                        if (cont.isActive) {
                            val secret = getDebugAppCheckTokenSecret(appContext)
                            val valid = token.token.isNotBlank()
                            cont.resume(
                                AppCheckProbeResult(
                                    success = valid,
                                    errorMessage = if (valid) null else "התקבל App Check Token ריק.",
                                    debugTokenSecret = secret
                                )
                            )
                        }
                    }
                    .addOnFailureListener { exc ->
                        if (cont.isActive) {
                            val secret = getDebugAppCheckTokenSecret(appContext)
                            val msg = "${exc::class.simpleName}: ${exc.message ?: exc.localizedMessage ?: "App Check failed"}"
                            cont.resume(
                                AppCheckProbeResult(
                                    success = false,
                                    errorMessage = msg,
                                    debugTokenSecret = secret
                                )
                            )
                        }
                    }
            }
        }
    }.getOrElse { exc ->
        AppCheckProbeResult(
            success = false,
            errorMessage = "${exc::class.simpleName}: ${exc.message ?: "App Check probe failed"}",
            debugTokenSecret = getDebugAppCheckTokenSecret(appContext)
        )
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    val appContext = context.applicationContext ?: context
    try {
        if (!initializeDefaultFirebaseApp(appContext)) {
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = appContext.getSharedPreferences(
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
            val resId = appContext.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                appContext.packageName
            )
            val recaptchaKey = if (resId != 0) appContext.getString(resId) else ""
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
