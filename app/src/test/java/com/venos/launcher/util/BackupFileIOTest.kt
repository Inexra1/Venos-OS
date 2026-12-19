package com.venos.launcher.util

import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class BackupFileIOTest {

  @Test
  fun readBackupJson_decodesUtf8AndAcceptsExactLimit() {
    val json = """{"label":"Café"}"""
    val bytes = json.toByteArray(Charsets.UTF_8)

    assertEquals(
      json,
      readBackupJson(ByteArrayInputStream(bytes), maxBytes = bytes.size),
    )
  }

  @Test
  fun readBackupJson_rejectsInputLargerThanLimit() {
    val input = ByteArrayInputStream("12345".toByteArray())

    try {
      readBackupJson(input, maxBytes = 4)
      fail("Expected an oversized backup to be rejected.")
    } catch (expected: IOException) {
      assertEquals(
        "Backup file is too large. Maximum supported size is 4 MiB.",
        expected.message,
      )
    }
  }

  @Test
  fun readBackupJson_rejectsNonPositiveLimit() {
    try {
      readBackupJson(ByteArrayInputStream(byteArrayOf()), maxBytes = 0)
      fail("Expected a non-positive size limit to be rejected.")
    } catch (expected: IllegalArgumentException) {
      assertEquals("Maximum backup size must be positive.", expected.message)
    }
  }
}
