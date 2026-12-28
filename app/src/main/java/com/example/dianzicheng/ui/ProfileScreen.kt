package com.example.dianzicheng.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.example.dianzicheng.data.local.AppLogger
import com.example.dianzicheng.domain.BodyAlgorithmType
import com.example.dianzicheng.domain.ScaleModel
import com.example.dianzicheng.domain.FamilyMember
import com.example.dianzicheng.domain.Sex
import com.example.dianzicheng.domain.RefreshSpeed
import com.example.dianzicheng.domain.WeightFormatter
import com.example.dianzicheng.domain.WeightUnit
import com.example.dianzicheng.ui.components.HyperCard
import com.example.dianzicheng.ui.components.HyperEmptyState
import com.example.dianzicheng.ui.components.HyperIconButton
import com.example.dianzicheng.ui.components.GlassSelectRow
import com.example.dianzicheng.ui.components.LocalPageBackdrop
import com.example.dianzicheng.ui.components.glassDialogSurfaceForApp
import com.example.dianzicheng.ui.components.HyperPageHeader
import com.example.dianzicheng.ui.components.HyperPill
import com.example.dianzicheng.ui.components.HyperSectionTitle
import com.example.dianzicheng.ui.theme.hyperPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「我的」页面：成员管理、数据同步、云端备份与应用设置。
 * 全部使用 Miuix 组件与澎湃 OS 4 卡片分组样式。
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier,
    onNavigateToPairing: () -> Unit = {},
    // 解绑设备回调：由外层注入「断开蓝牙连接 + 复位状态 + 清 MAC」的完整逻辑（ScaleViewModel.forgetDevice）。
    // 不能只用 viewModel.resetPairing()（仅清 DataStore），否则蓝牙链路仍在跑，偶发闪退。
    onResetPairing: () -> Unit = {}
) {
    val context = LocalContext.current
    val members by viewModel.members.collectAsState()
    val healthConnectEnabled by viewModel.healthConnectEnabled.collectAsState()
    val webdavUrl by viewModel.webdavUrl.collectAsState()
    val webdavUsername by viewModel.webdavUsername.collectAsState()
    val webdavPassword by viewModel.webdavPassword.collectAsState()
    val lastBackupTime by viewModel.lastBackupTime.collectAsState()
    val isOperating by viewModel.isOperating.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val syncProgress by viewModel.syncProgress.collectAsState()
    val memberConflicts by viewModel.memberConflicts.collectAsState()
    val logEntries by viewModel.logEntries.collectAsState()
    val pairedMac by viewModel.pairedMac.collectAsState()
    val pairedDeviceName by viewModel.pairedDeviceName.collectAsState()
    val selectedBodyAlgorithm by viewModel.selectedBodyAlgorithm.collectAsState()
    val selectedScaleModel by viewModel.selectedScaleModel.collectAsState()
    val weightUnit by viewModel.weightUnit.collectAsState()
    val refreshSpeed by viewModel.refreshSpeed.collectAsState()

    val zeppLifeSyncEnabled by viewModel.zeppLifeSyncEnabled.collectAsState()
    val zeppLifeAccount by viewModel.zeppLifeAccount.collectAsState()
    val zeppLifePassword by viewModel.zeppLifePassword.collectAsState()
    val zeppLifeAppToken by viewModel.zeppLifeAppToken.collectAsState()
    val zeppLifeUserId by viewModel.zeppLifeUserId.collectAsState()
    val miFitSyncEnabled by viewModel.miFitSyncEnabled.collectAsState()
    val miFitCredentials by viewModel.miFitCredentials.collectAsState()
    val miFitLoginStep by viewModel.miFitLoginStep.collectAsState()
    val miFitAccount by viewModel.miFitAccount.collectAsState()
    val miFitNickname by viewModel.miFitNickname.collectAsState()
    val miFitAvatarBase64 by viewModel.miFitAvatarBase64.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    var pendingBatchSyncAfterPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.isNotEmpty()) {
            Toast.makeText(context, "已获得系统健康权限", Toast.LENGTH_SHORT).show()
            if (pendingBatchSyncAfterPermission) {
                pendingBatchSyncAfterPermission = false
                viewModel.batchSyncToHealthConnect()
            }
        } else {
            pendingBatchSyncAfterPermission = false
            Toast.makeText(context, "未获得健康读写权限", Toast.LENGTH_SHORT).show()
        }
    }

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    // SAF 文件选择器：无需存储权限，导出文件由用户决定保存位置
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportLocalBackup(uri)
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    ProfileContent(
        members = members,
        onAddMember = { name, sex, height, birth, weight -> viewModel.addMember(name, sex, height, birth, weight) },
        onDeleteMember = { viewModel.deleteMember(it) },
        onUpdateMember = { viewModel.updateMember(it) },
        onRecalculateHistory = { viewModel.recalculateAllHistory() },
        onResetPairing = {
            // 优先走外层注入的完整解绑（断开 BLE + 复位状态 + 清 MAC）；
            // 未提供时兜底仍清 DataStore，避免缓存残留。
            onResetPairing()
            viewModel.resetPairing()
        },
        onNavigateToPairing = onNavigateToPairing,
        pairedMac = pairedMac,
        pairedDeviceName = pairedDeviceName,
        selectedBodyAlgorithm = selectedBodyAlgorithm,
        onSelectBodyAlgorithm = { viewModel.selectBodyAlgorithm(it) },
        selectedScaleModel = selectedScaleModel,
        onSelectScaleModel = { viewModel.selectScaleModel(it) },
        weightUnit = weightUnit,
        onSelectWeightUnit = { viewModel.selectWeightUnit(it) },
        refreshSpeed = refreshSpeed,
        onSelectRefreshSpeed = { viewModel.selectRefreshSpeed(it) },
        healthConnectEnabled = healthConnectEnabled,
        onToggleHealthConnect = { enabled ->
            viewModel.setHealthConnectEnabled(enabled)
            if (enabled && viewModel.isHealthConnectAvailable()) {
                permissionLauncher.launch(
                    com.example.dianzicheng.data.health.HealthConnectManager.ALL_PERMISSIONS
                )
            }
        },
        onRequestHealthConnectPermissions = {
            if (viewModel.isHealthConnectAvailable()) {
                permissionLauncher.launch(
                    com.example.dianzicheng.data.health.HealthConnectManager.ALL_PERMISSIONS
                )
            } else {
                Toast.makeText(context, "当前设备不支持或未安装 Health Connect", Toast.LENGTH_SHORT).show()
            }
        },
        onBatchSyncToHealthConnect = {
            coroutineScope.launch {
                if (viewModel.isHealthConnectAvailable() && !viewModel.hasAllHealthConnectWritePermissions()) {
                    pendingBatchSyncAfterPermission = true
                    permissionLauncher.launch(
                        com.example.dianzicheng.data.health.HealthConnectManager.ALL_PERMISSIONS
                    )
                } else {
                    viewModel.batchSyncToHealthConnect()
                }
            }
        },
        syncProgress = syncProgress,
        zeppLifeSyncEnabled = zeppLifeSyncEnabled,
        onToggleZeppLifeSync = { viewModel.toggleZeppLifeSync(it) },
        zeppLifeAccount = zeppLifeAccount,
        zeppLifePassword = zeppLifePassword,
        zeppLifeAppToken = zeppLifeAppToken,
        zeppLifeUserId = zeppLifeUserId,
        onSaveZeppLifeConfig = { acc, pass, token, uid ->
            viewModel.saveZeppLifeConfig(acc, pass, token, uid)
        },
        onTestZeppLifeConnection = { acc, pass, token, uid, onResult ->
            viewModel.testZeppLifeConnection(acc, pass, token, uid, onResult)
        },
        onSyncLatestToZeppLife = { viewModel.syncLatestToZeppLife() },
        miFitSyncEnabled = miFitSyncEnabled,
        onToggleMiFitSync = { viewModel.toggleMiFitSync(it) },
        miFitConfigured = miFitCredentials.isUsable,
        miFitAccount = miFitAccount,
        miFitNickname = miFitNickname,
        miFitAvatarBase64 = miFitAvatarBase64,
        onRefreshMiFitProfile = { viewModel.refreshMiFitProfile() },
        onLogoutMiFit = { viewModel.logoutMiFit() },
        miFitLoginStep = miFitLoginStep,
        onLoginMiFit = { acc, pass -> viewModel.loginMiFit(acc, pass) },
        onSubmitMiFitCaptcha = { code, ick -> viewModel.submitMiFitCaptcha(code, ick) },
        onRefreshMiFitCaptcha = { viewModel.refreshMiFitCaptcha() },
        onVerifyMiFitOtp = { code -> viewModel.verifyMiFitOtp(code) },
        onResendMiFitOtp = { viewModel.resendMiFitOtp() },
        onResetMiFitLogin = { viewModel.resetMiFitLogin() },
        onSyncLatestToMiFit = { viewModel.syncLatestToMiFit() },
        webdavUrl = webdavUrl,
        webdavUsername = webdavUsername,
        webdavPassword = webdavPassword,
        lastBackupTime = lastBackupTime,
        onSaveWebdavConfig = { url, user, pass -> viewModel.saveWebdavConfig(url, user, pass) },
        onTestWebdavConnection = { url, user, pass -> viewModel.testWebdavConnection(url, user, pass) },
        onBackupData = { viewModel.backupData() },
        onRestoreData = { viewModel.restoreData() },
        onExportLocalBackup = {
            val name = "scale-backup-${SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())}.json"
            exportBackupLauncher.launch(name)
        },
        onImportLocalBackup = {
            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        },
        isOperating = isOperating,
        logEntries = logEntries,
        onClearLogs = { viewModel.clearLogs() },
        onShareLogs = {
            val text = viewModel.exportLogsText()
            try {
                // 生成为 txt 文件再通过 FileProvider 分享，方便微信/QQ/邮件以附件形式发送
                val dir = java.io.File(context.cacheDir, "log_share").apply { mkdirs() }
                val fileName = "体脂秤-运行日志-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())}.txt"
                val file = java.io.File(dir, fileName)
                file.writeText(text, Charsets.UTF_8)
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", file
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, fileName)
                    // 同时带上纯文本，兼容只支持文本分享的目标应用
                    putExtra(Intent.EXTRA_TEXT, text)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "分享运行日志"))
            } catch (e: Exception) {
                AppLogger.e("ProfileScreen", "导出日志文件失败: ${e.message}")
                Toast.makeText(context, "日志导出失败：${e.message}", Toast.LENGTH_LONG).show()
            }
        },
        modifier = modifier
    )

    pendingImportUri?.let { uri ->
        ConfirmDialog(
            title = "导入备份文件",
            summary = "同名成员合并、相同记录 ID 覆盖，单位与算法设置一并恢复，不删除现有数据",
            confirmText = "导入",
            onConfirm = {
                pendingImportUri = null
                viewModel.importLocalBackup(uri)
            },
            onDismiss = { pendingImportUri = null }
        )
    }

    if (memberConflicts.isNotEmpty()) {
        MemberConflictDialog(
            conflicts = memberConflicts,
            onUseLocal = { viewModel.confirmRestoreWithChoice(useCloudMemberInfo = false) },
            onUseCloud = { viewModel.confirmRestoreWithChoice(useCloudMemberInfo = true) },
            onDismiss = { viewModel.dismissRestoreConflict() }
        )
    }
}

