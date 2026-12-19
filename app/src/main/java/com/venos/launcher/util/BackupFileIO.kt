package com.venos.launcher.util

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Reads a backup as UTF-8 while enforcing a size ceiling before allocating
 * an unbounded String. The caller owns and closes [input].
 */
@Throws(IOException::class)
fun readBackupJson(input: InputStream, maxBytes: Int = MAX_BACKUP_BYTES): String {
  require(maxBytes > 0) { "Maximum backup size must be positive." }

  val output = ByteArrayOutputStream(minOf(8 * 1024, maxBytes))
  val buffer = ByteArray(8 * 1024)
  var total = 0

  while (true) {
    val count = input.read(buffer)
    if (count < 0) break
    if (count == 0) {
      val singleByte = input.read()
      if (singleByte < 0) break
      if (total == maxBytes) {
        throw IOException("Backup file is too large. Maximum supported size is 4 MiB.")
      }
      output.write(singleByte)
      total += 1
      continue
    }
    if (count > maxBytes - total) {
      throw IOException("Backup file is too large. Maximum supported size is 4 MiB.")
    }
    output.write(buffer, 0, count)
    total += count
  }

  return String(output.toByteArray(), Charsets.UTF_8)
}

const val MAX_BACKUP_BYTES = 4 * 1024 * 1024
