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

    assertEquals(json, readBackupJson(ByteArrayInputStream(bytes), maxBytes = bytes.size))
  }

  @Test
  fun readBackupJson_rejectsInputLargerThanLimit() {
    try {
      readBackupJson(ByteArrayInputStream("12345".toByteArray()), maxBytes = 4)
      fail("Expected an oversized backup to be rejected.")
    } catch (expected: IOException) {
      assertEquals(
        "Backup file is too large. Maximum supported size is 4 MiB.",
        expected.message,
      )
    }
  }

  @Test
  fun readBackupJson_handlesStreamsThatTemporarilyReturnZeroBytes() {
    val bytes = """{"status":"ok"}""".toByteArray()
    val input = object : ByteArrayInputStream(bytes) {
      private var returnZero = true

      override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (returnZero) {
          returnZero = false
          return 0
        }
        return super.read(buffer, offset, length)
      }
    }

    assertEquals(String(bytes, Charsets.UTF_8), readBackupJson(input, maxBytes = bytes.size))
  }

  @Test
  fun readBackupJson_acceptsShortReadsUntilEndOfStream() {
    val bytes = """{"status":"partial"}""".toByteArray()
    val input = object : ByteArrayInputStream(bytes) {
      override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, minOf(length, 2))
    }

    assertEquals(String(bytes, Charsets.UTF_8), readBackupJson(input, maxBytes = bytes.size))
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