/** 云端恢复前的同名成员基础信息冲突确认弹窗：让用户选择采用本地还是云端资料。 */
@Composable
private fun MemberConflictDialog(
    conflicts: List<com.example.dianzicheng.data.backup.MemberInfoConflict>,
    onUseLocal: () -> Unit,
    onUseCloud: () -> Unit,
    onDismiss: () -> Unit
) {
    fun ageText(age: Int) = if (age > 0) "${age}岁" else "未知"
    OverlayDialog(
        show = true,
        title = "成员资料冲突",
        summary = "同名成员身高、年龄或性别不一致，选择采用哪份资料 · 测量记录仍合并导入",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            conflicts.take(5).forEach { c ->
                Text(
                    text = "${c.name}：本地 ${c.localHeightCm.toInt()}cm·${ageText(c.localAge)}·${if (c.localSex == com.example.dianzicheng.domain.Sex.MALE) "男" else "女"}  /  云端 ${c.cloudHeightCm.toInt()}cm·${ageText(c.cloudAge)}·${if (c.cloudSex == com.example.dianzicheng.domain.Sex.MALE) "男" else "女"}",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(6.dp))
            }
            if (conflicts.size > 5) {
                Text("另有 ${conflicts.size - 5} 位成员…", fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onUseLocal,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
                ) { Text("用本地", fontSize = 15.sp) }
                Button(
                    onClick = onUseCloud,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) { Text("用云端", fontSize = 15.sp) }
            }
            Spacer(Modifier.height(8.dp))
            Text("取消即放弃本次恢复", fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.clickable(onClick = onDismiss))
        }
    }
}

