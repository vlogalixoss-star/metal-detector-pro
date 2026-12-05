package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdMobConfig
import com.example.core.detection.ConnectionStatus
import com.example.core.detection.DeviceProfileDefaults
import com.example.core.detection.ExternalDeviceManager
import com.example.core.detection.PhoneSensorProvider
import com.example.core.detection.SignalSourceType
import com.example.core.detection.VerificationStatus
import com.example.data.local.AppDatabase
import com.example.data.local.CalibrationEntity
import com.example.data.local.DetectionHistoryEntity
import com.example.data.local.LocalUserEntity
import com.example.data.local.MeteoriteNoteEntity
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MetalDetectorRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `arabic localization resolves RTL app name`() {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale("ar"))
        val arContext = context.createConfigurationContext(config)
        assertEquals("كاشف المعادن الاحترافي", arContext.getString(R.string.app_name))
    }

    @Test
    fun `password hasher produces salted non-plaintext hashes and verifies accurately`() {
        val hashed = PasswordHasher.hashPassword("Hunter#2026")
        assertNotEquals("Hunter#2026", hashed.hashBase64)
        assertTrue(PasswordHasher.verifyPassword("Hunter#2026", hashed.hashBase64, hashed.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("WrongPass", hashed.hashBase64, hashed.saltBase64))
    }

    @Test
    fun `room database persists history calibration meteorite notes and local users`() = runTest {
        db.historyDao().insert(
            DetectionHistoryEntity(
                timestamp = 123456L,
                sourceType = SignalSourceType.PHONE_MAGNETOMETER.name,
                deviceName = "AK09918",
                peakValue = 118.4f,
                avgValue = 52.1f,
                durationMs = 15000L,
                alertType = "HIGH"
            )
        )
        val history = db.historyDao().observeAll().first()
        assertEquals(1, history.size)
        assertEquals("AK09918", history.first().deviceName)

        db.calibrationDao().upsert(
            CalibrationEntity(
                sourceType = SignalSourceType.AUDIO_INPUT.name,
                baseline = 14.0f,
                noiseFloor = 2.0f,
                sensitivity = 0.7f,
                interferenceDetected = false,
                signalQuality = 0.9f,
                calibratedAt = 999L,
                isCalibrated = true
            )
        )
        assertNotNull(db.calibrationDao().getBySource(SignalSourceType.AUDIO_INPUT.name))

        db.meteoriteNoteDao().insert(
            MeteoriteNoteEntity(
                meteoriteType = "Iron",
                title = "Desert Specimen #1",
                observationNote = "Regmaglypts visible"
            )
        )
        assertEquals(1, db.meteoriteNoteDao().observeAll().first().size)

        val hp = PasswordHasher.hashPassword("secret123")
        db.localUserDao().insert(
            LocalUserEntity(
                username = "explorer",
                passwordHash = hp.hashBase64,
                salt = hp.saltBase64
            )
        )
        val fetched = db.localUserDao().findByUsername("EXPLORER")
        assertNotNull(fetched)
    }

    @Test
    fun `built in manufacturer profiles do not claim untested proprietary compatibility`() {
        val profiles = DeviceProfileDefaults.builtInProfiles()
        assertTrue(profiles.any { it.manufacturer == "Nokta" })
        assertTrue(profiles.any { it.manufacturer == "Minelab" })
        assertTrue(profiles.any { it.manufacturer == "Garrett" })
        assertTrue(profiles.any { it.manufacturer == "XP" })
        assertTrue(profiles.any { it.manufacturer == "Quest" })
        assertTrue(profiles.any { it.manufacturer == "Fisher" })
        assertTrue(profiles.any { it.manufacturer == "Teknetics" })
        // Built-in vendor profiles are candidate connection guides, not claims of tested compatibility.
        assertTrue(profiles.all { it.verificationStatus == VerificationStatus.AWAITING_HARDWARE_VERIFICATION })
    }

    @Test
    fun `providers handle missing hardware and permissions gracefully without crashing`() {
        val phoneProvider = PhoneSensorProvider(context)
        // Robolectric default has no physical magnetometer unless shadowed
        if (!phoneProvider.isAvailable.value) {
            assertEquals(ConnectionStatus.UNAVAILABLE, phoneProvider.status.value)
            assertFalse(phoneProvider.start())
        }

        val externalManager = ExternalDeviceManager(context)
        val devices = externalManager.refreshAllDiscovery()
        assertNotNull(devices)
        assertFalse(externalManager.audioProvider.hasRecordPermission())
        assertFalse(externalManager.bluetoothProvider.hasPermissions())
    }

    @Test
    fun `admob configuration defaults to official Google test ad unit IDs`() {
        assertTrue(AdMobConfig.bannerAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdMobConfig.interstitialAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdMobConfig.rewardedAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
    }
}
