package cn.huacheng.safebaiyun.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.huacheng.safebaiyun.ShortcutActivity
import cn.huacheng.safebaiyun.theme.*
import cn.huacheng.safebaiyun.unlock.DataRepo
import cn.huacheng.safebaiyun.util.ConfigManager
import cn.huacheng.safebaiyun.util.UnlockMode
import cn.huacheng.safebaiyun.util.ShortcutPin
import cn.huacheng.safebaiyun.util.showToast

/**
 * 设置页的「草稿」。
 *
 * 把 15 个并列的 remember 状态收进一个不可变数据类：
 *   · 修改一项 = `draft = draft.copy(x = v)`，不再需要手动维护 hasChanges；
 *   · 是否改动 = 草稿与已保存值直接比较，改回原值会自动变回「未修改」。
 * 默认值在构造时从 [ConfigManager] 读取，因此恢复默认 = 重置存储后重建草稿。
 */
private data class SettingsDraft(
    val unlockTimeout: String = ConfigManager.getUnlockTimeout().toString(),
    val pollInterval: String = ConfigManager.getPollInterval().toString(),
    val resultDelay: String = ConfigManager.getResultDelay().toString(),
    val resetDelay: String = ConfigManager.getResetDelay().toString(),
    val autoPoll: Boolean = ConfigManager.getAutoPollOnStart(),
    val autoScan: Boolean = ConfigManager.getAutoScanEnabled(),
    val scanDuration: String = ConfigManager.getScanDuration().toString(),
    val pollWaitTime: String = ConfigManager.getPollWaitTime().toString(),
    val largeFont: Boolean = ConfigManager.isLargeFont(),
    val unlockVibration: Boolean = ConfigManager.isUnlockVibrationEnabled(),
    val vibrationDuration: String = ConfigManager.getUnlockVibrationDuration().toString(),
    val unlockRecord: Boolean = ConfigManager.isUnlockRecordEnabled(),
    val autoExit: Boolean = ConfigManager.isAutoExitEnabled(),
    val unlockMode: UnlockMode = ConfigManager.getUnlockMode()
)

/** 草稿里所有数值项解析后的结果 */
private data class SettingsNumbers(
    val unlockTimeout: Long,
    val pollInterval: Long,
    val resultDelay: Long,
    val resetDelay: Long,
    val scanDuration: Long,
    val pollWaitTime: Long,
    val vibrationDuration: Long
) {
    /** 与原有校验规则完全一致 */
    fun inValidRange(): Boolean =
        unlockTimeout >= 1000 &&
                pollInterval >= 50 &&
                resultDelay >= 100 &&
                resetDelay >= 100 &&
                pollWaitTime >= 100 &&
                scanDuration in 500..3000 &&
                vibrationDuration in 1..5000
}

