package org.levimc.launcher.util

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.levimc.launcher.core.minecraft.LauncherApplication
import androidx.core.content.edit
import android.widget.Toast
import android.view.Gravity
import org.levimc.launcher.R
import androidx.annotation.Keep

@Keep
object NativeBridgeHelper {
    @Volatile
    private var gxcoreLoaded = false
    @Volatile
    private var gxcoreFallback = false

    @JvmStatic
    fun isGxCoreFallback(): Boolean = gxcoreFallback

    @JvmStatic
    fun getAppContext(): Context {
        return LauncherApplication.context
    }

    @JvmStatic
    fun ensureGxCoreLoaded(): Boolean {
        if (gxcoreLoaded) {
            return true
        }
        return synchronized(this) {
            if (gxcoreLoaded) {
                true
            } else {
                try {
                    System.loadLibrary("gxcore")
                    gxcoreLoaded = true
                    true
                } catch (_: Throwable) {
                    gxcoreFallback = true
                    gxcoreLoaded = true
                    true
                }
            }
        }
    }

    @JvmStatic
    fun scanImage(inputPath: String): Boolean {
        if (!ensureGxCoreLoaded()) {
            return false
        }
        if (gxcoreFallback) return false
        return nativeScanImage(inputPath)
    }

    @JvmStatic
    fun rewriteImage(inputPath: String, outputPath: String): Boolean {
        if (!ensureGxCoreLoaded()) {
            return false
        }
        if (gxcoreFallback) {
            return try {
                if (inputPath != outputPath) {
                    java.io.File(inputPath).copyTo(java.io.File(outputPath), overwrite = true)
                }
                true
            } catch (_: Throwable) { false }
        }
        return nativeRewriteImage(inputPath, outputPath)
    }

    @JvmStatic
    fun bootstrapGxCore(): Boolean {
        if (!ensureGxCoreLoaded()) {
            return false
        }
        return try {
            if (gxcoreFallback) return true
            nativeBootstrapGxCore()
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun loadMinecraftRuntime(libraryPath: String) {
        if (!ensureGxCoreLoaded()) {
            throw UnsatisfiedLinkError("Failed to load gxcore for the Minecraft runtime")
        }
        if (gxcoreFallback) {
            val target = java.io.File(libraryPath)
            val libDir = target.parentFile
            if (libDir != null && libDir.isDirectory) {
                val pairip = java.io.File(libDir, "libpairipcore.so")
                if (!pairip.exists() || pairip.length() == 0L) {
                    try {
                        val ai = getAppContext().packageManager.getApplicationInfo("com.mojang.minecraftpe", 0)
                        val apks = mutableListOf<String>()
                        ai.sourceDir?.let { apks.add(it) }
                        ai.splitSourceDirs?.let { apks.addAll(it) }
                        for (apk in apks) {
                            java.util.zip.ZipFile(apk).use { zf ->
                                val entry = zf.getEntry("lib/arm64-v8a/libpairipcore.so")
                                if (entry != null) {
                                    zf.getInputStream(entry).use { inp ->
                                        java.io.FileOutputStream(pairip).use { out -> inp.copyTo(out) }
                                    }
                                    pairip.setReadable(true, true)
                                    pairip.setReadOnly()
                                }
                            }
                            if (pairip.exists() && pairip.length() > 0L) break
                        }
                    } catch (_: Throwable) {}
                }
                val ordered = listOf("libc++_shared.so", "libpairipcore.so", "libfmod.so", "libMediaDecoders_Android.so", "libHttpClient.Android.so", "libmaesdk.so", "libPlayFabMultiplayer.so")
                for (name in ordered) {
                    val f = java.io.File(libDir, name)
                    if (f.isFile && f.length() > 0L) {
                        try { System.load(f.absolutePath) } catch (_: Throwable) {}
                    }
                }
                libDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.endsWith(".so") && f.name != target.name && f.name !in ordered) {
                        try { System.load(f.absolutePath) } catch (_: Throwable) {}
                    }
                }
            }
            System.load(libraryPath)
            return
        }
        nativeLoadMinecraftRuntime(libraryPath)?.let { error ->
            throw UnsatisfiedLinkError(error)
        }
    }

    @JvmStatic
    fun getPrefs(name: String): SharedPreferences {
        return getAppContext().getSharedPreferences(name, Context.MODE_PRIVATE)
    }

    @JvmStatic
    fun getBoolean(prefsName: String, key: String, defaultValue: Boolean = false): Boolean {
        return try {
            getPrefs(prefsName).getBoolean(key, defaultValue)
        } catch (t: Throwable) {
            defaultValue
        }
    }

    @JvmStatic
    fun putBoolean(prefsName: String, key: String, value: Boolean) {
        try {
            getPrefs(prefsName).edit { putBoolean(key, value) }
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun getString(prefsName: String, key: String, defaultValue: String? = null): String? {
        return try {
            getPrefs(prefsName).getString(key, defaultValue)
        } catch (t: Throwable) {
            defaultValue
        }
    }

    @JvmStatic
    fun putString(prefsName: String, key: String, value: String) {
        try {
            getPrefs(prefsName).edit { putString(key, value) }
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun isLauncherManagedLoginEnabled(): Boolean {
        return try {
            val json = getString("feature_settings", "settings_json", null)
            if (!json.isNullOrEmpty()) {
                val obj = JSONObject(json)
                obj.optBoolean("launcherManagedMcLoginEnabled", false)
            } else {
                false
            }
        } catch (t: Throwable) {
            false
        }
    }

    @JvmStatic
    fun showInvalidLicenseOverlay() {
        val ctx = getAppContext()
        try {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                Toast.makeText(
                    ctx,
                    ctx.getString(R.string.invalid_license_detected_toast),
                    Toast.LENGTH_LONG
                ).apply {
                    setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0, 100)
                    show()
                }
            }
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    @JvmStatic
    private external fun nativeScanImage(inputPath: String): Boolean

    @JvmStatic
    private external fun nativeRewriteImage(inputPath: String, outputPath: String): Boolean

    @JvmStatic
    private external fun nativeBootstrapGxCore()

    @JvmStatic
    private external fun nativeLoadMinecraftRuntime(libraryPath: String): String?
}
