package com.example.dianzicheng

import com.example.dianzicheng.data.ble.BleScaleClient
import com.example.dianzicheng.data.ble.MultiScalePacketParser
import com.example.dianzicheng.domain.ScaleModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/**
 * 广播判定回归测试。
 *
 * 起因：从上游恢复「多设备支持」时，把 fork 里针对 issue #15 的两处修复一并覆盖掉了，
 * 结果阿福秤（AFU）突然搜不到：
 *
 * 1. **判定顺序**：AFU 秤的厂商数据里嵌了 Apple iBeacon 结构（Company ID = 0x004C），
 *    如果先跑「非秤厂商黑名单」再判服务 UUID，它会被当成 Apple 设备直接判死。
 * 2. **黑名单例外词**：它的设备名是 `AFU-WLT-TZ-A1`，既不含 Scale 也不含 Weight，
 *    原来只认 Scale/Weight/体脂 的例外表救不回来。
 *
 * 这组用例用两种真实广播形态把顺序和关键词都钉住，避免下次还原代码又踩回去。
 */
class BleScaleDetectionTest {

    /** 构造成一条 AD 结构：[长度][类型][数据...]，长度为「类型 + 数据」的字节数。 */
    private fun ad(type: Int, vararg data: Int): ByteArray =
        byteArrayOf((data.size + 1).toByte(), type.toByte()) + ByteArray(data.size) { data[it].toByte() }

    /** Apple iBeacon 厂商数据：0xFF 段 + Company ID 0x004C（小端 4C 00）。 */
    private fun appleManufacturerAd(): ByteArray {
        val payload = IntArray(23) { 0x02 }          // 填充 iBeacon 的 UUID/Major/Minor/TX
        return ad(0xFF, 0x4C, 0x00, *payload)
    }

    /** 设备名 AD（0x09 = 完整本地名）。 */
    private fun nameAd(name: String): ByteArray {
        val bytes = name.toByteArray(Charsets.US_ASCII)
        return byteArrayOf((bytes.size + 1).toByte(), 0x09) + bytes
    }

    /** 16 位服务 UUID 列表 AD（0x03 = 完整列表），UUID 小端排列。 */
    private fun serviceUuidAd(shortUuid: Int): ByteArray =
        ad(0x03, shortUuid and 0xFF, (shortUuid shr 8) and 0xFF)

    private fun looksLikeScale(
        name: String?,
        uuids: Collection<UUID>?,
        bytes: ByteArray?
    ) = BleScaleClient.looksLikeScale(
        deviceName = name,
        serviceUuids = uuids,
        rawBytes = bytes,
        preferredModel = ScaleModel.AUTO
    )

    @Test
    fun `AFU 秤带 Apple iBeacon 厂商块时仍应判定为秤`() {
        // 真实形态：Apple 厂商数据 + 设备名 AFU-WLT-TZ-A1 + 阿福服务 UUID 0xFFB0
        val bytes = appleManufacturerAd() + nameAd("AFU-WLT-TZ-A1") + serviceUuidAd(0xFFB0)
        assertTrue(
            "命中秤服务 UUID 时必须先于黑名单放行，否则会被 Apple 0x004C 误杀",
            looksLikeScale("AFU-WLT-TZ-A1", listOf(MultiScalePacketParser.UUID_SERVICE_AFU), bytes)
        )
    }

    @Test
    fun `仅有 AFU 名字没有 UUID 时也应判定为秤`() {
        // 广播里没带服务 UUID，只有 Apple 块 + 阿福名字
        val bytes = appleManufacturerAd() + nameAd("AFU-WLT-TZ-A1")
        assertTrue(
            "黑名单例外词必须包含 AFU/阿福/WL-TZ 系列",
            looksLikeScale("AFU-WLT-TZ-A1", null, bytes)
        )
    }

    @Test
    fun `带 0x1530 第二服务 UUID 的阿福广播也应被识别`() {
        val second = UUID.fromString("00001530-0000-1000-8000-00805F9B34FB")
        assertTrue(looksLikeScale(null, listOf(second), null))
    }

    @Test
    fun `普通 Apple 设备没有秤名字时仍应被黑名单拦下`() {
        val bytes = appleManufacturerAd() + nameAd("AirPods Pro")
        assertFalse(
            "黑名单本身不能失效，否则附近手机会污染列表",
            looksLikeScale("AirPods Pro", null, bytes)
        )
    }

    @Test
    fun `空广播不应被误判为秤`() {
        assertFalse(looksLikeScale(null, null, null))
        assertFalse(looksLikeScale("", emptyList(), ByteArray(0)))
    }
}
