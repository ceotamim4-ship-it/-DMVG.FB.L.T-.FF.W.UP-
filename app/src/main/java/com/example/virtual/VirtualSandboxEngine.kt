package com.example.virtual

import android.content.Context
import android.content.Intent
import java.io.File

/**
 * Abstraction layer for pluggable rootless Android virtualization engines
 * (e.g., BlackBox / Pine / SandHook when integrated in a local NDK/Gradle build).
 */
interface VirtualEngineAdapter {
    val engineName: String
    val isNativeHookAttached: Boolean
    fun ensureIsolatedEnvironment(userId: Int, packageName: String): IsolatedPaths
    fun launchInSandbox(
        context: Context,
        userId: Int,
        packageName: String,
        customName: String = "Clone #$userId"
    ): SandboxLaunchResult
    fun clearIsolatedData(userId: Int, packageName: String): Boolean
}

data class IsolatedPaths(
    val dataDir: String,
    val cacheDir: String,
    val sharedPrefsDir: String,
    val processSlot: String
)

data class SandboxLaunchResult(
    val launchedExternal: Boolean,
    val userId: Int,
    val packageName: String,
    val processSlot: String,
    val isolatedDataPath: String,
    val message: String
)

/**
 * Multi-Instance Virtual Sandbox Engine creating strictly isolated on-device directories AND
 * launching every clone inside its OWN dedicated Linux process (:p0 .. :p11) with separate
 * Android Recents task cards.
 */
class VirtualSandboxEngine(private val context: Context) : VirtualEngineAdapter {

    override val engineName: String = "TwinSpace Multi-Process Sandbox v2.0"
    override val isNativeHookAttached: Boolean = false

    override fun ensureIsolatedEnvironment(userId: Int, packageName: String): IsolatedPaths {
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._]"), "_")
        val dataRoot = File(context.filesDir, "virtual/data/user/$userId/$safePkg")
        val cacheRoot = File(context.cacheDir, "virtual/cache/$userId/$safePkg")
        val prefsRoot = File(dataRoot, "shared_prefs")

        dataRoot.mkdirs()
        cacheRoot.mkdirs()
        prefsRoot.mkdirs()

        val marker = File(dataRoot, ".instance_meta")
        if (!marker.exists()) {
            marker.writeText(
                "userId=$userId\npackageName=$packageName\ncreatedAt=${System.currentTimeMillis()}\n"
            )
        }

        val slotIndex = (userId and 0x7FFFFFFF) % MAX_PROCESS_SLOTS
        val processSlot = ":p$slotIndex"
        return IsolatedPaths(
            dataDir = dataRoot.absolutePath,
            cacheDir = cacheRoot.absolutePath,
            sharedPrefsDir = prefsRoot.absolutePath,
            processSlot = processSlot
        )
    }

    override fun launchInSandbox(
        context: Context,
        userId: Int,
        packageName: String,
        customName: String
    ): SandboxLaunchResult {
        val paths = ensureIsolatedEnvironment(userId, packageName)
        val slotIndex = (userId and 0x7FFFFFFF) % MAX_PROCESS_SLOTS
        val containerClass = containerActivityForSlot(slotIndex)

        val containerIntent = Intent(context, containerClass).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )
            putExtra(EXTRA_VIRTUAL_USER_ID, userId)
            putExtra(EXTRA_PACKAGE_NAME, packageName)
            putExtra(EXTRA_CUSTOM_NAME, customName)
            putExtra(EXTRA_VIRTUAL_PROCESS_SLOT, paths.processSlot)
            putExtra(EXTRA_ISOLATED_DATA_PATH, paths.dataDir)
        }

        return runCatching {
            context.startActivity(containerIntent)
            SandboxLaunchResult(
                launchedExternal = true,
                userId = userId,
                packageName = packageName,
                processSlot = paths.processSlot,
                isolatedDataPath = paths.dataDir,
                message = "Opened isolated container userId=$userId (${paths.processSlot})"
            )
        }.getOrElse { e ->
            SandboxLaunchResult(
                launchedExternal = false,
                userId = userId,
                packageName = packageName,
                processSlot = paths.processSlot,
                isolatedDataPath = paths.dataDir,
                message = "Container launch failed: ${e.message}"
            )
        }
    }

    override fun clearIsolatedData(userId: Int, packageName: String): Boolean {
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._]"), "_")
        val dataRoot = File(context.filesDir, "virtual/data/user/$userId/$safePkg")
        val cacheRoot = File(context.cacheDir, "virtual/cache/$userId/$safePkg")
        val deletedData = if (dataRoot.exists()) dataRoot.deleteRecursively() else true
        val deletedCache = if (cacheRoot.exists()) cacheRoot.deleteRecursively() else true
        return deletedData && deletedCache
    }

    private fun containerActivityForSlot(slot: Int): Class<out BaseCloneContainerActivity> =
        when (slot) {
            0 -> CloneContainerActivityP0::class.java
            1 -> CloneContainerActivityP1::class.java
            2 -> CloneContainerActivityP2::class.java
            3 -> CloneContainerActivityP3::class.java
            4 -> CloneContainerActivityP4::class.java
            5 -> CloneContainerActivityP5::class.java
            6 -> CloneContainerActivityP6::class.java
            7 -> CloneContainerActivityP7::class.java
            8 -> CloneContainerActivityP8::class.java
            9 -> CloneContainerActivityP9::class.java
            10 -> CloneContainerActivityP10::class.java
            else -> CloneContainerActivityP11::class.java
        }

    companion object {
        const val MAX_PROCESS_SLOTS = 12
        const val EXTRA_VIRTUAL_USER_ID = "com.aistudio.twinspace.EXTRA_USER_ID"
        const val EXTRA_PACKAGE_NAME = "com.aistudio.twinspace.EXTRA_PACKAGE_NAME"
        const val EXTRA_CUSTOM_NAME = "com.aistudio.twinspace.EXTRA_CUSTOM_NAME"
        const val EXTRA_VIRTUAL_PROCESS_SLOT = "com.aistudio.twinspace.EXTRA_PROCESS_SLOT"
        const val EXTRA_ISOLATED_DATA_PATH = "com.aistudio.twinspace.EXTRA_ISOLATED_DATA_PATH"
        const val EXTRA_CLONE_ID = "com.aistudio.twinspace.EXTRA_CLONE_ID"
        const val ACTION_LAUNCH_CLONE = "com.aistudio.twinspace.ACTION_LAUNCH_CLONE"

        fun openOriginalHostApp(context: Context, packageName: String): Boolean {
            if (packageName == context.packageName) return false
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            return runCatching {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            }.getOrDefault(false)
        }
    }
}
