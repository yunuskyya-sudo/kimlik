package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Puan kurallari degismez: bu test kirilirsa motorun ciktisi degismis demektir.
 * Golden dosyayi guncellemek yerine degisikligi geri al.
 */
class ScoringGoldenTest {

    @Test
    fun `scoring engines still produce exactly the recorded results`() {
        val expected = checkNotNull(javaClass.classLoader?.getResourceAsStream("golden/scoring.txt"))
            .bufferedReader().readLines().filter { it.isNotBlank() }
        val actual = ScoringGoldenScenarios.render()

        expected.zip(actual).forEachIndexed { i, (e, a) -> assertEquals("Satır ${i + 1}", e, a) }
        assertEquals(expected.size, actual.size)
    }
}
