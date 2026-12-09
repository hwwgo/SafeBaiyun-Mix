package cn.huacheng.safebaiyun.util

import android.content.Context
import android.content.SharedPreferences

/**
 * 一键开锁模式。
 *
 * - [POLLING]：默认模式，勾选的门禁一个挨着一个尝试（原逻辑，保持不变）。
 * - [CONCURRENT]：并发模式，勾选的门禁同时发起开锁尝试（例如勾选两个，两个同时开）。
 */
enum class UnlockMode {
    POLLING,
    CONCURRENT
}

object ConfigManager {

    private lateinit var prefs: SharedPreferences

    private const val PREFS_NAME = "app_config"

    private const val KEY_UNLOCK_TIMEOUT = "unlock_timeout"
    private const val KEY_POLL_INTERVAL = "poll_interval"
    private const val KEY_RESULT_DELAY = "result_delay"
    private const val KEY_RESET_DELAY = "reset_delay"
    private const val KEY_AUTO_POLL = "auto_poll"
    private const val KEY_AUTO_SCAN = "auto_scan"
    private const val KEY_SCAN_DURATION = "scan_duration"
    private const val KEY_POLL_WAIT_TIME = "poll_wait_time"
    private const val KEY_LARGE_FONT = "large_font"
    private const val KEY_UNLOCK_VIBRATION = "unlock_vibration"
    private const val KEY_UNLOCK_VIBRATION_DURATION = "unlock_vibration_duration"
    private const val KEY_UNLOCK_RECORD = "unlock_record"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_AUTO_EXIT = "auto_exit"
    private const val KEY_UNLOCK_MODE = "unlock_mode"

    // 默认值
    private const val DEFAULT_UNLOCK_TIMEOUT = 2000L
    private const val DEFAULT_POLL_INTERVAL = 100L   // 门禁切换间隔（探测/轮询共用）
    private const val DEFAULT_RESULT_DELAY = 1000L
    private const val DEFAULT_RESET_DELAY = 1000L
    private const val DEFAULT_AUTO_POLL = false
    private const val DEFAULT_AUTO_SCAN = true
    private const val DEFAULT_SCAN_DURATION = 2000L   // 单个门禁探测时长
    private const val DEFAULT_POLL_WAIT_TIME = 5000L
    private const val DEFAULT_LARGE_FONT = false
    private const val DEFAULT_UNLOCK_VIBRATION = true
    private const val DEFAULT_UNLOCK_VIBRATION_DURATION = 150L
    private const val DEFAULT_UNLOCK_RECORD = true
    private const val DEFAULT_THEME_MODE = 2   // 2 = 深色（ThemeMode.DARK.ordinal），保持历史行为
    private const val DEFAULT_AUTO_EXIT = false
    private const val DEFAULT_UNLOCK_MODE = 0   // 0 = 轮询(UnlockMode.POLLING.ordinal)；1 = 并发

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    // ---------- 读写辅助：同一套模板，避免每个配置项重复三行样板 ----------
    private fun long(key: String, default: Long): Long = prefs.getLong(key, default)
    private fun boolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    private fun int(key: String, default: Int): Int = prefs.getInt(key, default)

    private inline fun write(block: SharedPreferences.Editor.() -> Unit) {
        val editor = prefs.edit()
        editor.block()
        editor.apply()
    }

    // ---------- 解锁超时 ----------
    fun getUnlockTimeout(): Long = long(KEY_UNLOCK_TIMEOUT, DEFAULT_UNLOCK_TIMEOUT)
    fun setUnlockTimeout(value: Long) = write { putLong(KEY_UNLOCK_TIMEOUT, value) }
    fun getDefaultUnlockTimeout(): Long = DEFAULT_UNLOCK_TIMEOUT

    // ---------- 门禁切换间隔（探测/轮询共用） ----------
    fun getPollInterval(): Long = long(KEY_POLL_INTERVAL, DEFAULT_POLL_INTERVAL)
    fun setPollInterval(value: Long) = write { putLong(KEY_POLL_INTERVAL, value) }
    fun getDefaultPollInterval(): Long = DEFAULT_POLL_INTERVAL

    // ---------- 结果展示延迟 ----------
    fun getResultDelay(): Long = long(KEY_RESULT_DELAY, DEFAULT_RESULT_DELAY)
    fun setResultDelay(value: Long) = write { putLong(KEY_RESULT_DELAY, value) }
    fun getDefaultResultDelay(): Long = DEFAULT_RESULT_DELAY

    // ---------- 状态复位延迟 ----------
    fun getResetDelay(): Long = long(KEY_RESET_DELAY, DEFAULT_RESET_DELAY)
    fun setResetDelay(value: Long) = write { putLong(KEY_RESET_DELAY, value) }
    fun getDefaultResetDelay(): Long = DEFAULT_RESET_DELAY

