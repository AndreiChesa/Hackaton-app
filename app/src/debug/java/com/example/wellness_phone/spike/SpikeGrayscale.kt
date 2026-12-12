package com.example.wellness_phone.spike

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.Condition
import android.service.notification.ZenDeviceEffects

private const val PREFS_NAME = "a0spike"
private const val KEY_RULE_ID = "zen_rule_id"
private const val RULE_NAME = "A0 spike grayscale"
private val ruleConditionId: Uri = Uri.parse("a0spike://grayscale")
private const val DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
private const val DALTONIZER_MODE = "accessibility_display_daltonizer"
private const val DALTONIZER_MONOCHROMACY = 0
private const val WRITE_SECURE_SETTINGS = "android.permission.WRITE_SECURE_SETTINGS"

fun hasPolicyAccess(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

fun hasWriteSecureSettings(context: Context): Boolean =
    context.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

fun daltonizerEnabled(context: Context): Boolean =
    Settings.Secure.getInt(context.contentResolver, DALTONIZER_ENABLED, 0) == 1

fun setZenRuleGrayscale(context: Context, on: Boolean): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return "Needs API 35, this phone is ${Build.VERSION.SDK_INT}."
    if (!hasPolicyAccess(context)) return "Grant Do Not Disturb access first."
    return try {
        val ruleId = applyZenRule(context, on)
        "Rule set to ${if (on) "on" else "off"}. Check the screen.\n" + describeRule(context, ruleId)
    } catch (e: Exception) {
        "Rule failed: ${e.javaClass.simpleName}: ${e.message}"
    }
}

fun setDaltonizerGrayscale(context: Context, on: Boolean): String {
    if (!hasWriteSecureSettings(context)) return "WRITE_SECURE_SETTINGS not granted. See README for the adb command."
    val resolver = context.contentResolver
    Settings.Secure.putInt(resolver, DALTONIZER_MODE, DALTONIZER_MONOCHROMACY)
    Settings.Secure.putInt(resolver, DALTONIZER_ENABLED, if (on) 1 else 0)
    return "Color correction set to ${if (on) "on" else "off"}. Check the screen."
}

private fun applyZenRule(context: Context, on: Boolean): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) error("API 35 only")
    val notificationManager = context.getSystemService(NotificationManager::class.java)
    val ruleId = findOrCreateRuleId(context, notificationManager)
    val state = if (on) Condition.STATE_TRUE else Condition.STATE_FALSE
    notificationManager.setAutomaticZenRuleState(ruleId, Condition(ruleConditionId, RULE_NAME, state))
    return ruleId
}

// Reads the rule back so a silently ignored effect shows up as shouldDisplayGrayscale=false.
private fun describeRule(context: Context, ruleId: String): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return ""
    val notificationManager = context.getSystemService(NotificationManager::class.java)
    val rule = notificationManager.getAutomaticZenRule(ruleId) ?: return "Rule read back: null (rule not found)"
    val state = notificationManager.getAutomaticZenRuleState(ruleId)
    return "Rule read back: enabled=${rule.isEnabled}, state=$state (1 = on, 2 = off), " +
        "filter=${rule.interruptionFilter}, grayscale effect=${rule.deviceEffects?.shouldDisplayGrayscale()}"
}

private fun findOrCreateRuleId(context: Context, notificationManager: NotificationManager): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) error("API 35 only")
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val savedId = prefs.getString(KEY_RULE_ID, null)
    if (savedId != null && notificationManager.getAutomaticZenRule(savedId) != null) return savedId
    val rule = AutomaticZenRule.Builder(RULE_NAME, ruleConditionId)
        .setConfigurationActivity(ComponentName(context, SpikeActivity::class.java))
        .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        .setDeviceEffects(ZenDeviceEffects.Builder().setShouldDisplayGrayscale(true).build())
        .build()
    val newId = notificationManager.addAutomaticZenRule(rule)
    prefs.edit().putString(KEY_RULE_ID, newId).apply()
    return newId
}
