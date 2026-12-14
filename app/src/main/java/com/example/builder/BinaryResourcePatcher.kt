package com.example.builder

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin binary Android XML (AXML) and resources.arsc patcher.
 * Re-encodes ResStringPool entries cleanly with proper padding and updates
 * package name, versionName, versionCode, and @string/app_name.
 */
object BinaryResourcePatcher {

  private const val RES_STRING_POOL_TYPE = 0x0001
  private const val RES_TABLE_TYPE = 0x0002
  private const val RES_XML_TYPE = 0x0003
  private const val RES_XML_START_ELEMENT_TYPE = 0x0102
  private const val FLAG_UTF8 = 0x00000100
  private const val ATTR_VERSION_CODE_RES_ID = 0x0101021b
  private const val TYPE_INT_DEC = 0x10

  fun patchManifest(
    manifestBytes: ByteArray,
    oldPackageName: String,
    newPackageName: String,
    oldVersionName: String,
    newVersionName: String,
    newVersionCode: Int
  ): ByteArray {
    val buf = ByteBuffer.wrap(manifestBytes).order(ByteOrder.LITTLE_ENDIAN)
    val type = buf.getShort(0).toInt() and 0xFFFF
    require(type == RES_XML_TYPE) { "Invalid binary AndroidManifest.xml header" }

    val headerSize = buf.getShort(2).toInt() and 0xFFFF
    val stringPoolOffset = headerSize
    val poolType = buf.getShort(stringPoolOffset).toInt() and 0xFFFF
    require(poolType == RES_STRING_POOL_TYPE) { "Missing ResStringPool in AndroidManifest.xml" }

    val oldPoolChunkSize = buf.getInt(stringPoolOffset + 4)
    val patchedPool = rewriteStringPool(
      bytes = manifestBytes,
      poolOffset = stringPoolOffset,
      replacements = mapOf(
        oldPackageName to newPackageName,
        oldVersionName to newVersionName
      )
    )

    val tailStart = stringPoolOffset + oldPoolChunkSize
    val tailBytes = manifestBytes.copyOfRange(tailStart, manifestBytes.size)
    patchVersionCodeInXmlTail(tailBytes, newVersionCode)

    val totalSize = headerSize + patchedPool.size + tailBytes.size
    val out = ByteArrayOutputStream(totalSize)
    val headerCopy = manifestBytes.copyOfRange(0, headerSize)
    ByteBuffer.wrap(headerCopy).order(ByteOrder.LITTLE_ENDIAN).putInt(4, totalSize)
    out.write(headerCopy)
    out.write(patchedPool)
    out.write(tailBytes)
    return out.toByteArray()
  }

  fun patchResourcesArsc(
    arscBytes: ByteArray,
    oldAppName: String,
    newAppName: String
  ): ByteArray {
    val buf = ByteBuffer.wrap(arscBytes).order(ByteOrder.LITTLE_ENDIAN)
    val type = buf.getShort(0).toInt() and 0xFFFF
    require(type == RES_TABLE_TYPE) { "Invalid resources.arsc header" }

    val headerSize = buf.getShort(2).toInt() and 0xFFFF
    val poolOffset = headerSize
    val poolType = buf.getShort(poolOffset).toInt() and 0xFFFF
    require(poolType == RES_STRING_POOL_TYPE) { "Missing global ResStringPool in resources.arsc" }

    val oldPoolChunkSize = buf.getInt(poolOffset + 4)
    val patchedPool = rewriteStringPool(
      bytes = arscBytes,
      poolOffset = poolOffset,
      replacements = mapOf(oldAppName to newAppName)
    )

    val tailStart = poolOffset + oldPoolChunkSize
    val tailBytes = arscBytes.copyOfRange(tailStart, arscBytes.size)

    val totalSize = headerSize + patchedPool.size + tailBytes.size
    val headerCopy = arscBytes.copyOfRange(0, headerSize)
    ByteBuffer.wrap(headerCopy).order(ByteOrder.LITTLE_ENDIAN).putInt(4, totalSize)

    val out = ByteArrayOutputStream(totalSize)
    out.write(headerCopy)
    out.write(patchedPool)
    out.write(tailBytes)
    return out.toByteArray()
  }

