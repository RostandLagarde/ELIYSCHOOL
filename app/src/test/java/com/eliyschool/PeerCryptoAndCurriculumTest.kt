package com.eliyschool

import com.eliyschool.data.local.ClassLevel
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eliyschool.data.seed.CurriculumSeeder
import com.eliyschool.p2p.PeerCryptoEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PeerCryptoAndCurriculumTest {

    @Test
    fun `ecdh aes gcm handshake succeeds with matching room code and blocks wrong code`() {
        val alice = PeerCryptoEngine("CMR2026")
        val bob = PeerCryptoEngine("CMR2026")
        val eve = PeerCryptoEngine("WRONG99")

        val aliceOk = alice.verifyAndEstablishSession(
            remotePeerId = "BOB-1",
            localPeerId = "ALICE-1",
            remotePubKeyBase64 = bob.localPublicKeyBase64(),
            remoteHmacBase64 = bob.signHandshake("BOB-1")
        )
        val bobOk = bob.verifyAndEstablishSession(
            remotePeerId = "ALICE-1",
            localPeerId = "BOB-1",
            remotePubKeyBase64 = alice.localPublicKeyBase64(),
            remoteHmacBase64 = alice.signHandshake("ALICE-1")
        )
        assertTrue(aliceOk)
        assertTrue(bobOk)
        assertEquals(alice.safetyFingerprint, bob.safetyFingerprint)

        // Intruder without matching room code is rejected
        val intruderAccepted = alice.verifyAndEstablishSession(
            remotePeerId = "EVE-1",
            localPeerId = "ALICE-1",
            remotePubKeyBase64 = eve.localPublicKeyBase64(),
            remoteHmacBase64 = eve.signHandshake("EVE-1")
        )
        assertFalse(intruderAccepted)

        // Encrypted message roundtrip & replay protection
        val frame = alice.encryptFrame("Hello from Yaounde!")
        assertFalse(frame.contains("Yaounde"))
        val decrypted = bob.decryptFrame(frame)
        assertEquals("Hello from Yaounde!", decrypted)

        // Replaying the same encrypted frame must fail
        assertNull(bob.decryptFrame(frame))
    }

    @Test
    fun `bundled curriculum index covers all 13 class levels with lesson titles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val json = context.assets.open(CurriculumSeeder.ASSET_NAME).bufferedReader().use { it.readText() }
        val index = CurriculumSeeder.parse(json)

        val coveredLevels = index.subjects.map { it.classLevel }.toSet()
        for (level in ClassLevel.entries) {
            assertTrue("Missing subjects for ${level.displayName}", level.name in coveredLevels)
        }
        for (subject in index.subjects) {
            assertTrue("No lessons for ${subject.id}", index.lessons.any { it.subjectId == subject.id })
        }
        // The index only carries titles: lesson text is downloaded from the server when opened.
        for (lesson in index.lessons) {
            assertTrue("No server hash for ${lesson.id}", lesson.contentHash.length == 40)
            assertFalse("Index lesson ${lesson.id} should not be marked downloaded", lesson.downloaded)
            assertFalse("Index lesson ${lesson.id} should not carry text", lesson.hasContent())
        }
        assertNotNull(index.subjects.find { it.classLevel == ClassLevel.UPPER_SIXTH.name })
        val class1 = index.subjects.filter { it.classLevel == ClassLevel.CLASS_1.name }
        assertEquals(10, class1.size)
    }

    @Test
    fun `a downloaded lesson from the server parses with its exercise`() {
        val json = org.json.JSONObject(
            """{"id":"c1_eng_w01","subjectId":"c1_eng","orderIndex":1,"title":"Greetings","durationMinutes":45,
            "objectives":"I can greet.","conceptBody":"We greet people.","workedExample":"Good morning.",
            "keyTakeaways":"Week 1","mustMemorise":"Say please.","exercise":"What do you say?|||Good morning.",
            "practicePrompt":"In the evening we say","practiceOptions":"Good evening|||Good morning",
            "practiceCorrectIndex":0,"practiceExplanation":"","xpReward":35,"hash":"0123456789012345678901234567890123456789"}"""
        )
        val lesson = CurriculumSeeder.parseLesson(json)
        assertTrue(lesson.downloaded)
        assertTrue(lesson.hasContent())
        assertEquals(listOf("What do you say?" to "Good morning."), lesson.exerciseList())
        assertEquals("0123456789012345678901234567890123456789", lesson.contentHash)
    }
}
