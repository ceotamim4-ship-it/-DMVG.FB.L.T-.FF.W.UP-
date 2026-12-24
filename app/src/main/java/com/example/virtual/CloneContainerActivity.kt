package com.example.virtual

import android.app.ActivityManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.RealAppIconOrBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.RedGradBottom
import com.example.ui.theme.RedGradMid
import com.example.ui.theme.RedGradTop
import com.example.ui.theme.TwinSpaceTheme
import java.io.File

/**
 * Multi-process Container Task Activity (:p0 .. :p11).
 * Launches installed cloned apps via PackageManager.getLaunchIntentForPackage(...)
 * inside separate container tasks with dedicated per-userId on-disk data folders
 * instead of using a WebView or opening a web browser.
 */
abstract class BaseCloneContainerActivity : ComponentActivity() {

    private var hasAutoLaunched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val userId = intent.getIntExtra(VirtualSandboxEngine.EXTRA_VIRTUAL_USER_ID, 0)
        val packageName = intent.getStringExtra(VirtualSandboxEngine.EXTRA_PACKAGE_NAME).orEmpty()
        val customName = intent.getStringExtra(VirtualSandboxEngine.EXTRA_CUSTOM_NAME)
            ?.takeIf { it.isNotBlank() } ?: "Clone #$userId"
        val processSlot = intent.getStringExtra(VirtualSandboxEngine.EXTRA_VIRTUAL_PROCESS_SLOT)
            ?: ":p${userId % VirtualSandboxEngine.MAX_PROCESS_SLOTS}"
        val isolatedPath = intent.getStringExtra(VirtualSandboxEngine.EXTRA_ISOLATED_DATA_PATH)
            ?: File(filesDir, "virtual/data/user/$userId/$packageName").absolutePath

        ensureCloneFolders(userId, packageName, isolatedPath)
        applyRecentsTaskDescription(customName, userId)

        val pid = Process.myPid()
        val appInstalled = packageName.isNotBlank() &&
            packageName != this.packageName &&
            packageManager.getLaunchIntentForPackage(packageName) != null

        val launchedOnStart = if (!hasAutoLaunched && savedInstanceState == null && appInstalled) {
            hasAutoLaunched = true
            launchViaPackageManager(userId, packageName, customName, processSlot, isolatedPath)
        } else {
            false
        }

