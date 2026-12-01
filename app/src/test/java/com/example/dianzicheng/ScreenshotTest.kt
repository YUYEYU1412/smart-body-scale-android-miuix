package com.example.dianzicheng

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import com.example.dianzicheng.data.ble.BleScaleClient
import com.example.dianzicheng.domain.BodyMeasurement
import com.example.dianzicheng.domain.FamilyMember
import com.example.dianzicheng.domain.Sex
import com.example.dianzicheng.ui.DashboardContent
import com.example.dianzicheng.ui.HistoryContent
import com.example.dianzicheng.ui.ProfileContent
import com.example.dianzicheng.ui.ScaleUiState
import com.example.dianzicheng.ui.calculateTrendStatistics
import com.example.dianzicheng.ui.HistoryMetric
import com.example.dianzicheng.ui.HistoryTimeRange
import com.example.dianzicheng.ui.components.HyperBackground
import com.example.dianzicheng.ui.theme.电子秤Theme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 使用 Robolectric 原生渲染截取主要界面的真实渲染结果，
 * 用于人工核对排版、配色与玻璃材质表现。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val member = FamilyMember(
        id = "1",
        name = "张三",
        sex = Sex.MALE,
        heightCm = 175.0,
        birthDateEpochMs = 946684800000L,
        referenceWeightKg = 68.5
    )

    private val female = FamilyMember(
        id = "2",
        name = "李四",
        sex = Sex.FEMALE,
        heightCm = 162.0,
        birthDateEpochMs = 978307200000L,
        referenceWeightKg = 52.0
    )

    private val measurement = BodyMeasurement(
        id = "m1",
        measuredAtEpochMs = System.currentTimeMillis(),
        weightKg = 68.42,
        impedanceOhm = 512.0,
        bmi = 22.3,
        bodyFatPct = 18.2,
        muscleKg = 52.8,
        waterPct = 58.5,
        proteinPct = 17.5,
        boneMassKg = 3.1,
        memberId = "1",
        memberNameSnapshot = "张三"
    )

    private fun save(name: String) {
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Composable
    private fun Frame(content: @Composable () -> Unit) {
        HyperBackground { Box(Modifier.fillMaxSize().background(Color.Transparent)) { content() } }
    }

    @Test
    fun dashboardIdle() {
        composeRule.setContent {
            电子秤Theme(darkTheme = false) {
                Frame {
                    DashboardContent(
                        uiState = ScaleUiState(
                            connection = BleScaleClient.ConnectionState.CONNECTED,
                            isDeviceRemembered = true,
                            pairedDeviceName = "Phicomm S7",
                            selectedMember = member,
                            availableMembers = listOf(member, female)
                        ),
                        onStartScan = {},
                        onDismissAlert = {},
                        onSelectMember = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        save("dashboard_light")
    }

    @Test
    fun dashboardMeasured() {
        composeRule.setContent {
            电子秤Theme(darkTheme = true) {
                Frame {
                    DashboardContent(
                        uiState = ScaleUiState(
                            connection = BleScaleClient.ConnectionState.CONNECTED,
                            isDeviceRemembered = true,
                            pairedDeviceName = "Phicomm S7",
                            liveWeightKg = 68.42,
                            isStable = true,
                            currentMeasurement = measurement,
                            selectedMember = member,
                            availableMembers = listOf(member, female)
                        ),
                        onStartScan = {},
                        onDismissAlert = {},
                        onSelectMember = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        save("dashboard_measured_dark")
    }

    @Test
    fun historyTrend() {
        val now = System.currentTimeMillis()
        val history = listOf(
            measurement.copy(id = "a", measuredAtEpochMs = now - 5 * 86400000L, weightKg = 69.9, bodyFatPct = 19.4, bmi = 22.8),
            measurement.copy(id = "b", measuredAtEpochMs = now - 4 * 86400000L, weightKg = 69.2, bodyFatPct = 19.0, bmi = 22.6),
            measurement.copy(id = "c", measuredAtEpochMs = now - 3 * 86400000L, weightKg = 68.6, bodyFatPct = 18.6, bmi = 22.4),
            measurement.copy(id = "d", measuredAtEpochMs = now - 2 * 86400000L, weightKg = 69.0, bodyFatPct = 18.9, bmi = 22.5),
            measurement.copy(id = "e", measuredAtEpochMs = now - 86400000L, weightKg = 68.4, bodyFatPct = 18.2, bmi = 22.3),
            measurement
        )
        val stats = calculateTrendStatistics(history, HistoryMetric.WEIGHT, HistoryTimeRange.ONE_WEEK, "张三")
        composeRule.setContent {
            电子秤Theme(darkTheme = false) {
                Frame {
                    HistoryContent(
                        memberName = "张三",
                        isMale = true,
                        totalRecordCount = history.size,
                        unreadRecordCount = 3,
                        selectedTimeRange = HistoryTimeRange.ONE_WEEK,
                        selectedMetric = HistoryMetric.WEIGHT,
                        stats = stats
                    )
                }
            }
        }
        composeRule.waitForIdle()
        save("history_trend")
    }

    @Test
    fun dashboardMeasuredLight() {
        composeRule.setContent {
            电子秤Theme(darkTheme = false) {
                Frame {
                    DashboardContent(
                        uiState = ScaleUiState(
                            connection = BleScaleClient.ConnectionState.MEASURING,
                            isDeviceRemembered = true,
                            pairedDeviceName = "Phicomm S7",
                            liveWeightKg = 68.42,
                            isStable = true,
                            currentMeasurement = measurement,
                            selectedMember = member,
                            availableMembers = listOf(member, female)
                        ),
                        onStartScan = {},
                        onDismissAlert = {},
                        onSelectMember = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        save("dashboard_measured_light")
    }

    @Test
    fun profile() {
        composeRule.setContent {
            电子秤Theme(darkTheme = false) {
                Frame {
                    ProfileContent(
                        members = listOf(member, female),
                        onAddMember = { _, _, _, _, _ -> },
                        onDeleteMember = {},
                        onResetPairing = {},
                        pairedMac = "AA:BB:CC:DD:EE:FF",
                        pairedDeviceName = "Phicomm S7",
                        healthConnectEnabled = true,
                        webdavUrl = "https://dav.jianguoyun.com/dav/",
                        lastBackupTime = System.currentTimeMillis() - 3600_000L,
                        zeppLifeSyncEnabled = false
                    )
                }
            }
        }
        composeRule.waitForIdle()
        save("profile")
    }
}
