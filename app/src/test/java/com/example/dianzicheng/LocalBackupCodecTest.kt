package com.example.dianzicheng

import com.example.dianzicheng.data.backup.BackupJsonCodec
import com.example.dianzicheng.data.backup.BackupPreferences
import com.example.dianzicheng.data.local.MemberEntity
import com.example.dianzicheng.data.local.MeasurementEntity
import com.example.dianzicheng.domain.Sex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalBackupCodecTest {

    private val member = MemberEntity(
        id = "m-1",
        name = "张三",
        sex = Sex.MALE,
        heightCm = 175.5,
        birthDateEpochMs = 946656000000L,
        referenceWeightKg = 72.4
    )

    private val measurement = MeasurementEntity(
        id = "r-1",
        measuredAtEpochMs = 1764600000000L,
        weightKg = 72.4,
        impedanceOhm = 451.0,
        bmi = 23.5,
        bodyFatPct = 21.3,
        muscleKg = 55.2,
        waterPct = 58.1,
        proteinPct = 17.2,
        boneMassKg = 3.1,
        memberId = "m-1",
        memberNameSnapshot = "张三",
        ageUsed = 30,
        heightCmUsed = 175.5,
        algorithmId = "COMMERCIAL",
        recalcCount = 1,
        lastRecalcAtEpochMs = 1764600001000L
    )

    @Test
    fun encodeDecodeRoundTrip() {
        val prefs = BackupPreferences(
            weightUnit = "JIN",
            selectedScaleModel = "AFU",
            selectedBodyAlgorithm = "ACADEMIC",
            healthConnectEnabled = true,
            zeppLifeSyncEnabled = false,
            selectedMemberId = "m-1"
        )
        val json = BackupJsonCodec.encode(
            members = listOf(member),
            measurements = listOf(measurement),
            preferences = prefs,
            exportedAt = 1764600002000L,
            appVersion = "2.3.5"
        )
        val payload = BackupJsonCodec.decode(json)

        assertTrue(json.contains(BackupJsonCodec.FORMAT))
        assertEquals("2.3.5", payload.appVersion)
        assertEquals(1764600002000L, payload.exportedAt)
        assertEquals(member, payload.members.single())
        assertEquals(measurement, payload.measurements.single())
        assertEquals(prefs, payload.preferences)
        assertEquals(0, payload.skipped)
    }

    @Test
    fun legacyWebDavBackupIsImportable() {
        val json = """
            {"version":1,"exportedAt":123,"members":[{"id":"m-1","name":"张三","sex":"MALE","heightCm":175.5,"birthDateEpochMs":946656000000,"referenceWeightKg":72.4}],"measurements":[{"id":"r-1","measuredAtEpochMs":1764600000000,"weightKg":72.4,"memberId":"m-1","memberNameSnapshot":"张三"}]}
        """.trimIndent()
        val payload = BackupJsonCodec.decode(json)

        assertNull(payload.preferences)
        assertEquals(member, payload.members.single())
        assertEquals(72.4, payload.measurements.single().weightKg, 0.0001)
        assertEquals(0.0, payload.measurements.single().bodyFatPct, 0.0001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedJsonIsRejected() {
        BackupJsonCodec.decode("{ this is not json")
    }

    @Test(expected = IllegalArgumentException::class)
    fun futureVersionIsRejected() {
        BackupJsonCodec.decode("""{"format":"smart-body-scale-backup","version":2,"members":[],"measurements":[]}""")
    }

    @Test
    fun invalidEntriesAreSkippedInsteadOfFailingWholeBackup() {
        val json = """
            {"format":"smart-body-scale-backup","version":1,"members":[
              {"id":"m-1","name":"张三","sex":"MALE","heightCm":175.5,"birthDateEpochMs":1,"referenceWeightKg":70.0},
              {"id":"","name":"坏数据","sex":"MALE","heightCm":170.0,"birthDateEpochMs":1,"referenceWeightKg":70.0}
            ],"measurements":[
              {"id":"r-1","measuredAtEpochMs":1,"weightKg":70.0},
              {"id":"r-2","measuredAtEpochMs":1,"weightKg":0.0}
            ]}
        """.trimIndent()
        val payload = BackupJsonCodec.decode(json)

        assertEquals(1, payload.members.size)
        assertEquals(1, payload.measurements.size)
        assertEquals(2, payload.skipped)
        assertTrue(payload.preferences == null)
    }
}