@Composable
fun ProfileContent(
    members: List<FamilyMember>,
    onAddMember: (String, Sex, Double, Long, Double) -> Unit,
    onDeleteMember: (FamilyMember) -> Unit,
    onUpdateMember: (FamilyMember) -> Unit = {},
    onRecalculateHistory: () -> Unit = {},
    onResetPairing: () -> Unit,
    onNavigateToPairing: () -> Unit = onResetPairing,
    pairedMac: String? = null,
    pairedDeviceName: String? = null,
    selectedBodyAlgorithm: BodyAlgorithmType = BodyAlgorithmType.COMMERCIAL,
    onSelectBodyAlgorithm: (BodyAlgorithmType) -> Unit = {},
    selectedScaleModel: ScaleModel = ScaleModel.AUTO,
    onSelectScaleModel: (ScaleModel) -> Unit = {},
    weightUnit: WeightUnit = WeightUnit.KG,
    onSelectWeightUnit: (WeightUnit) -> Unit = {},
    refreshSpeed: RefreshSpeed = RefreshSpeed.NORMAL,
    onSelectRefreshSpeed: (RefreshSpeed) -> Unit = {},
    healthConnectEnabled: Boolean = false,
    onToggleHealthConnect: (Boolean) -> Unit = {},
    onRequestHealthConnectPermissions: () -> Unit = {},
    onBatchSyncToHealthConnect: () -> Unit = {},
    onOpenMiHealth: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    syncProgress: String? = null,
    isMiHealthInstalled: Boolean = false,
    zeppLifeSyncEnabled: Boolean = false,
    onToggleZeppLifeSync: (Boolean) -> Unit = {},
    zeppLifeAccount: String = "",
    zeppLifePassword: String = "",
    zeppLifeAppToken: String = "",
    zeppLifeUserId: String = "",
    onSaveZeppLifeConfig: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onTestZeppLifeConnection: (String, String, String, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onSyncLatestToZeppLife: () -> Unit = {},
    miFitSyncEnabled: Boolean = false,
    onToggleMiFitSync: (Boolean) -> Unit = {},
    miFitConfigured: Boolean = false,
    miFitAccount: String = "",
    miFitNickname: String = "",
    miFitAvatarBase64: String = "",
    onRefreshMiFitProfile: () -> Unit = {},
    onLogoutMiFit: () -> Unit = {},
    miFitLoginStep: com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep =
        com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.None,
    onLoginMiFit: (String, String) -> Unit = { _, _ -> },
    onSubmitMiFitCaptcha: (String, String) -> Unit = { _, _ -> },
    onRefreshMiFitCaptcha: () -> Unit = {},
    onVerifyMiFitOtp: (String) -> Unit = {},
    onResendMiFitOtp: () -> Unit = {},
    onResetMiFitLogin: () -> Unit = {},
    onSyncLatestToMiFit: () -> Unit = {},
    webdavUrl: String = "",
    webdavUsername: String = "",
    webdavPassword: String = "",
    lastBackupTime: Long = 0L,
    onSaveWebdavConfig: (String, String, String) -> Unit = { _, _, _ -> },
    onTestWebdavConnection: (String, String, String) -> Unit = { _, _, _ -> },
    onBackupData: () -> Unit = {},
    onRestoreData: () -> Unit = {},
    onExportLocalBackup: () -> Unit = {},
    onImportLocalBackup: () -> Unit = {},
    isOperating: Boolean = false,
    logEntries: List<AppLogger.LogEntry> = emptyList(),
    onClearLogs: () -> Unit = {},
    onShareLogs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = hyperPalette

    var showAddDialog by remember { mutableStateOf(false) }
    var showWebdavDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var showUnpairConfirmDialog by remember { mutableStateOf(false) }
    var showScaleModelDialog by remember { mutableStateOf(false) }
    var showRecalcConfirm by remember { mutableStateOf(false) }
    var showZeppDialog by remember { mutableStateOf(false) }
    var showMiFitDialog by remember { mutableStateOf(false) }
    var showHealthConnectDialog by remember { mutableStateOf(false) }
    var memberToDelete by remember { mutableStateOf<FamilyMember?>(null) }
    var memberToEdit by remember { mutableStateOf<FamilyMember?>(null) }

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Column(modifier = modifier.fillMaxSize()) {
        HyperPageHeader(
            title = "我的",
            subtitle = "${members.size} 位家庭成员 · 全部数据保存在本机",
            modifier = Modifier.statusBarsPadding(),
            actions = {
                HyperIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "添加成员",
                    onClick = { showAddDialog = true }
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 128.dp)
        ) {
            // 成员
            HyperSectionTitle(text = "成员管理")
            if (members.isEmpty()) {
                HyperCard(modifier = Modifier.fillMaxWidth()) {
                    HyperEmptyState(
                        title = "暂无成员",
                        description = "点击右上角 + 添加家庭成员",
                        icon = Icons.Rounded.Person
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    members.forEach { member ->
                        MemberCard(
                            member = member,
                            unit = weightUnit,
                            onEdit = { memberToEdit = member },
                            onDelete = { memberToDelete = member }
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 数据同步
            HyperSectionTitle(text = "数据同步")
            HyperCard(
                modifier = Modifier.fillMaxWidth(),
                // 不给卡片加纵向内边距：行自身的内边距已经留白，
                // 再加一层会让首/末行的按压底色缩在中间，卡片上下各留一条白边
                contentPadding = PaddingValues(0.dp)
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Rounded.Favorite,
                        accent = palette.accentRed,
                        title = "系统健康 (Health Connect)",
                        summary = if (healthConnectEnabled) "自动同步已开启" else "未开启自动同步",
                        onClick = { showHealthConnectDialog = true }
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.Rounded.CloudSync,
                        accent = palette.accentCyan,
                        title = "Zepp Life 云同步",
                        summary = when {
                            zeppLifeSyncEnabled -> "云端同步已开启"
                            zeppLifeAppToken.isNotBlank() || zeppLifeAccount.isNotBlank() -> "已配置（未开启）"
                            else -> "未配置"
                        },
                        onClick = { showZeppDialog = true }
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.Rounded.CloudSync,
                        accent = palette.accentGreen,
                        title = "小米运动健康同步",
                        summary = when {
                            miFitConfigured && miFitSyncEnabled -> "${miFitNickname.ifBlank { "已登录小米账号" }} · 自动同步已开启"
                            miFitConfigured -> miFitNickname.ifBlank { "已登录小米账号" }
                            else -> "未配置"
                        },
                        onClick = {
                            onRefreshMiFitProfile()
                            showMiFitDialog = true
                        }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // WebDAV
            HyperSectionTitle(text = "WebDAV 云端备份")
            HyperCard(
                modifier = Modifier.fillMaxWidth(),
                // 不给卡片加纵向内边距：行自身的内边距已经留白，
                // 再加一层会让首/末行的按压底色缩在中间，卡片上下各留一条白边
                contentPadding = PaddingValues(0.dp)
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Rounded.Cloud,
                        accent = palette.accentBlue,
                        title = "服务器配置",
                        summary = if (webdavUrl.isBlank()) "未配置" else webdavUrl,
                        onClick = { showWebdavDialog = true }
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.Rounded.CloudUpload,
                        accent = palette.accentGreen,
                        title = "立即备份",
                        summary = if (lastBackupTime > 0) "上次：${dateFormat.format(Date(lastBackupTime))}" else "从未备份",
                        loading = isOperating,
                        onClick = onBackupData
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.Rounded.CloudDownload,
                        accent = palette.accentPurple,
                        title = "从云端恢复",
                        summary = "覆盖本机数据前会二次确认",
                        loading = isOperating,
                        onClick = onRestoreData
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // 本地文件备份
            HyperSectionTitle(text = "本地数据备份")
            HyperCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp)
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Rounded.Download,
                        accent = palette.accentGreen,
                        title = "导出备份文件",
                        summary = "JSON 格式 · 含成员、记录与显示设置，不含账号密码",
                        loading = isOperating,
                        onClick = onExportLocalBackup
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.Rounded.Upload,
                        accent = palette.accentPurple,
                        title = "从文件导入",
                        summary = "合并导入，不会删除现有数据 · 支持旧版 WebDAV 备份文件",
                        loading = isOperating,
                        onClick = onImportLocalBackup
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // 应用设置
            HyperSectionTitle(text = "应用设置")
            HyperCard(
                modifier = Modifier.fillMaxWidth(),
                // 不给卡片加纵向内边距：行自身的内边距已经留白，
                // 再加一层会让首/末行的按压底色缩在中间，卡片上下各留一条白边
                contentPadding = PaddingValues(0.dp)
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Rounded.Bluetooth,
                        accent = palette.accentBlue,
                        title = if (pairedMac.isNullOrEmpty()) "绑定体脂秤" else "已记住体脂秤",
                        summary = if (pairedMac.isNullOrEmpty()) "未绑定设备"
                        else "${pairedDeviceName ?: "体脂秤"} · 点击解绑",
                        onClick = {
                            if (pairedMac.isNullOrEmpty()) onNavigateToPairing()
                            else showUnpairConfirmDialog = true
                        }
                    )
                    SettingDivider()
                    // 多设备支持：手动指定品牌/协议，自动识别认错时用
                    SettingRow(
                        icon = Icons.Rounded.Badge,
                        accent = palette.accentBlue,
                        title = "体脂秤型号与品牌",
                        summary = selectedScaleModel.displayName,
                        onClick = { showScaleModelDialog = true }
                    )
                    SettingDivider()
                    // 体重显示单位：只影响展示，数据库与算法仍以 kg 计算
                    GlassSelectRow(
                        title = "体重显示单位",
                        items = WeightUnit.entries.map { if (it == WeightUnit.KG) "kg（公斤）" else "斤（市斤）" },
                        selectedIndex = WeightUnit.entries.indexOf(weightUnit),
                        onSelected = { onSelectWeightUnit(WeightUnit.entries[it]) },
                        backdrop = LocalPageBackdrop.current,
                        summary = if (weightUnit == WeightUnit.KG) "当前按公斤显示" else "当前按市斤显示",
                        maxHeight = 260.dp,
                        startAction = {
                            Box(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.accentCyan.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Scale,
                                    contentDescription = null,
                                    tint = palette.accentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                    SettingDivider()
                    // 数字刷新速度：正常=一格一格跳、不花眼；快速=连续滚动（最初的方式）
                    GlassSelectRow(
                        title = "刷新速度",
                        items = RefreshSpeed.entries.map { it.label },
                        selectedIndex = RefreshSpeed.entries.indexOf(refreshSpeed),
                        onSelected = { onSelectRefreshSpeed(RefreshSpeed.entries[it]) },
                        backdrop = LocalPageBackdrop.current,
                        summary = if (refreshSpeed == RefreshSpeed.NORMAL)
                            "数字一格一格跳，稳定不花眼" else "数字连续滚动，反应最快",
                        maxHeight = 260.dp,
                        startAction = {
                            Box(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.accentCyan.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = palette.accentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                    SettingDivider()
                    // OS4 玻璃下拉：点行即在原位展开选项面板，选中后行尾数值同步
                    GlassSelectRow(
                        title = "体成分计算算法",
                        items = BodyAlgorithmType.entries.map { it.displayName },
                        selectedIndex = BodyAlgorithmType.entries.indexOf(selectedBodyAlgorithm),
                        onSelected = { onSelectBodyAlgorithm(BodyAlgorithmType.entries[it]) },
                        backdrop = LocalPageBackdrop.current,
                        summary = selectedBodyAlgorithm.subtitle,
                        // 行尾不再重复当前算法：标题过长会被挤成两行，副标题已说明
                        showValue = false,
                        maxHeight = 360.dp,
                        startAction = {
                            Box(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.accentPurple.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = palette.accentPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.Rounded.Refresh,
                        accent = palette.accentOrange,
                        title = "重算历史记录",
                        summary = "按最新资料与算法重算历史指标",
                        loading = isOperating,
                        onClick = { showRecalcConfirm = true }
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.Rounded.Info,
                        accent = palette.accentBlue,
                        title = "运行日志",
                        summary = "排查蓝牙连接、同步问题",
                        onClick = { showLogDialog = true }
                    )
                    SettingDivider()
                    SettingRow(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        accent = palette.accentCyan,
                        title = "关于软件",
                        summary = "版本 2.7.0 · 查看开源项目",
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                                        "https://github.com/YUYEYU1412/smart-body-scale-android-miuix"
                                    ))
                                )
                            } catch (_: Exception) {
                                Toast.makeText(context, "无法打开浏览器", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onLongClick = { showLogDialog = true }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "体脂秤数据仅存储在本机，WebDAV / Zepp Life 同步需手动开启",
                fontSize = 11.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    // ── 弹窗 ──────────────────────────────────────────────────────────────
    if (showLogDialog) {
        LogViewerDialog(
            entries = logEntries,
            onDismiss = { showLogDialog = false },
            onClear = onClearLogs,
            onShare = onShareLogs
        )
    }

    if (showAddDialog) {
        AddMemberDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, sex, height, birth, weight ->
                onAddMember(name, sex, height, birth, weight)
                showAddDialog = false
            }
        )
    }

    memberToEdit?.let { target ->
        AddMemberDialog(
            initial = target,
            onDismiss = { memberToEdit = null },
            onConfirm = { name, sex, height, birth, _ ->
                onUpdateMember(target.copy(name = name, sex = sex, heightCm = height, birthDateEpochMs = birth))
                memberToEdit = null
            }
        )
    }

    if (showRecalcConfirm) {
        ConfirmDialog(
            title = "重算历史记录",
            summary = "按「${selectedBodyAlgorithm.displayName}」与各成员当前性别、身高、年龄重算体成分 · 原始体重、阻抗与称重时间不变",
            confirmText = "开始重算",
            onConfirm = {
                onRecalculateHistory()
                showRecalcConfirm = false
            },
            onDismiss = { showRecalcConfirm = false }
        )
    }

    memberToDelete?.let { target ->
        ConfirmDialog(
            title = "删除成员",
            summary = "「${target.name}」的历史测量记录将保留，但不再关联到此成员",
            confirmText = "删除",
            destructive = true,
            onConfirm = {
                onDeleteMember(target)
                memberToDelete = null
            },
            onDismiss = { memberToDelete = null }
        )
    }

    if (showUnpairConfirmDialog) {
        ConfirmDialog(
            title = "解除设备绑定",
            summary = "解除后暂停自动连接，需重新绑定设备",
            confirmText = "解除绑定",
            destructive = true,
            onConfirm = {
                showUnpairConfirmDialog = false
                onResetPairing()
            },
            onDismiss = { showUnpairConfirmDialog = false }
        )
    }

    if (showWebdavDialog) {
        WebDavConfigDialog(
            initialUrl = webdavUrl,
            initialUsername = webdavUsername,
            initialPassword = webdavPassword,
            onDismiss = { showWebdavDialog = false },
            onSave = { url, user, pass ->
                onSaveWebdavConfig(url, user, pass)
                showWebdavDialog = false
            },
            onTest = { url, user, pass -> onTestWebdavConnection(url, user, pass) },
            isOperating = isOperating
        )
    }

    if (showHealthConnectDialog) {
        HealthConnectSyncDialog(
            enabled = healthConnectEnabled,
            onToggleEnabled = onToggleHealthConnect,
            onRequestPermissions = onRequestHealthConnectPermissions,
            onBatchSync = onBatchSyncToHealthConnect,
            syncProgress = syncProgress,
            onDismiss = { showHealthConnectDialog = false }
        )
    }

    if (showScaleModelDialog) {
        SelectScaleModelDialog(
            currentModel = selectedScaleModel,
            onModelSelected = onSelectScaleModel,
            onDismiss = { showScaleModelDialog = false }
        )
    }

    if (showZeppDialog) {
        ZeppLifeConfigDialog(
            syncEnabled = zeppLifeSyncEnabled,
            onToggleSync = onToggleZeppLifeSync,
            onSyncLatest = onSyncLatestToZeppLife,
            initialAccount = zeppLifeAccount,
            initialPassword = zeppLifePassword,
            initialToken = zeppLifeAppToken,
            initialUserId = zeppLifeUserId,
            onDismiss = { showZeppDialog = false },
            onSave = { acc, pass, token, uid ->
                onSaveZeppLifeConfig(acc, pass, token, uid)
                showZeppDialog = false
            },
            onTest = { acc, pass, token, uid, onResult ->
                onTestZeppLifeConnection(acc, pass, token, uid, onResult)
            },
            isOperating = isOperating
        )
    }

    if (showMiFitDialog) {
        MiFitConfigDialog(
            syncEnabled = miFitSyncEnabled,
            onToggleSync = onToggleMiFitSync,
            onSyncLatest = onSyncLatestToMiFit,
            isLoggedIn = miFitConfigured,
            account = miFitAccount,
            nickname = miFitNickname,
            avatarBase64 = miFitAvatarBase64,
            onLogout = onLogoutMiFit,
            loginStep = miFitLoginStep,
            onLogin = onLoginMiFit,
            onSubmitCaptcha = onSubmitMiFitCaptcha,
            onRefreshCaptcha = onRefreshMiFitCaptcha,
            onVerifyOtp = onVerifyMiFitOtp,
            onResendOtp = onResendMiFitOtp,
            onResetLogin = onResetMiFitLogin,
            onDismiss = { showMiFitDialog = false; onResetMiFitLogin() },
            isOperating = isOperating
        )
    }

}

/** 设置项行。 */
@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    onClick: () -> Unit,
    accent: Color = MiuixTheme.colorScheme.primary,
    loading: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    BasicComponent(
        title = title,
        summary = summary,
        startAction = {
            Box(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    LoadingRing(color = accent, size = 16.dp)
                } else {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
        },
        endActions = {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        },
        onClick = { if (!loading) onClick() },
        enabled = !loading
    )
}

@Composable
private fun SettingDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 62.dp, end = 16.dp)
            .height(1.dp)
            .background(MiuixTheme.colorScheme.dividerLine)
    )
}

/** 简易旋转 Loading 环。 */
@Composable
fun LoadingRing(color: Color, size: androidx.compose.ui.unit.Dp = 18.dp) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "loading")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(900),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "angle"
    )
    androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
        drawArc(
            color = color.copy(alpha = 0.18f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.4.dp.toPx())
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 110f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.4.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )
    }
}

/** 成员卡片。 */
@Composable
fun MemberCard(member: FamilyMember, unit: WeightUnit = WeightUnit.KG, onEdit: () -> Unit = {}, onDelete: () -> Unit) {
    val palette = hyperPalette
    val accent = if (member.sex == Sex.MALE) palette.accentBlue else palette.accentPurple
    HyperCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = member.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    Spacer(Modifier.width(6.dp))
                    HyperPill(
                        text = if (member.sex == Sex.MALE) "男" else "女",
                        contentColor = accent,
                        containerColor = accent.copy(alpha = 0.12f),
                        fontSize = 10f
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${member.heightCm.toInt()} cm · " +
                        "${com.example.dianzicheng.domain.BodyAlgorithm.ageAt(member.birthDateEpochMs)} 岁" +
                        if (member.referenceWeightKg > 0) " · 参考 ${WeightFormatter.format(member.referenceWeightKg, unit, 1)} ${unit.label}" else "",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            HyperIconButton(
                icon = Icons.Rounded.Edit,
                contentDescription = "编辑",
                size = 34.dp,
                iconSize = 17.dp,
                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                background = palette.trackBackground,
                onClick = onEdit
            )
            Spacer(Modifier.width(8.dp))
            HyperIconButton(
                icon = Icons.Rounded.Delete,
                contentDescription = "删除",
                size = 34.dp,
                iconSize = 17.dp,
                tint = palette.accentRed,
                background = palette.accentRed.copy(alpha = 0.10f),
                onClick = onDelete
            )
        }
    }
}

/** 通用确认弹窗。 */
@Composable
fun ConfirmDialog(
    title: String,
    summary: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false
) {
    val palette = hyperPalette
    OverlayDialog(
        show = true,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("取消", fontSize = 16.sp)
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(color = palette.accentRed, contentColor = Color.White)
                } else {
                    ButtonDefaults.buttonColorsPrimary()
                }
            ) {
                Text(confirmText, fontSize = 16.sp)
            }
        }
    }
}

/** 添加 / 编辑成员。 */
@Composable
fun AddMemberDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Sex, Double, Long, Double) -> Unit,
    initial: FamilyMember? = null
) {
    val initialAge = remember(initial) {
        initial?.let { com.example.dianzicheng.domain.BodyAlgorithm.ageAt(it.birthDateEpochMs) } ?: 25
    }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var sex by remember { mutableStateOf(initial?.sex ?: Sex.MALE) }
    var height by remember {
        mutableStateOf(
            initial?.heightCm?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "170"
        )
    }
    var age by remember { mutableStateOf(initialAge.toString()) }

    OverlayDialog(
        show = true,
        title = if (initial == null) "添加成员" else "编辑成员",
        summary = "身高、年龄与性别用于体脂率等指标计算",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = "姓名",
                singleLine = true,
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                SexChip("男生", sex == Sex.MALE, Modifier.weight(1f)) { sex = Sex.MALE }
                SexChip("女生", sex == Sex.FEMALE, Modifier.weight(1f)) { sex = Sex.FEMALE }
            }
            Spacer(Modifier.height(10.dp))
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                TextField(
                    value = height,
                    onValueChange = { input -> height = input.filter { it.isDigit() || it == '.' } },
                    label = "身高 (cm)",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).weight(1f)
                )
                TextField(
                    value = age,
                    onValueChange = { input -> age = input.filter { it.isDigit() }.take(3) },
                    label = "年龄 (岁)",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
                ) {
                    Text("取消", fontSize = 16.sp)
                }
                Button(
                    onClick = {
                        val finalName = if (name.isBlank()) "新成员" else name.trim()
                        val ageInt = (age.toIntOrNull() ?: initialAge).coerceIn(1, 120)
                        val birth = if (initial != null && ageInt == initialAge) initial.birthDateEpochMs
                        else com.example.dianzicheng.domain.BodyAlgorithm.birthDateFromAge(ageInt)
                        onConfirm(
                            finalName,
                            sex,
                            (height.toDoubleOrNull() ?: 170.0).coerceIn(50.0, 250.0),
                            birth,
                            initial?.referenceWeightKg ?: 0.0
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text("确定", fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun SexChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = if (text == "男生") hyperPalette.accentBlue else hyperPalette.accentPurple
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else hyperPalette.trackBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }
}

/** WebDAV 配置。 */
@Composable
fun WebDavConfigDialog(
    initialUrl: String,
    initialUsername: String,
    initialPassword: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onTest: (String, String, String) -> Unit,
    isOperating: Boolean
) {
    var url by remember(initialUrl) { mutableStateOf(initialUrl) }
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }

    OverlayDialog(
        show = true,
        title = "配置 WebDAV 云同步",
        summary = "支持坚果云、Nextcloud、OwnCloud、NAS 等标准 WebDAV 服务",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            TextField(
                value = url,
                onValueChange = { url = it },
                label = "服务器 URL",
                singleLine = true,
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = username,
                onValueChange = { username = it },
                label = "账号 / 用户名",
                singleLine = true,
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = password,
                onValueChange = { password = it },
                label = "密码 / 应用授权码",
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                Button(
                    onClick = { onTest(url, username, password) },
                    modifier = Modifier.weight(1f),
                    enabled = !isOperating,
                    colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
                ) {
                    if (isOperating) LoadingRing(color = MiuixTheme.colorScheme.primary, size = 16.dp)
                    else Text("测试连接", fontSize = 15.sp)
                }
                Button(
                    onClick = { onSave(url, username, password) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text("保存", fontSize = 16.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("取消", fontSize = 15.sp)
            }
        }
    }
}

/** Health Connect 同步弹窗。 */
@Composable
fun HealthConnectSyncDialog(
    enabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onBatchSync: () -> Unit,
    syncProgress: String?,
    onDismiss: () -> Unit
) {
    val palette = hyperPalette
    OverlayDialog(
        show = true,
        title = "系统健康 (Health Connect)",
        summary = "授权后将体重、体脂率、去脂体重、骨量、身体水分写入系统健康中心",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.trackBackground)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "自动同步至系统健康",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    Text(
                        text = "称重保存后自动写入",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
                Switch(checked = enabled, onCheckedChange = onToggleEnabled)
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRequestPermissions,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    color = palette.trackBackground,
                    contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                )
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("申请健康中心读写权限", fontSize = 14.sp)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onBatchSync,
                modifier = Modifier.fillMaxWidth(),
                enabled = syncProgress == null,
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                if (syncProgress != null) {
                    LoadingRing(color = Color.White, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(syncProgress, fontSize = 14.sp)
                } else {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("批量同步全部历史记录", fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("完成", fontSize = 16.sp)
            }
        }
    }
}

/** Zepp Life 配置。 */
@Composable
fun ZeppLifeConfigDialog(
    syncEnabled: Boolean = false,
    onToggleSync: (Boolean) -> Unit = {},
    onSyncLatest: () -> Unit = {},
    initialAccount: String,
    initialPassword: String,
    initialToken: String,
    initialUserId: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
    onTest: (String, String, String, String, (Boolean, String) -> Unit) -> Unit,
    isOperating: Boolean
) {
    var account by remember(initialAccount) { mutableStateOf(initialAccount) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }
    var token by remember(initialToken) { mutableStateOf(initialToken) }
    var userId by remember(initialUserId) { mutableStateOf(initialUserId) }
    var testResult by remember { mutableStateOf<String?>(null) }
    val palette = hyperPalette

    OverlayDialog(
        show = true,
        title = "Zepp Life 云端同步",
        summary = "支持华米账号密码提取 Token，或填入免密 AppToken 直连",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        // 内容可滚动 + 键盘避让，避免 User ID 输入框被键盘遮挡
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.trackBackground)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "自动上传到 Zepp 云端",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    Text(
                        text = "称重保存后自动推送",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
                Switch(checked = syncEnabled, onCheckedChange = onToggleSync)
            }
            if (syncEnabled) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSyncLatest,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isOperating,
                    colors = ButtonDefaults.buttonColors(
                        color = palette.trackBackground,
                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("立即上传最新测量数据", fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            TextField(
                value = account,
                onValueChange = { account = it },
                label = "Zepp/华米 手机号或邮箱",
                singleLine = true,
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = password,
                onValueChange = { password = it },
                label = "登录密码",
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = token,
                onValueChange = { token = it },
                label = "AppToken（可选）",
                singleLine = true,
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = userId,
                onValueChange = { userId = it },
                label = "User ID（可选）",
                singleLine = true,
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            testResult?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = it,
                    fontSize = 12.sp,
                    color = if (it.startsWith("❌")) palette.accentRed else MiuixTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                Button(
                    onClick = {
                        testResult = "正在测试连接并获取 Token…"
                        onTest(account, password, token, userId) { success, msg ->
                            testResult = if (success) "✅ $msg" else "❌ $msg"
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isOperating,
                    colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
                ) {
                    if (isOperating) LoadingRing(color = MiuixTheme.colorScheme.primary, size = 16.dp)
                    else Text("测试 / 提取", fontSize = 15.sp)
                }
                Button(
                    onClick = { onSave(account, password, token, userId) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text("保存", fontSize = 16.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("取消", fontSize = 15.sp)
            }
        }
    }
}

/** 运行日志查看器。 */
@Composable
fun LogViewerDialog(
    entries: List<AppLogger.LogEntry>,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
    val palette = hyperPalette

    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) {
            try {
                listState.scrollToItem(entries.size - 1)
            } catch (_: Exception) {
            }
        }
    }

    OverlayDialog(
        show = true,
        title = "运行日志",
        summary = "${entries.size} 条记录 · 用于排查蓝牙连接问题",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(
                            android.content.ClipData.newPlainText("AppLog", AppLogger.exportText())
                        )
                        Toast.makeText(context, "已复制全部日志", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = palette.trackBackground,
                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                ) {
                    Text("复制", fontSize = 14.sp)
                }
                Button(
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = palette.trackBackground,
                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                ) {
                    Text("分享", fontSize = 14.sp)
                }
                Button(
                    onClick = onClear,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = palette.accentRed.copy(alpha = 0.12f),
                        contentColor = palette.accentRed
                    )
                ) {
                    Text("清空", fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            if (entries.isEmpty()) {
                Text(
                    text = "暂无日志",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(vertical = 30.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.trackBackground)
                        .padding(8.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        LogRow(entry, timeFmt)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("关闭", fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun LogRow(entry: AppLogger.LogEntry, timeFmt: SimpleDateFormat) {
    val palette = hyperPalette
    val levelColor = when (entry.level) {
        AppLogger.Level.DEBUG -> MiuixTheme.colorScheme.onSurfaceContainerVariant
        AppLogger.Level.INFO -> palette.accentBlue
        AppLogger.Level.WARN -> palette.accentOrange
        AppLogger.Level.ERROR -> palette.accentRed
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = timeFmt.format(Date(entry.timestamp)),
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = entry.level.name.take(1),
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = levelColor
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "[${entry.tag}] ${entry.message}",
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 小米运动健康（Mi Fitness）登录管理：
 * - 未登录：输入账号密码 → 点登录 → 若触发风控则显示图形验证码或短信验证码输入框 → 输入验证码完成登录。
 * - 已登录：显示小米账号头像、昵称与已连接状态，支持自动上传开关、手动上传与退出登录。
 */
@Composable
fun MiFitConfigDialog(
    syncEnabled: Boolean = false,
    onToggleSync: (Boolean) -> Unit = {},
    onSyncLatest: () -> Unit = {},
    isLoggedIn: Boolean = false,
    account: String = "",
    nickname: String = "",
    avatarBase64: String = "",
    onLogout: () -> Unit = {},
    loginStep: com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep =
        com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.None,
    onLogin: (String, String) -> Unit = { _, _ -> },
    onSubmitCaptcha: (String, String) -> Unit = { _, _ -> },
    onRefreshCaptcha: () -> Unit = {},
    onVerifyOtp: (String) -> Unit = {},
    onResendOtp: () -> Unit = {},
    onResetLogin: () -> Unit = {},
    onDismiss: () -> Unit,
    isOperating: Boolean = false
) {
    var accountInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var captchaCode by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    val palette = hyperPalette
    val displayName = nickname.ifBlank { account.ifBlank { "小米账号" } }
    val avatarBitmap = remember(avatarBase64) {
        runCatching {
            if (avatarBase64.isBlank()) return@runCatching null
            val bytes = android.util.Base64.decode(avatarBase64, android.util.Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    OverlayDialog(
        show = true,
        title = "小米运动健康同步",
        summary = if (isLoggedIn) "已登录小米账号，体重与体成分将同步到小米运动健康"
        else "输入小米账号密码登录，体重与体成分将同步到小米运动健康",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            // ── 已登录：账号卡片（头像 / 昵称 / 已连接）────────────────────
            if (isLoggedIn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.trackBackground)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.accentBlue.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = "小米账号头像",
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = displayName.take(1).uppercase(),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentBlue
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = displayName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceContainer,
                                maxLines = 1,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(6.dp))
                            HyperPill(
                                text = "已连接",
                                contentColor = palette.accentGreen,
                                containerColor = palette.accentGreen.copy(alpha = 0.13f),
                                fontSize = 10f
                            )
                        }
                        if (account.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = maskMiAccount(account),
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = "小米运动健康账号",
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // ── 自动同步开关 ────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.trackBackground)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("自动上传到小米运动健康", fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer)
                    Text("称重保存后自动推送体重与体成分", fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                }
                Switch(checked = syncEnabled, onCheckedChange = onToggleSync)
            }
            if (syncEnabled) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSyncLatest,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isOperating,
                    colors = ButtonDefaults.buttonColors(
                        color = palette.trackBackground,
                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("立即上传最新测量数据", fontSize = 14.sp)
                }
            }

            if (isLoggedIn) {
                // ── 已登录：退出登录 ────────────────────────────────────────
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        color = palette.accentRed.copy(alpha = 0.12f),
                        contentColor = palette.accentRed
                    )
                ) {
                    Text("退出登录", fontSize = 15.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "退出后将删除本机保存的小米账号凭据并关闭自动同步，小米运动健康云端已有数据不受影响。",
                    fontSize = 11.sp, lineHeight = 16.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            } else {
                // ── 未登录：账号密码 + 验证码流程 ────────────────────────────
                Spacer(Modifier.height(14.dp))
                TextField(
                    value = accountInput,
                    onValueChange = { accountInput = it },
                    label = "小米账号（手机号 / 邮箱）",
                    singleLine = true,
                    modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "小米账号密码",
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
                )

                // ── 图形验证码 ────────────────────────────────────────────────
                if (loginStep is com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.PictureCaptcha) {
                    Spacer(Modifier.height(12.dp))
                    Text(loginStep.message, fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    val bmp = remember(loginStep.imageBytes) {
                        BitmapFactory.decodeByteArray(loginStep.imageBytes, 0, loginStep.imageBytes.size)
                    }
                    bmp?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "图形验证码",
                            modifier = Modifier
                                .height(56.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .clickable { onRefreshCaptcha() }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("看不清？点图片刷新", fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = captchaCode,
                        onValueChange = { captchaCode = it },
                        label = "输入图形验证码",
                        singleLine = true,
                        modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSubmitCaptcha(captchaCode, loginStep.ick) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isOperating && captchaCode.isNotBlank(),
                        colors = ButtonDefaults.buttonColorsPrimary()
                    ) {
                        Text("提交验证码", fontSize = 15.sp)
                    }
                }

                // ── 短信 / 邮箱验证码 ────────────────────────────────────────
                if (loginStep is com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.Otp) {
                    Spacer(Modifier.height(12.dp))
                    Text(loginStep.message, fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = otpCode,
                        onValueChange = { otpCode = it },
                        label = "输入短信/邮箱验证码",
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onVerifyOtp(otpCode) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isOperating && otpCode.isNotBlank(),
                        colors = ButtonDefaults.buttonColorsPrimary()
                    ) {
                        Text("验证并登录", fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onResendOtp() },
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text("重新发送验证码", fontSize = 12.sp, color = MiuixTheme.colorScheme.primary)
                    }
                }

                // ── 登录按钮 / 结果提示 ─────────────────────────────────────
                if (loginStep !is com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.PictureCaptcha &&
                    loginStep !is com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.Otp
                ) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (accountInput.isBlank() || password.isBlank()) {
                                onResetLogin()
                                return@Button
                            }
                            onLogin(accountInput, password)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isOperating,
                        colors = ButtonDefaults.buttonColorsPrimary()
                    ) {
                        Text(if (isOperating) "正在登录…" else "登录", fontSize = 15.sp)
                    }
                }

                when (loginStep) {
                    is com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.Done ->
                        Text(loginStep.message, fontSize = 12.5.sp, color = palette.accentGreen,
                            modifier = Modifier.padding(top = 10.dp))
                    is com.example.dianzicheng.data.sync.MiFitnessSyncManager.LoginStep.Failed ->
                        Text(loginStep.message, fontSize = 12.5.sp, color = palette.accentRed,
                            modifier = Modifier.padding(top = 10.dp))
                    else -> Unit
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    "说明：小米运动健康与 Zepp Life 是不同平台、不同账号体系。若触发图形验证码或短信验证，" +
                        "直接在上方输入即可完成登录；凭据仅保存在本机，不参与备份。",
                    fontSize = 11.sp, lineHeight = 16.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }
    }
}

/** 手机号保留前 3 后 4，邮箱保留前缀前 2 位与域名。 */
private fun maskMiAccount(raw: String): String {
    val s = raw.trim()
    if (s.contains("@")) {
        val local = s.substringBefore("@")
        val domain = s.substringAfter("@")
        val maskedLocal = if (local.length <= 2) "${local.take(1)}***" else "${local.take(2)}***"
        return "$maskedLocal@$domain"
    }
    return if (s.length >= 7) "${s.take(3)}****${s.takeLast(4)}" else s
}