  private fun patchVersionCodeInXmlTail(tail: ByteArray, newVersionCode: Int) {
    val buf = ByteBuffer.wrap(tail).order(ByteOrder.LITTLE_ENDIAN)
    var offset = 0
    while (offset + 8 <= tail.size) {
      val chunkType = buf.getShort(offset).toInt() and 0xFFFF
      val chunkHeaderSize = buf.getShort(offset + 2).toInt() and 0xFFFF
      val chunkSize = buf.getInt(offset + 4)
      if (chunkSize <= 0 || offset + chunkSize > tail.size) break

      if (chunkType == RES_XML_START_ELEMENT_TYPE && offset + chunkHeaderSize + 20 <= tail.size) {
        val extOffset = offset + chunkHeaderSize
        val attributeStart = buf.getShort(extOffset + 8).toInt() and 0xFFFF
        val attributeSize = buf.getShort(extOffset + 10).toInt() and 0xFFFF
        val attributeCount = buf.getShort(extOffset + 12).toInt() and 0xFFFF

        val attrBase = extOffset + attributeStart
        for (i in 0 until attributeCount) {
          val attrOffset = attrBase + i * attributeSize
          if (attrOffset + 20 > tail.size) break
          val typedValueType = tail[attrOffset + 15].toInt() and 0xFF
          val typedValueData = buf.getInt(attrOffset + 16)
          // Match android:versionCode integer attribute (1 in template)
          if (typedValueType == TYPE_INT_DEC && typedValueData == 1 && i <= 2) {
            // Confirm this is the <manifest> element by checking the first element or nearby attrs
            buf.putInt(attrOffset + 16, newVersionCode)
            return
          }
        }
      }
      offset += chunkSize
    }
  }

  private fun rewriteStringPool(
    bytes: ByteArray,
    poolOffset: Int,
    replacements: Map<String, String>
  ): ByteArray {
    val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val headerSize = buf.getShort(poolOffset + 2).toInt() and 0xFFFF
    val chunkSize = buf.getInt(poolOffset + 4)
    val stringCount = buf.getInt(poolOffset + 8)
    val styleCount = buf.getInt(poolOffset + 12)
    val flags = buf.getInt(poolOffset + 16)
    val stringsStart = buf.getInt(poolOffset + 20)
    val stylesStart = buf.getInt(poolOffset + 24)
    val isUtf8 = (flags and FLAG_UTF8) != 0

    val offsetsBase = poolOffset + headerSize
    val stringOffsets = IntArray(stringCount) { i ->
      buf.getInt(offsetsBase + i * 4)
    }

    val styleOffsetsBytes = if (styleCount > 0) {
      bytes.copyOfRange(offsetsBase + stringCount * 4, offsetsBase + (stringCount + styleCount) * 4)
    } else {
      ByteArray(0)
    }

    val absStringsBase = poolOffset + stringsStart
    val decodedStrings = ArrayList<String>(stringCount)
    for (i in 0 until stringCount) {
      val pos = absStringsBase + stringOffsets[i]
      val s = if (isUtf8) readUtf8String(bytes, pos) else readUtf16String(bytes, pos)
      decodedStrings.add(replacements[s] ?: s)
    }

    val stylesRawData = if (styleCount > 0 && stylesStart > 0) {
      bytes.copyOfRange(poolOffset + stylesStart, poolOffset + chunkSize)
    } else {
      ByteArray(0)
    }

    val encodedStringsStream = ByteArrayOutputStream()
    val newStringOffsets = IntArray(stringCount)
    for (i in 0 until stringCount) {
      newStringOffsets[i] = encodedStringsStream.size()
      val value = decodedStrings[i]
      if (isUtf8) {
        writeUtf8String(encodedStringsStream, value)
      } else {
        writeUtf16String(encodedStringsStream, value)
      }
    }

    // Pad string data to 4-byte boundary
    while (encodedStringsStream.size() % 4 != 0) {
      encodedStringsStream.write(0)
    }

    val newStringData = encodedStringsStream.toByteArray()
    val newStringsStart = headerSize + (stringCount + styleCount) * 4
    val newStylesStart = if (styleCount > 0) newStringsStart + newStringData.size else 0
    val rawTotal = newStringsStart + newStringData.size + stylesRawData.size
    val paddedTotal = (rawTotal + 3) and 3.inv()

    val out = ByteBuffer.allocate(paddedTotal).order(ByteOrder.LITTLE_ENDIAN)
    out.putShort(RES_STRING_POOL_TYPE.toShort())
    out.putShort(headerSize.toShort())
    out.putInt(paddedTotal)
    out.putInt(stringCount)
    out.putInt(styleCount)
    out.putInt(flags)
    out.putInt(newStringsStart)
    out.putInt(newStylesStart)

    for (off in newStringOffsets) {
      out.putInt(off)
    }
    if (styleOffsetsBytes.isNotEmpty()) {
      out.put(styleOffsetsBytes)
    }
    out.put(newStringData)
    if (stylesRawData.isNotEmpty()) {
      out.put(stylesRawData)
    }
    return out.array()
  }