    // ---------- 自动轮询 ----------
    fun getAutoPollOnStart(): Boolean = boolean(KEY_AUTO_POLL, DEFAULT_AUTO_POLL)
    fun setAutoPollOnStart(value: Boolean) = write { putBoolean(KEY_AUTO_POLL, value) }
    fun getDefaultAutoPoll(): Boolean = DEFAULT_AUTO_POLL

    // ---------- 自动扫描门禁 ----------
    fun getAutoScanEnabled(): Boolean = boolean(KEY_AUTO_SCAN, DEFAULT_AUTO_SCAN)
    fun setAutoScanEnabled(value: Boolean) = write { putBoolean(KEY_AUTO_SCAN, value) }
    fun getDefaultAutoScanEnabled(): Boolean = DEFAULT_AUTO_SCAN

    // ---------- 单个门禁探测时长 ----------
    fun getScanDuration(): Long = long(KEY_SCAN_DURATION, DEFAULT_SCAN_DURATION)
    fun setScanDuration(value: Long) = write { putLong(KEY_SCAN_DURATION, value) }
    fun getDefaultScanDuration(): Long = DEFAULT_SCAN_DURATION

    // ---------- 轮询等待时间 ----------
    fun getPollWaitTime(): Long = long(KEY_POLL_WAIT_TIME, DEFAULT_POLL_WAIT_TIME)
    fun setPollWaitTime(value: Long) = write { putLong(KEY_POLL_WAIT_TIME, value) }
    fun getDefaultPollWaitTime(): Long = DEFAULT_POLL_WAIT_TIME

    // ---------- 大字体模式 ----------
    fun isLargeFont(): Boolean = boolean(KEY_LARGE_FONT, DEFAULT_LARGE_FONT)
    fun setLargeFont(value: Boolean) = write { putBoolean(KEY_LARGE_FONT, value) }
    fun getDefaultLargeFont(): Boolean = DEFAULT_LARGE_FONT

    // ---------- 开锁成功震动 ----------
    fun isUnlockVibrationEnabled(): Boolean = boolean(KEY_UNLOCK_VIBRATION, DEFAULT_UNLOCK_VIBRATION)
    fun setUnlockVibrationEnabled(value: Boolean) = write { putBoolean(KEY_UNLOCK_VIBRATION, value) }
    fun getDefaultUnlockVibrationEnabled(): Boolean = DEFAULT_UNLOCK_VIBRATION

    fun getUnlockVibrationDuration(): Long = long(KEY_UNLOCK_VIBRATION_DURATION, DEFAULT_UNLOCK_VIBRATION_DURATION)
    fun setUnlockVibrationDuration(value: Long) = write { putLong(KEY_UNLOCK_VIBRATION_DURATION, value) }
    fun getDefaultUnlockVibrationDuration(): Long = DEFAULT_UNLOCK_VIBRATION_DURATION

    // ---------- 开锁记录 ----------
    fun isUnlockRecordEnabled(): Boolean = boolean(KEY_UNLOCK_RECORD, DEFAULT_UNLOCK_RECORD)
    fun setUnlockRecordEnabled(value: Boolean) = write { putBoolean(KEY_UNLOCK_RECORD, value) }
    fun getDefaultUnlockRecordEnabled(): Boolean = DEFAULT_UNLOCK_RECORD

    // ---------- 背景明暗模式（ThemeMode.ordinal：0=跟随系统 1=浅色 2=深色） ----------
    fun getThemeMode(): Int = int(KEY_THEME_MODE, DEFAULT_THEME_MODE)
    fun setThemeMode(value: Int) = write { putInt(KEY_THEME_MODE, value) }
    fun getDefaultThemeMode(): Int = DEFAULT_THEME_MODE

    // ---------- 开锁成功后自动退出 ----------
    fun isAutoExitEnabled(): Boolean = boolean(KEY_AUTO_EXIT, DEFAULT_AUTO_EXIT)
    fun setAutoExitEnabled(value: Boolean) = write { putBoolean(KEY_AUTO_EXIT, value) }
    fun getDefaultAutoExitEnabled(): Boolean = DEFAULT_AUTO_EXIT

    // ---------- 一键开锁模式（轮询 / 并发） ----------
    fun getUnlockMode(): UnlockMode =
        if (int(KEY_UNLOCK_MODE, DEFAULT_UNLOCK_MODE) == UnlockMode.CONCURRENT.ordinal) {
            UnlockMode.CONCURRENT
        } else {
            UnlockMode.POLLING
        }

    fun setUnlockMode(mode: UnlockMode) = write { putInt(KEY_UNLOCK_MODE, mode.ordinal) }
    fun getDefaultUnlockMode(): UnlockMode = UnlockMode.POLLING

    // ---------- 恢复默认 ----------
    /**
     * 直接清空存储：所有 get 方法都以 DEFAULT_* 作为兜底值，
     * 清空后读到的即是默认值，无需逐项重写 15 个键。
     */
    fun resetToDefaults() = write { clear() }
}
