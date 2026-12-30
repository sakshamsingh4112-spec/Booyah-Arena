package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppNotificationEntity
import com.example.data.UserEntity

object MobileNotificationHelper {

    private const val PREFS_NAME = "booyah_mobile_notif_prefs"
    const val CHANNEL_TOURNAMENTS = "booyah_tournaments"
    const val CHANNEL_ADMIN_NEW_USERS = "booyah_admin_new_users"

    const val EXTRA_OPEN_ADMIN_USERS = "extra_open_admin_users"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val tournamentChannel = NotificationChannel(
                CHANNEL_TOURNAMENTS,
                "Match & Room Alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Receive Booyah Arena room IDs, passwords, and announcements directly on your phone."
                enableVibration(true)
                enableLights(true)
            }

            val adminChannel = NotificationChannel(
                CHANNEL_ADMIN_NEW_USERS,
                "Admin New Player Alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts the organizer whenever a new player signs in to Booyah Arena."
                enableVibration(true)
                enableLights(true)
            }

            manager.createNotificationChannel(tournamentChannel)
            manager.createNotificationChannel(adminChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val managerEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!managerEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    private fun notificationStableKey(n: AppNotificationEntity): String =
        buildString {
            append(n.title.trim())
            append('|')
            append(n.message.trim())
            append('|')
            append(n.roomId.trim())
            append('|')
            append(n.roomPassword.trim())
            append('|')
            // 10s bucket keeps key identical while Firestore serverTimestamp settles
            append(n.createdAt / 10_000L)
        }

    fun userStableKey(user: UserEntity): String =
        user.email.trim().lowercase().ifBlank { "${user.name.trim()}|${user.referralCode.trim()}" }

    /**
     * Checks newly arrived Firestore notifications for [userUid].
     * On the very first load per account, existing history is seeded without spamming.
     * Any notification arriving afterward triggers a real Android system tray notification.
     */
    fun processNotificationsForMobile(
        context: Context,
        userUid: String,
        notifications: List<AppNotificationEntity>,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initKey = "notif_initialized_$userUid"
        val seenKey = "notif_seen_keys_$userUid"
        val existingKeys = prefs.getStringSet(seenKey, emptySet()).orEmpty().toMutableSet()

        if (!prefs.getBoolean(initKey, false)) {
            notifications.forEach { existingKeys.add(notificationStableKey(it)) }
            prefs.edit()
                .putBoolean(initKey, true)
                .putStringSet(seenKey, existingKeys.take(200).toSet())
                .apply()
            return
        }

        val fresh = notifications.filter { notificationStableKey(it) !in existingKeys }
        if (fresh.isEmpty()) return

        fresh.sortedBy { it.createdAt }.forEach { notif ->
            showTournamentNotification(context, notif)
            existingKeys.add(notificationStableKey(notif))
        }

        // Cap stored keys to prevent unbounded preference growth
        val trimmed = if (existingKeys.size > 200) {
            existingKeys.toList().takeLast(200).toSet()
        } else {
            existingKeys
        }
        prefs.edit().putStringSet(seenKey, trimmed).apply()
    }

    /**
     * Checks newly arrived player accounts for Admin [adminUid].
     * Seeds existing accounts on first run so Admin isn't spammed by old users.
     * Fires a real mobile notification whenever a brand-new player signs in,
     * and persists unseen new-user keys for highlighting inside Admin Panel.
     */
    fun processUsersForAdminAlert(
        context: Context,
        adminUid: String,
        users: List<UserEntity>,
    ): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initKey = "admin_users_init_$adminUid"
        val seenKey = "admin_seen_users_$adminUid"
        val unseenKey = "admin_unseen_new_users_$adminUid"

        val nonAdminUsers = users.filter { !it.isAdmin }
        val knownUsers = prefs.getStringSet(seenKey, emptySet()).orEmpty().toMutableSet()
        val unseenNewUsers = prefs.getStringSet(unseenKey, emptySet()).orEmpty().toMutableSet()

        if (users.isEmpty()) return unseenNewUsers

        if (!prefs.getBoolean(initKey, false)) {
            nonAdminUsers.forEach { knownUsers.add(userStableKey(it)) }
            prefs.edit()
                .putBoolean(initKey, true)
                .putStringSet(seenKey, knownUsers)
                .putStringSet(unseenKey, emptySet())
                .apply()
            return emptySet()
        }

        val brandNew = nonAdminUsers.filter { userStableKey(it) !in knownUsers }
        if (brandNew.isNotEmpty()) {
            brandNew.sortedBy { it.createdAt }.forEach { newUser ->
                val key = userStableKey(newUser)
                knownUsers.add(key)
                unseenNewUsers.add(key)
                showNewUserAdminNotification(context, newUser)
            }
            val trimmedKnown = if (knownUsers.size > 500) {
                knownUsers.toList().takeLast(500).toSet()
            } else {
                knownUsers
            }
            prefs.edit()
                .putStringSet(seenKey, trimmedKnown)
                .putStringSet(unseenKey, unseenNewUsers)
                .apply()
        }
        return unseenNewUsers
    }

    fun getUnseenNewUserKeys(context: Context, adminUid: String): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet("admin_unseen_new_users_$adminUid", emptySet()).orEmpty().toSet()
    }

    fun markAllUsersSeen(context: Context, adminUid: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet("admin_unseen_new_users_$adminUid", emptySet()).apply()
    }

    @SuppressLint("MissingPermission")
    fun showTournamentNotification(context: Context, notif: AppNotificationEntity) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val bodyText = buildString {
            append(notif.message.trim())
            if (notif.roomId.isNotBlank() || notif.roomPassword.isNotBlank()) {
                append("\nRoom ID: ")
                append(notif.roomId.ifBlank { "-" })
                append("  |  Pass: ")
                append(notif.roomPassword.ifBlank { "-" })
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationStableKey(notif).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_TOURNAMENTS)
            .setSmallIcon(R.drawable.ic_stat_booyah)
            .setContentTitle(notif.title.ifBlank { "Booyah Arena Alert" })
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)

        val notifId = (notificationStableKey(notif).hashCode() and 0x7FFFFFFF).coerceAtLeast(1)
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    @SuppressLint("MissingPermission")
    fun showNewUserAdminNotification(context: Context, user: UserEntity) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val title = "New Player Joined Booyah Arena!"
        val details = buildString {
            append(user.name.ifBlank { "Player" })
            if (user.email.isNotBlank()) append(" (${user.email})")
            append(" just logged in.")
            if (user.referredByCode != null && user.referredByCode.isNotBlank()) {
                append(" Used Ref: ${user.referredByCode}")
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ADMIN_USERS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("new_user_" + userStableKey(user)).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ADMIN_NEW_USERS)
            .setSmallIcon(R.drawable.ic_stat_booyah)
            .setContentTitle(title)
            .setContentText(details)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)

        val notifId = (("admin_user_" + userStableKey(user)).hashCode() and 0x7FFFFFFF).coerceAtLeast(2)
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }
}
