package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.db.CloneInstanceDao
import com.example.data.db.CloneInstanceEntity
import com.example.data.model.BoosterSettings
import com.example.data.model.InstalledAppInfo
import com.example.data.preferences.BoosterPreferencesStore
import com.example.virtual.SandboxLaunchResult
import com.example.virtual.VirtualSandboxEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class TwinSpaceRepository(
    private val context: Context,
    private val cloneDao: CloneInstanceDao,
    private val boosterStore: BoosterPreferencesStore,
    val sandboxEngine: VirtualSandboxEngine
) {
    val allClones: Flow<List<CloneInstanceEntity>> = cloneDao.observeAllClones()
    val boosterSettings: StateFlow<BoosterSettings> = boosterStore.settings

    suspend fun seedDemoClonesIfEmpty() = withContext(Dispatchers.IO) {
        if (cloneDao.getCount() > 0) return@withContext

        val demoTemplates = listOf(
            Quad("com.voicechat.party", "VoiceParty Live", "Voice & Chat", 0xFF00E5FFL, "mic"),
            Quad("com.voicechat.party", "VoiceParty Live", "Voice & Chat", 0xFF00E676L, "mic"),
            Quad("com.squad.arena", "SquadArena Voice", "Gaming", 0xFFFFB300L, "game"),
            Quad("com.stream.stage", "StageCast Live", "Live Stream", 0xFFFF5252L, "stream"),
            Quad("com.talk.messenger", "PulseCall", "Social", 0xFF448AFFL, "call"),
            Quad("com.talk.messenger", "PulseCall", "Social", 0xFF7C4DFFL, "call")
        )

        val customNames = listOf(
            "VoiceParty #1 (Main)",
            "VoiceParty #2 (Alt)",
            "SquadArena Clan",
            "StageCast Host",
            "PulseCall Studio",
            "PulseCall Support"
        )

        val seeds = demoTemplates.mapIndexed { index, tpl ->
            val paths = sandboxEngine.ensureIsolatedEnvironment(index, tpl.pkg)
            CloneInstanceEntity(
                userId = index,
                packageName = tpl.pkg,
                originalName = tpl.name,
                customName = customNames[index],
                category = tpl.category,
                accentColorHex = tpl.color,
                iconKey = tpl.iconKey,
                isolatedDataPath = paths.dataDir,
                isolatedCachePath = paths.cacheDir,
                processSlot = paths.processSlot,
                isGuardChecked = index in listOf(0, 1, 4),
                hideWhenActive = true,
                autoReceiveCall = index != 3,
                autoJoinPillEnabled = true,
                isRunning = index in listOf(0, 1, 2),
                isHiddenInBackground = index in listOf(0, 1),
                isDemoSeed = true,
                lastLaunchedAt = System.currentTimeMillis() - (index * 180_000L)
            )
        }
        cloneDao.insertClones(seeds)
    }

    suspend fun getInstallableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val accents = listOf(0xFFFF1744L, 0xFF00E676L, 0xFFFFD54FL, 0xFF448AFFL, 0xFF00E5FFL, 0xFFE040FBL)

        fun queryCategoryActivities(category: String) = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            }
        }.getOrDefault(emptyList())

        // IMPORTANT: Use flag 0 (NOT MATCH_DEFAULT_ONLY) because most Android launcher
        // activities declare ACTION_MAIN + CATEGORY_LAUNCHER without CATEGORY_DEFAULT.
        val resolved = queryCategoryActivities(Intent.CATEGORY_LAUNCHER) +
            queryCategoryActivities(Intent.CATEGORY_LEANBACK_LAUNCHER) +
            queryCategoryActivities(Intent.CATEGORY_INFO)

        val launcherApps = resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                pkg to info
            }
            .distinctBy { (pkg, _) -> pkg }
            .mapIndexed { i, (pkg, info) ->
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault("")
                    .ifBlank { pkg.substringAfterLast('.') }
                InstalledAppInfo(
                    packageName = pkg,
                    appName = label,
                    category = inferCategory(pkg, label),
                    accentColorHex = accents[i % accents.size],
                    iconKey = inferIconKey(pkg, label),
                    isSystemOrDemo = false
                )
            }

        val discoveredPackages = launcherApps.map { it.packageName }.toSet()
        val installedFallback = runCatching {
            val allApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
            }
            allApps
                .filter { appInfo ->
                    appInfo.packageName != context.packageName &&
                        appInfo.packageName !in discoveredPackages &&
                        appInfo.enabled &&
                        (
                            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                            )
                }
                .mapIndexed { i, appInfo ->
                    val pkg = appInfo.packageName
                    val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                        .getOrDefault("")
                        .ifBlank { pkg.substringAfterLast('.') }
                    InstalledAppInfo(
                        packageName = pkg,
                        appName = label,
                        category = inferCategory(pkg, label),
                        accentColorHex = accents[(i + 2) % accents.size],
                        iconKey = inferIconKey(pkg, label),
                        isSystemOrDemo = false
                    )
                }
        }.getOrDefault(emptyList())

        val realDeviceApps = (launcherApps + installedFallback)
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }

        val demoApps = listOf(
            InstalledAppInfo("com.voicechat.party", "VoiceParty Live", "Voice & Chat", 0xFF00E5FFL, "mic", true),
            InstalledAppInfo("com.squad.arena", "SquadArena Voice", "Gaming", 0xFFFFB300L, "game", true),
            InstalledAppInfo("com.stream.stage", "StageCast Live", "Live Stream", 0xFFFF5252L, "stream", true),
            InstalledAppInfo("com.talk.messenger", "PulseCall", "Social", 0xFF448AFFL, "call", true),
            InstalledAppInfo("com.room.audio", "RoomCast Audio", "Voice & Chat", 0xFF00E676L, "audio", true)
        )

        // Real phone apps FIRST so users immediately see & clone apps installed on their device
        (realDeviceApps + demoApps).distinctBy { it.packageName }
    }

    suspend fun createClone(app: InstalledAppInfo, customName: String? = null): CloneInstanceEntity =
        withContext(Dispatchers.IO) {
            val nextUserId = (cloneDao.getMaxUserId() ?: -1) + 1
            val paths = sandboxEngine.ensureIsolatedEnvironment(nextUserId, app.packageName)
            val resolvedName = customName?.trim().takeUnless { it.isNullOrBlank() }
                ?: "${app.appName} #${nextUserId + 1}"

            val entity = CloneInstanceEntity(
                userId = nextUserId,
                packageName = app.packageName,
                originalName = app.appName,
                customName = resolvedName,
                category = app.category,
                accentColorHex = app.accentColorHex,
                iconKey = app.iconKey,
                isolatedDataPath = paths.dataDir,
                isolatedCachePath = paths.cacheDir,
                processSlot = paths.processSlot,
                isDemoSeed = app.isSystemOrDemo
            )
            val insertedId = cloneDao.insertClone(entity).toInt()
            entity.copy(id = insertedId)
        }

    suspend fun renameClone(id: Int, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            cloneDao.renameClone(id, trimmed)
        }
    }

    suspend fun setGuardChecked(id: Int, checked: Boolean) = cloneDao.setGuardChecked(id, checked)

    suspend fun setHideWhenActive(id: Int, hide: Boolean) = cloneDao.setHideWhenActive(id, hide)

    suspend fun setAutoReceiveCall(id: Int, enabled: Boolean) = cloneDao.setAutoReceiveCall(id, enabled)

    suspend fun deleteClone(entity: CloneInstanceEntity) = withContext(Dispatchers.IO) {
        sandboxEngine.clearIsolatedData(entity.userId, entity.packageName)
        cloneDao.deleteCloneById(entity.id)
    }

    suspend fun launchClone(entity: CloneInstanceEntity): SandboxLaunchResult = withContext(Dispatchers.IO) {
        val result = sandboxEngine.launchInSandbox(
            context = context,
            userId = entity.userId,
            packageName = entity.packageName,
            customName = entity.customName
        )
        val shouldHide = entity.isGuardChecked && entity.hideWhenActive
        cloneDao.updateRuntimeState(
            id = entity.id,
            running = true,
            hidden = shouldHide,
            timestamp = System.currentTimeMillis()
        )
        result
    }

    suspend fun launchCloneByUserId(userId: Int): SandboxLaunchResult? = withContext(Dispatchers.IO) {
        val entity = cloneDao.getCloneByUserId(userId) ?: return@withContext null
        launchClone(entity)
    }

    suspend fun stopClone(entity: CloneInstanceEntity) = withContext(Dispatchers.IO) {
        cloneDao.updateRuntimeState(
            id = entity.id,
            running = false,
            hidden = false,
            timestamp = entity.lastLaunchedAt
        )
    }

    fun updateBoosterSettings(transform: (BoosterSettings) -> BoosterSettings) {
        boosterStore.update(transform)
    }

    fun resetBoosterDsp() = boosterStore.resetDsp()

    private fun inferCategory(pkg: String, label: String): String {
        val combined = "$pkg $label".lowercase()
        return when {
            combined.contains("game") || combined.contains("play") -> "Gaming"
            combined.contains("voice") || combined.contains("call") || combined.contains("phone") -> "Voice & Chat"
            combined.contains("stream") || combined.contains("video") || combined.contains("camera") -> "Live Stream"
            else -> "Social"
        }
    }

    private fun inferIconKey(pkg: String, label: String): String {
        val combined = "$pkg $label".lowercase()
        return when {
            combined.contains("phone") || combined.contains("call") || combined.contains("dial") -> "call"
            combined.contains("game") -> "game"
            combined.contains("cam") || combined.contains("video") -> "stream"
            combined.contains("mic") || combined.contains("voice") || combined.contains("audio") -> "mic"
            else -> "app"
        }
    }

    private data class Quad(
        val pkg: String,
        val name: String,
        val category: String,
        val color: Long,
        val iconKey: String
    )
}