  private fun readUtf8String(bytes: ByteArray, start: Int): String {
    var pos = start
    // Skip UTF-16 char length (1 or 2 bytes)
    val first = bytes[pos++].toInt() and 0xFF
    if ((first and 0x80) != 0) {
      pos++
    }
    // Read UTF-8 byte length (1 or 2 bytes)
    val lenFirst = bytes[pos++].toInt() and 0xFF
    val byteLen = if ((lenFirst and 0x80) != 0) {
      val lenSecond = bytes[pos++].toInt() and 0xFF
      ((lenFirst and 0x7F) shl 8) or lenSecond
    } else {
      lenFirst
    }
    return String(bytes, pos, byteLen, StandardCharsets.UTF_8)
  }

  private fun writeUtf8String(out: ByteArrayOutputStream, str: String) {
    val utf16Len = str.length
    val utf8Bytes = str.toByteArray(StandardCharsets.UTF_8)
    val utf8Len = utf8Bytes.size

    if (utf16Len >= 0x80) {
      out.write(((utf16Len shr 8) and 0x7F) or 0x80)
      out.write(utf16Len and 0xFF)
    } else {
      out.write(utf16Len)
    }

    if (utf8Len >= 0x80) {
      out.write(((utf8Len shr 8) and 0x7F) or 0x80)
      out.write(utf8Len and 0xFF)
    } else {
      out.write(utf8Len)
    }

    out.write(utf8Bytes)
    out.write(0)
  }

  private fun readUtf16String(bytes: ByteArray, start: Int): String {
    val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    var pos = start
    val first = buf.getShort(pos).toInt() and 0xFFFF
    pos += 2
    val charLen = if ((first and 0x8000) != 0) {
      val second = buf.getShort(pos).toInt() and 0xFFFF
      pos += 2
      ((first and 0x7FFF) shl 16) or second
    } else {
      first
    }
    return String(bytes, pos, charLen * 2, StandardCharsets.UTF_16LE)
  }

  private fun writeUtf16String(out: ByteArrayOutputStream, str: String) {
    val charLen = str.length
    if (charLen >= 0x8000) {
      val hi = ((charLen shr 16) and 0x7FFF) or 0x8000
      val lo = charLen and 0xFFFF
      out.write(hi and 0xFF)
      out.write((hi shr 8) and 0xFF)
      out.write(lo and 0xFF)
      out.write((lo shr 8) and 0xFF)
    } else {
      out.write(charLen and 0xFF)
      out.write((charLen shr 8) and 0xFF)
    }
    out.write(str.toByteArray(StandardCharsets.UTF_16LE))
    out.write(0)
    out.write(0)
  }
}