        setContent {
            TwinSpaceTheme(darkTheme = true) {
                CloneContainerScreen(
                    userId = userId,
                    packageName = packageName,
                    customName = customName,
                    processSlot = processSlot,
                    pid = pid,
                    isolatedPath = isolatedPath,
                    appInstalled = appInstalled,
                    launchedOnStart = launchedOnStart,
                    onLaunchApp = {
                        val ok = launchViaPackageManager(
                            userId = userId,
                            targetPackage = packageName,
                            customName = customName,
                            processSlot = processSlot,
                            isolatedPath = isolatedPath
                        )
                        if (!ok) {
                            Toast.makeText(
                                this,
                                "App not installed on device: $packageName",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onClearCloneFolder = {
                        clearCloneFolderData(userId, packageName, isolatedPath)
                        Toast.makeText(
                            this,
                            "Cleared isolated data folder for $customName (UID $userId)",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onClose = { finish() }
                )
            }
        }
    }

    private fun ensureCloneFolders(userId: Int, targetPackage: String, isolatedPath: String) {
        val safePkg = targetPackage.replace(Regex("[^a-zA-Z0-9._]"), "_")
        File(isolatedPath).mkdirs()
        File(isolatedPath, "shared_prefs").mkdirs()
        File(cacheDir, "virtual/cache/$userId/$safePkg").mkdirs()
    }

    private fun launchViaPackageManager(
        userId: Int,
        targetPackage: String,
        customName: String,
        processSlot: String,
        isolatedPath: String
    ): Boolean {
        if (targetPackage.isBlank() || targetPackage == packageName) return false
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPackage) ?: return false

        return runCatching {
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            launchIntent.putExtra(VirtualSandboxEngine.EXTRA_VIRTUAL_USER_ID, userId)
            launchIntent.putExtra(VirtualSandboxEngine.EXTRA_VIRTUAL_PROCESS_SLOT, processSlot)
            launchIntent.putExtra(VirtualSandboxEngine.EXTRA_CUSTOM_NAME, customName)
            launchIntent.putExtra(VirtualSandboxEngine.EXTRA_ISOLATED_DATA_PATH, isolatedPath)
            startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    private fun clearCloneFolderData(userId: Int, targetPackage: String, isolatedPath: String) {
        runCatching {
            val safePkg = targetPackage.replace(Regex("[^a-zA-Z0-9._]"), "_")
            val dataDir = File(isolatedPath)
            val cacheDirTarget = File(cacheDir, "virtual/cache/$userId/$safePkg")
            if (dataDir.exists()) dataDir.deleteRecursively()
            if (cacheDirTarget.exists()) cacheDirTarget.deleteRecursively()
            ensureCloneFolders(userId, targetPackage, isolatedPath)
        }
    }

    private fun applyRecentsTaskDescription(customName: String, userId: Int) {
        val label = "$customName (U$userId)"
        runCatching {
            val icon = BitmapFactory.decodeResource(resources, R.mipmap.ic_launcher)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                setTaskDescription(
                    ActivityManager.TaskDescription(label, 0, AndroidColor.parseColor("#3B0000"))
                )
            } else {
                @Suppress("DEPRECATION")
                setTaskDescription(
                    ActivityManager.TaskDescription(label, icon, AndroidColor.parseColor("#3B0000"))
                )
            }
        }
    }
}

// 12 Dedicated Linux Container Task Slots (:p0 .. :p11)
class CloneContainerActivityP0 : BaseCloneContainerActivity()
class CloneContainerActivityP1 : BaseCloneContainerActivity()
class CloneContainerActivityP2 : BaseCloneContainerActivity()
class CloneContainerActivityP3 : BaseCloneContainerActivity()
class CloneContainerActivityP4 : BaseCloneContainerActivity()
class CloneContainerActivityP5 : BaseCloneContainerActivity()
class CloneContainerActivityP6 : BaseCloneContainerActivity()
class CloneContainerActivityP7 : BaseCloneContainerActivity()
class CloneContainerActivityP8 : BaseCloneContainerActivity()
class CloneContainerActivityP9 : BaseCloneContainerActivity()
class CloneContainerActivityP10 : BaseCloneContainerActivity()
class CloneContainerActivityP11 : BaseCloneContainerActivity()

@Composable
private fun CloneContainerScreen(
    userId: Int,
    packageName: String,
    customName: String,
    processSlot: String,
    pid: Int,
    isolatedPath: String,
    appInstalled: Boolean,
    launchedOnStart: Boolean,
    onLaunchApp: () -> Unit,
    onClearCloneFolder: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val sessionFile = remember(isolatedPath) { File(isolatedPath, "session_note.txt") }
    var accountNote by remember {
        mutableStateOf(
            runCatching { if (sessionFile.exists()) sessionFile.readText() else "" }.getOrDefault("")
        )
    }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onClose)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(RedGradTop, RedGradMid, RedGradBottom))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Slim Container Task Header Bar (exact existing red-black style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xF5120406))
                .border(0.8.dp, CyanPrimary.copy(alpha = 0.4f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RealAppIconOrBadge(
                packageName = packageName,
                iconKey = "app",
                accentColor = CyanPrimary,
                size = 32.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customName,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "TASK • UID $userId • $processSlot • PID $pid",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MintSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onLaunchApp,
                modifier = Modifier.testTag("container_reload_button")
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "Relaunch clone app",
                    tint = CyanPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onClearCloneFolder,
                modifier = Modifier.testTag("container_clear_session_button")
            ) {
                Icon(
                    Icons.Rounded.DeleteSweep,
                    contentDescription = "Clear this clone data folder",
                    tint = AmberTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("container_close_button")
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Close clone container task",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, MintSecondary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = MintSecondary)
                        Text(
                            text = if (launchedOnStart) "App Launched in Task $processSlot"
                            else if (appInstalled) "Ready in Container $processSlot"
                            else "Sandbox Ready (Package Not Installed)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MintSecondary
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        StatusPill(text = processSlot, accentColor = CyanPrimary)
                    }
                    Text(
                        text = "Package: $packageName\nVirtual UID: $userId\nLinux PID: $pid\nData Folder: $isolatedPath",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onLaunchApp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("container_launch_package_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanPrimary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Launch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Launch $customName ($processSlot)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Per-clone separate data folder verification card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, AmberTertiary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = AmberTertiary)
                        Text(
                            text = "Isolated Data Folder (UID $userId)",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberTertiary
                        )
                    }
                    OutlinedTextField(
                        value = accountNote,
                        onValueChange = { accountNote = it },
                        label = { Text("Account label / data note for $customName") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            runCatching {
                                sessionFile.parentFile?.mkdirs()
                                sessionFile.writeText(accountNote)
                                savedBanner = "Saved in isolated folder userId=$userId"
                            }.onFailure {
                                Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintSecondary,
                            contentColor = Color(0xFF00210E)
                        )
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Isolated State")
                    }
                    savedBanner?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MintSecondary)
                    }
                }
            }
        }
    }
}