/** 解析失败（空串 / 非数字）返回 null，由调用方提示「请输入有效的数字」 */
private fun SettingsDraft.toNumbers(): SettingsNumbers? {
    val timeout = unlockTimeout.toLongOrNull() ?: return null
    val interval = pollInterval.toLongOrNull() ?: return null
    val result = resultDelay.toLongOrNull() ?: return null
    val reset = resetDelay.toLongOrNull() ?: return null
    val scan = scanDuration.toLongOrNull() ?: return null
    val wait = pollWaitTime.toLongOrNull() ?: return null
    val vibration = vibrationDuration.toLongOrNull() ?: return null

    return SettingsNumbers(
        unlockTimeout = timeout,
        pollInterval = interval,
        resultDelay = result,
        resetDelay = reset,
        scanDuration = scan,
        pollWaitTime = wait,
        vibrationDuration = vibration
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsView(navController: NavController) {
    var draft by remember { mutableStateOf(SettingsDraft()) }
    var savedDraft by remember { mutableStateOf(draft) }
    val hasChanges = draft != savedDraft

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column {
            SettingsTopBar(
                hasChanges = hasChanges,
                onBack = { navController.popBackStack() },
                onSave = {
                    val numbers = draft.toNumbers()
                    if (numbers == null) {
                        showToast("请输入有效的数字")
                        return@SettingsTopBar
                    }
                    if (!numbers.inValidRange()) {
                        showToast("单次开锁超时不能小于1000ms，其它时间不能小于100ms，单门禁探测时间 500-3000ms，震动时长 1-5000ms")
                        return@SettingsTopBar
                    }

                    ConfigManager.setUnlockTimeout(numbers.unlockTimeout)
                    ConfigManager.setPollInterval(numbers.pollInterval)
                    ConfigManager.setResultDelay(numbers.resultDelay)
                    ConfigManager.setResetDelay(numbers.resetDelay)
                    ConfigManager.setPollWaitTime(numbers.pollWaitTime)
                    ConfigManager.setScanDuration(numbers.scanDuration)
                    ConfigManager.setUnlockVibrationDuration(numbers.vibrationDuration)
                    ConfigManager.setAutoPollOnStart(draft.autoPoll)
                    ConfigManager.setAutoScanEnabled(draft.autoScan)
                    ConfigManager.setLargeFont(draft.largeFont)
                    ConfigManager.setUnlockVibrationEnabled(draft.unlockVibration)
                    ConfigManager.setUnlockRecordEnabled(draft.unlockRecord)
                    ConfigManager.setAutoExitEnabled(draft.autoExit)
                    ConfigManager.setUnlockMode(draft.unlockMode)

                    savedDraft = draft
                    showToast("✅ 设置已保存，重启应用后生效")
                },
                onRestore = {
                    // 清空存储后重建草稿：所有 getter 都带默认值兜底，读到的即是默认值
                    ConfigManager.resetToDefaults()
                    draft = SettingsDraft().also { savedDraft = it }
                    ThemeModeState.resetToDefault()
                    showToast("已恢复默认设置")
                }
            )

            // 使用 LazyColumn 替代 Column + verticalScroll：
            // 设置项较多且含多个 OutlinedTextField / Switch，普通 Column 会一次性
            // 组合并测量全部卡片，debug 包滚动时明显掉帧。LazyColumn 按需组合、
            // 复用子项，配合稳定 key 可消除上下拖动时的卡顿。
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "top_spacer") { Spacer(modifier = Modifier.height(4.dp)) }

                item(key = "shortcut") { ShortcutCreatorCard() }

                item(key = "info") { InfoCard() }

                item(key = "theme") {
                    SegmentCard(
                        icon = Icons.Default.Palette,
                        title = "文字背景颜色",
                        description = "选择背景的明暗风格，切换后立即生效",
                        options = listOf(
                            SegmentOption(
                                icon = Icons.Default.BrightnessAuto,
                                label = "跟随系统",
                                selected = ThemeModeState.mode == ThemeMode.SYSTEM,
                                onClick = { ThemeModeState.select(ThemeMode.SYSTEM) }
                            ),
                            SegmentOption(
                                icon = Icons.Default.LightMode,
                                label = "浅色",
                                selected = ThemeModeState.mode == ThemeMode.LIGHT,
                                onClick = { ThemeModeState.select(ThemeMode.LIGHT) }
                            ),
                            SegmentOption(
                                icon = Icons.Default.DarkMode,
                                label = "深色",
                                selected = ThemeModeState.mode == ThemeMode.DARK,
                                onClick = { ThemeModeState.select(ThemeMode.DARK) }
                            )
                        )
                    )
                }

                item(key = "unlock_mode") {
                    SegmentCard(
                        icon = Icons.Default.Bolt,
                        title = "一键开锁模式",
                        description = "轮询：逐个尝试门禁；并发：勾选的门禁同时尝试开锁",
                        options = listOf(
                            SegmentOption(
                                icon = Icons.Default.Repeat,
                                label = "轮询",
                                selected = draft.unlockMode == UnlockMode.POLLING,
                                onClick = { draft = draft.copy(unlockMode = UnlockMode.POLLING) }
                            ),
                            SegmentOption(
                                icon = Icons.Default.Bolt,
                                label = "并发",
                                selected = draft.unlockMode == UnlockMode.CONCURRENT,
                                onClick = { draft = draft.copy(unlockMode = UnlockMode.CONCURRENT) }
                            )
                        )
                    )
                }

                item(key = "large_font") {
                    SettingsSwitchCard(
                        icon = Icons.Default.FormatSize,
                        title = "大字体模式",
                        description = "放大界面文字，方便阅读",
                        checked = draft.largeFont,
                        onCheckedChange = { draft = draft.copy(largeFont = it) }
                    )
                }

                item(key = "vibration") {
                    SettingsSwitchCard(
                        icon = Icons.Default.Vibration,
                        title = "开锁成功震动",
                        description = "开门成功后手机震动提示",
                        checked = draft.unlockVibration,
                        onCheckedChange = { draft = draft.copy(unlockVibration = it) }
                    )
                }

                item(key = "vibration_duration") {
                    ConfigItem(
                        label = "震动时长",
                        description = "开锁成功后手机震动的持续时间，关闭震动后此项不会生效",
                        value = draft.vibrationDuration,
                        onValueChange = { draft = draft.copy(vibrationDuration = it) },
                        defaultValue = ConfigManager.getDefaultUnlockVibrationDuration().toString(),
                        unit = "毫秒"
                    )
                }

                item(key = "unlock_record") {
                    SettingsSwitchCard(
                        icon = Icons.Default.History,
                        title = "开锁记录",
                        description = "记录开锁成功、失败、时间和耗时",
                        checked = draft.unlockRecord,
                        onCheckedChange = { draft = draft.copy(unlockRecord = it) }
                    )
                }

                item(key = "auto_exit") {
                    SettingsSwitchCard(
                        icon = Icons.Default.ExitToApp,
                        title = "开锁成功后自动退出",
                        description = "解锁成功后自动关闭应用，从快捷方式或小部件开门时无需手动返回",
                        checked = draft.autoExit,
                        onCheckedChange = { draft = draft.copy(autoExit = it) }
                    )
                }

                item(key = "auto_poll") {
                    SettingsSwitchCard(
                        icon = Icons.Default.Refresh,
                        title = "打开软件自动开锁",
                        description = "启动应用后自动执行一键开锁",
                        checked = draft.autoPoll,
                        onCheckedChange = { draft = draft.copy(autoPoll = it) }
                    )
                }

                item(key = "auto_scan") {
                    SettingsSwitchCard(
                        icon = Icons.Default.BluetoothSearching,
                        title = "开锁前探测附近门禁",
                        description = "开锁前按顺序探测已勾选的门禁，命中后优先开锁",
                        checked = draft.autoScan,
                        onCheckedChange = { draft = draft.copy(autoScan = it) }
                    )
                }

                item(key = "scan_duration") {
                    ConfigItem(
                        label = "单个门禁探测时长",
                        description = "开锁前探测每个门禁的最长时间，发现后立即尝试开锁",
                        value = draft.scanDuration,
                        onValueChange = { draft = draft.copy(scanDuration = it) },
                        defaultValue = ConfigManager.getDefaultScanDuration().toString(),
                        unit = "毫秒"
                    )
                }

                item(key = "poll_wait_time") {
                    ConfigItem(
                        label = "等待蓝牙连接时间",
                        description = "开锁时等待手机与门禁建立蓝牙连接的最长时间",
                        value = draft.pollWaitTime,
                        onValueChange = { draft = draft.copy(pollWaitTime = it) },
                        defaultValue = ConfigManager.getDefaultPollWaitTime().toString(),
                        unit = "毫秒"
                    )
                }

                item(key = "unlock_timeout") {
                    ConfigItem(
                        label = "单次开锁超时时间",
                        description = "一次开锁操作允许的最长时间，超时则判定失败",
                        value = draft.unlockTimeout,
                        onValueChange = { draft = draft.copy(unlockTimeout = it) },
                        defaultValue = ConfigManager.getDefaultUnlockTimeout().toString(),
                        unit = "毫秒"
                    )
                }

                item(key = "poll_interval") {
                    ConfigItem(
                        label = "门禁切换等待时间",
                        description = "探测或开锁时，切换到下一个门禁前等待的时间",
                        value = draft.pollInterval,
                        onValueChange = { draft = draft.copy(pollInterval = it) },
                        defaultValue = ConfigManager.getDefaultPollInterval().toString(),
                        unit = "毫秒"
                    )
                }

                item(key = "result_delay") {
                    ConfigItem(
                        label = "开锁结果显示时间",
                        description = "开锁完成后，成功或失败状态显示的时间",
                        value = draft.resultDelay,
                        onValueChange = { draft = draft.copy(resultDelay = it) },
                        defaultValue = ConfigManager.getDefaultResultDelay().toString(),
                        unit = "毫秒"
                    )
                }

                item(key = "reset_delay") {
                    ConfigItem(
                        label = "状态恢复时间",
                        description = "显示开锁结果后，自动恢复到空闲状态的时间",
                        value = draft.resetDelay,
                        onValueChange = { draft = draft.copy(resetDelay = it) },
                        defaultValue = ConfigManager.getDefaultResetDelay().toString(),
                        unit = "毫秒"
                    )
                }

                item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTopBar(
    hasChanges: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onRestore: () -> Unit
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(ColorOSGradientStart, ColorOSGradientEnd)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "设置",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        actions = {
            TextButton(
                onClick = onSave,
                enabled = hasChanges,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    "保存",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (hasChanges) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }

            IconButton(
                onClick = onRestore,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.Restore,
                    contentDescription = "恢复默认",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        )
    )
}

// ============================================================
//  通用小组件：卡片容器 / 图标徽标 / 标题副标题
//  设置页里每张卡片都是「徽标 + 标题 + 说明」的同一套排版，
//  抽出来避免每个卡片重复写 Box + clip + background + Icon。
// ============================================================

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), content = content)
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    tint: Color,
    badgeSize: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    corner: Dp = 10.dp
) {
    Box(
        modifier = Modifier
            .size(badgeSize)
            .clip(RoundedCornerShape(corner))
            .background(tint.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun CardTexts(title: String, description: String) {
    Column {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = description,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ShortcutCreatorCard() {
    val context = LocalContext.current
    val doors = remember { DataRepo.getDoors() }

    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Default.AddToHomeScreen, tint = ColorOSPrimary)
            Spacer(modifier = Modifier.width(10.dp))
            CardTexts(
                title = "桌面快捷方式",
                description = "在桌面创建快捷图标，一键直达开锁或指定门禁"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                ShortcutPin.pinShortcut(context, ShortcutActivity.ALL_DOORS_ID, "一键开锁")
            },
            modifier = Modifier.fillMaxWidth().height(40.dp),
            shape = RoundedCornerShape(percent = 50),
            colors = ButtonDefaults.buttonColors(
                containerColor = ColorOSPrimary,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("创建「一键开锁」快捷方式", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }

        if (doors.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "为以下门禁创建快捷方式：",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            doors.forEach { door ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.DoorFront,
                        contentDescription = null,
                        tint = ColorOSPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        door.name,
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = {
                            ShortcutPin.pinShortcut(context, door.id, door.name)
                        },
                        // 与门禁「开锁」按钮、主界面「一键开锁」按钮统一为 ColorOSPrimary（蓝紫）
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(percent = 50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ColorOSPrimary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("创建", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "暂无门禁，请先在「门禁管理」中添加。",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(ColorOSGradientStart, ColorOSGradientEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    "设置",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "调整以下参数可以优化开锁体验",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchCard(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    SettingsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconBadge(icon = icon, tint = ColorOSPrimary)
                Spacer(modifier = Modifier.width(10.dp))
                CardTexts(title = title, description = description)
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    // 与「开锁成功震动」开关统一为 ColorOSPrimary，避免同屏两个开关颜色不一致
                    checkedTrackColor = ColorOSPrimary,
                    checkedThumbColor = Color.White
                )
            )
        }
    }
}

@Composable
private fun ConfigItem(
    label: String,
    description: String,
    value: String,
    onValueChange: (String) -> Unit,
    defaultValue: String,
    unit: String
) {
    SettingsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(
                icon = Icons.Default.Timer,
                tint = ColorOSSecondary,
                badgeSize = 32.dp,
                iconSize = 16.dp,
                corner = 8.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                CardTexts(title = label, description = description)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("数值", fontSize = 12.sp) },
                trailingIcon = {
                    Text(
                        unit,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                shape = RoundedCornerShape(12.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ColorOSPrimary,
                    focusedLabelColor = ColorOSPrimary,
                    cursorColor = ColorOSPrimary
                )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                "默认: $defaultValue",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

// ============================================================
//  分段选择卡片（主题 / 开锁模式共用）
//  原来两张卡片 + 两个 Item 组件是几乎逐行相同的四份代码，这里合并为一份。
// ============================================================

private data class SegmentOption(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun SegmentCard(
    icon: ImageVector,
    title: String,
    description: String,
    options: List<SegmentOption>
) {
    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, tint = ColorOSPrimary)
            Spacer(modifier = Modifier.width(10.dp))
            CardTexts(title = title, description = description)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                SegmentItem(option = option, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SegmentItem(option: SegmentOption, modifier: Modifier = Modifier) {
    val containerColor = if (option.selected) ColorOSPrimary else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (option.selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .clickable(onClick = option.onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = option.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = option.label,
            fontSize = 12.sp,
            fontWeight = if (option.selected) FontWeight.Medium else FontWeight.Normal,
            color = contentColor
        )
    }
}
