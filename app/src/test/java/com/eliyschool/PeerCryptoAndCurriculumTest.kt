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
    fun `bundled curriculum covers all 13 class levels with lessons and questions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val json = context.assets.open(CurriculumSeeder.ASSET_NAME).bufferedReader().use { it.readText() }
        val bundle = CurriculumSeeder.parse(json)

        val coveredLevels = bundle.subjects.map { it.classLevel }.toSet()
        for (level in ClassLevel.entries) {
            assertTrue("Missing subjects for ${level.displayName}", level.name in coveredLevels)
        }
        for (subject in bundle.subjects) {
            assertTrue("No lessons for ${subject.id}", bundle.lessons.any { it.subjectId == subject.id })
            assertTrue("No questions for ${subject.id}", bundle.questions.any { it.subjectId == subject.id })
        }
        for (lesson in bundle.lessons) {
            assertTrue("Bad practice answer in ${lesson.id}", lesson.practiceCorrectIndex in lesson.optionsList().indices)
        }
        for (q in bundle.questions) {
            assertTrue("Bad answer index in ${q.id}", q.correctIndex in q.optionsList().indices)
        }
        assertNotNull(bundle.subjects.find { it.classLevel == ClassLevel.UPPER_SIXTH.name })
        // Primary lessons from the MINEDUB scheme carry points to memorise and an exercise with answers.
        val class1 = bundle.subjects.filter { it.classLevel == ClassLevel.CLASS_1.name }.map { it.id }.toSet()
        assertEquals(10, class1.size)
        bundle.lessons.filter { it.subjectId in class1 }.forEach { lesson ->
            assertTrue("No memorise points in ${lesson.id}", lesson.memoriseList().isNotEmpty())
            assertTrue("No exercise in ${lesson.id}", lesson.exerciseList().all { it.second.isNotBlank() } && lesson.exerciseList().isNotEmpty())
        }
    }
}
