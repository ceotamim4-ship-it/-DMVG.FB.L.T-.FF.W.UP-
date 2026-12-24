package com.example.shortcut

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.data.db.CloneInstanceEntity
import com.example.virtual.VirtualSandboxEngine

object CloneShortcutHelper {
    const val EXTRA_TARGET_CLONE_PACKAGE = "TARGET_CLONE_PACKAGE"
    const val EXTRA_CLONE_USER_ID = "CLONE_USER_ID"

    data class PinResult(val success: Boolean, val message: String)

    fun buildPinIntent(context: Context, pkg: String, uid: Int): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = VirtualSandboxEngine.ACTION_LAUNCH_CLONE
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_TARGET_CLONE_PACKAGE, pkg)
            putExtra(EXTRA_CLONE_USER_ID, uid)
        }

    fun requestPinCloneShortcut(context: Context, clone: CloneInstanceEntity): PinResult {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return PinResult(
                success = false,
                message = "Launcher does not support pinned shortcuts directly"
            )
        }

        val shortcutIntent = buildPinIntent(context, clone.packageName, clone.userId).apply {
            putExtra(VirtualSandboxEngine.EXTRA_CUSTOM_NAME, clone.customName)
            putExtra(VirtualSandboxEngine.EXTRA_CLONE_ID, clone.id)
            putExtra(VirtualSandboxEngine.EXTRA_VIRTUAL_USER_ID, clone.userId)
        }

        val iconBitmap = renderShortcutBadgeBitmap(clone)
        val shortcutInfo = ShortcutInfoCompat.Builder(context, "clone_uid_${clone.userId}_${clone.id}")
            .setShortLabel(clone.customName.take(24))
            .setLongLabel("${clone.customName} (userId=${clone.userId})")
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(shortcutIntent)
            .build()

        val pinned = runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
        }.getOrDefault(false)

        return if (pinned) {
            PinResult(
                success = true,
                message = "Shortcut pinned for ${clone.customName} (userId=${clone.userId})"
            )
        } else {
            PinResult(
                success = false,
                message = "Shortcut request queued or declined by launcher"
            )
        }
    }

    private fun parseAccentColor(raw: Any?): Int {
        return when (raw) {
            is Int -> raw
            is Long -> raw.toInt()
            is String -> runCatching {
                val trimmed = raw.trim()
                val hex = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                Color.parseColor(hex)
            }.getOrDefault(0xFF4EA8DE.toInt())
            else -> 0xFF4EA8DE.toInt()
        }
    }

    private fun renderShortcutBadgeBitmap(clone: CloneInstanceEntity): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val accent = parseAccentColor(clone.accentColorHex)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                0xFF131B29.toInt(),
                0xFF0A0D12.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(8f, 8f, size - 8f, size - 8f), 44f, 44f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accent
        }
        canvas.drawRoundRect(RectF(12f, 12f, size - 12f, size - 12f), 40f, 40f, borderPaint)

        val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEEF3FA.toInt()
            textSize = 76f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val initial = clone.customName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
        canvas.drawText(initial, size / 2f, size / 2f + 22f, letterPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
        }
        canvas.drawCircle(size - 38f, size - 38f, 24f, badgePaint)

        val uidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0A0D12.toInt()
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("${clone.userId}", size - 38f, size - 29f, uidPaint)

        return bmp
    }
}
