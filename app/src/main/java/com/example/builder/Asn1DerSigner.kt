package com.example.builder

import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin offline APK Signer supporting:
 * - Persistent per-device RSA-2048 signing keypair & DER-encoded X.509 certificate
 * - APK Signature Scheme v1 (JAR META-INF/MANIFEST.MF, BUSHBOT.SF, BUSHBOT.RSA)
 * - APK Signature Scheme v2 (APK Sig Block 42)
 * - 4-byte zipaligning for uncompressed entries (e.g., resources.arsc)
 */
object Asn1DerSigner {

  private const val APK_SIG_BLOCK_MAGIC_LO = 0x20676953204b5041L // "APK Sig "
  private const val APK_SIG_BLOCK_MAGIC_HI = 0x3234206b636f6c42L // "Block 42"
  private const val APK_SIGNATURE_SCHEME_V2_BLOCK_ID = 0x7109871a
  private const val SIG_ALG_RSA_PKCS1_SHA256 = 0x0103
  private const val CHUNK_SIZE = 1024 * 1024

  // OIDs
  private val OID_RSA_ENCRYPTION = intArrayOf(1, 2, 840, 113549, 1, 1, 1)
  private val OID_SHA256_WITH_RSA = intArrayOf(1, 2, 840, 113549, 1, 1, 11)
  private val OID_SHA256 = intArrayOf(2, 16, 840, 1, 101, 3, 4, 2, 1)
  private val OID_PKCS7_DATA = intArrayOf(1, 2, 840, 113549, 1, 7, 1)
  private val OID_PKCS7_SIGNED_DATA = intArrayOf(1, 2, 840, 113549, 1, 7, 2)
  private val OID_CN = intArrayOf(2, 5, 4, 3)
  private val OID_O = intArrayOf(2, 5, 4, 10)

  data class SigningIdentity(
    val privateKey: PrivateKey,
    val publicKey: PublicKey,
    val x509CertDer: ByteArray,
    val sha256Fingerprint: String
  )

  fun loadOrCreateIdentity(keystoreDir: File): SigningIdentity {
    keystoreDir.mkdirs()
    val privFile = File(keystoreDir, "bushbot_signing_key.pk8")
    val pubFile = File(keystoreDir, "bushbot_signing_pub.der")
    val certFile = File(keystoreDir, "bushbot_signing_cert.der")

    if (privFile.exists() && pubFile.exists() && certFile.exists()) {
      return try {
        val kf = KeyFactory.getInstance("RSA")
        val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privFile.readBytes()))
        val pub = kf.generatePublic(X509EncodedKeySpec(pubFile.readBytes()))
        val cert = certFile.readBytes()
        SigningIdentity(priv, pub, cert, formatFingerprint(cert))
      } catch (_: Exception) {
        generateAndSaveIdentity(privFile, pubFile, certFile)
      }
    }
    return generateAndSaveIdentity(privFile, pubFile, certFile)
  }

  private fun generateAndSaveIdentity(
    privFile: File,
    pubFile: File,
    certFile: File
  ): SigningIdentity {
    val kpg = KeyPairGenerator.getInstance("RSA")
    kpg.initialize(2048)
    val kp = kpg.generateKeyPair()
    val certDer = buildSelfSignedX509Certificate(kp)
    privFile.writeBytes(kp.private.encoded)
    pubFile.writeBytes(kp.public.encoded)
    certFile.writeBytes(certDer)
    return SigningIdentity(kp.private, kp.public, certDer, formatFingerprint(certDer))
  }

  fun formatFingerprint(certDer: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(certDer)
    return digest.joinToString(":") { "%02X".format(it) }
  }

  /**
   * Packages all entries with 4-byte alignment on STORED entries (such as resources.arsc),
   * injects APK v1 JAR signature files, and inserts APK Signature Scheme v2 block.
   */
  fun packageAlignedAndSignApk(
    entries: Map<String, ByteArray>,
    identity: SigningIdentity,
    outputApk: File
  ) {
    val manifestEntries = LinkedHashMap<String, ByteArray>()
    for ((name, data) in entries.toSortedMap()) {
      if (!name.startsWith("META-INF/")) {
        manifestEntries[name] = data
      }
    }

    // 1. Build v1 JAR signature entries
    val manifestMf = buildManifestMf(manifestEntries)
    val certSf = buildSignatureFile(manifestMf)
    val pkcs7Block = buildPkcs7SignedData(certSf, identity)

    val allEntries = LinkedHashMap<String, ByteArray>()
    allEntries["META-INF/MANIFEST.MF"] = manifestMf
    allEntries["META-INF/BUSHBOT.SF"] = certSf
    allEntries["META-INF/BUSHBOT.RSA"] = pkcs7Block
    allEntries.putAll(manifestEntries)

    // 2. Write zipaligned APK (resources.arsc & PNGs STORED + 4-byte aligned)
    val unsignedBytes = buildExactAlignedZip(allEntries)

    // 3. Inject APK Signature Scheme v2 block
    val v2SignedBytes = injectV2SignatureBlock(unsignedBytes, identity)
    outputApk.parentFile?.mkdirs()
    outputApk.writeBytes(v2SignedBytes)
  }

  private fun buildExactAlignedZip(entries: Map<String, ByteArray>): ByteArray {
    data class WrittenEntry(
      val nameBytes: ByteArray,
      val method: Int,
      val crc: Long,
      val compressedData: ByteArray,
      val uncompressedSize: Int,
      val localHeaderOffset: Long,
      val extraBytes: ByteArray
    )

    val out = ByteArrayOutputStream()
    val written = ArrayList<WrittenEntry>(entries.size)

    for ((name, rawData) in entries) {
      val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
      val crc = CRC32().apply { update(rawData) }.value
      val storeUncompressed = name == "resources.arsc" || name.endsWith(".png")

      val method: Int
      val payload: ByteArray
      if (storeUncompressed) {
        method = 0 // STORED
        payload = rawData
      } else {
        method = 8 // DEFLATED
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
        deflater.setInput(rawData)
        deflater.finish()
        val compOut = ByteArrayOutputStream(rawData.size)
        val buf = ByteArray(4096)
        while (!deflater.finished()) {
          val n = deflater.deflate(buf)
          compOut.write(buf, 0, n)
        }
        deflater.end()
        payload = compOut.toByteArray()
      }

      val localHeaderOffset = out.size().toLong()
      val extraBytes = if (storeUncompressed) {
        val dataStartWithoutExtra = localHeaderOffset + 30 + nameBytes.size
        val pad = ((4 - (dataStartWithoutExtra % 4)) % 4).toInt()
        ByteArray(pad)
      } else {
        ByteArray(0)
      }

      // Write Local File Header (30 bytes)
      val lh = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN)
      lh.putInt(0x04034b50) // Signature
      lh.putShort(20) // Version needed
      lh.putShort(0x0800.toShort()) // UTF-8 flag
      lh.putShort(method.toShort())
      lh.putShort(0) // Mod time
      lh.putShort(0x5421) // Mod date
      lh.putInt(crc.toInt())
      lh.putInt(payload.size)
      lh.putInt(rawData.size)
      lh.putShort(nameBytes.size.toShort())
      lh.putShort(extraBytes.size.toShort())

      out.write(lh.array())
      out.write(nameBytes)
      if (extraBytes.isNotEmpty()) out.write(extraBytes)
      out.write(payload)

      written.add(
        WrittenEntry(
          nameBytes = nameBytes,
          method = method,
          crc = crc,
          compressedData = payload,
          uncompressedSize = rawData.size,
          localHeaderOffset = localHeaderOffset,
          extraBytes = extraBytes
        )
      )
    }

    val cdOffset = out.size().toLong()
    val cdStream = ByteArrayOutputStream()
    for (w in written) {
      val cdh = ByteBuffer.allocate(46).order(ByteOrder.LITTLE_ENDIAN)
      cdh.putInt(0x02014b50) // Central file header signature
      cdh.putShort(20) // Version made by
      cdh.putShort(20) // Version needed
      cdh.putShort(0x0800.toShort()) // UTF-8 flag
      cdh.putShort(w.method.toShort())
      cdh.putShort(0)
      cdh.putShort(0x5421)
      cdh.putInt(w.crc.toInt())
      cdh.putInt(w.compressedData.size)
      cdh.putInt(w.uncompressedSize)
      cdh.putShort(w.nameBytes.size.toShort())
      cdh.putShort(0) // extra len in CD = 0
      cdh.putShort(0) // comment len = 0
      cdh.putShort(0) // disk number
      cdh.putShort(0) // internal attrs
      cdh.putInt(0) // external attrs
      cdh.putInt(w.localHeaderOffset.toInt())

      cdStream.write(cdh.array())
      cdStream.write(w.nameBytes)
    }

    val cdBytes = cdStream.toByteArray()
    out.write(cdBytes)

    val eocd = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
    eocd.putInt(0x06054b50)
    eocd.putShort(0)
    eocd.putShort(0)
    eocd.putShort(written.size.toShort())
    eocd.putShort(written.size.toShort())
    eocd.putInt(cdBytes.size)
    eocd.putInt(cdOffset.toInt())
    eocd.putShort(0)
    out.write(eocd.array())

    return out.toByteArray()
  }

  private fun buildManifestMf(entries: Map<String, ByteArray>): ByteArray {
    val sb = StringBuilder()
    sb.append("Manifest-Version: 1.0\r\n")
    sb.append("Created-By: Bushtech Dev Offline Signer\r\n\r\n")
    val sha256 = MessageDigest.getInstance("SHA-256")
    for ((name, bytes) in entries) {
      val digest = Base64.getEncoder().encodeToString(sha256.digest(bytes))
      sb.append("Name: ").append(name).append("\r\n")
      sb.append("SHA-256-Digest: ").append(digest).append("\r\n\r\n")
    }
    return sb.toString().toByteArray(StandardCharsets.UTF_8)
  }

  private fun buildSignatureFile(manifestBytes: ByteArray): ByteArray {
    val sha256 = MessageDigest.getInstance("SHA-256")
    val wholeDigest = Base64.getEncoder().encodeToString(sha256.digest(manifestBytes))
    val sb = StringBuilder()
    sb.append("Signature-Version: 1.0\r\n")
    sb.append("Created-By: Bushtech Dev Offline Signer\r\n")
    sb.append("SHA-256-Digest-Manifest: ").append(wholeDigest).append("\r\n\r\n")

    val manifestText = String(manifestBytes, StandardCharsets.UTF_8)
    val sections = manifestText.split("\r\n\r\n")
    // Section 0 is main attributes; remaining non-empty sections are per-entry
    for (i in 1 until sections.size) {
      val sec = sections[i]
      if (sec.isBlank()) continue
      val sectionWithTrailingCrLf = "$sec\r\n\r\n"
      val firstLine = sec.lineSequence().firstOrNull() ?: continue
      if (!firstLine.startsWith("Name: ")) continue
      val secDigest = Base64.getEncoder().encodeToString(
        sha256.digest(sectionWithTrailingCrLf.toByteArray(StandardCharsets.UTF_8))
      )
      sb.append(firstLine).append("\r\n")
      sb.append("SHA-256-Digest: ").append(secDigest).append("\r\n\r\n")
    }
    return sb.toString().toByteArray(StandardCharsets.UTF_8)
  }

  private fun injectV2SignatureBlock(zipBytes: ByteArray, identity: SigningIdentity): ByteArray {
    // Locate EOCD (last 22 bytes since comment length = 0)
    val eocdOffset = findEocdOffset(zipBytes)
    val buf = ByteBuffer.wrap(zipBytes).order(ByteOrder.LITTLE_ENDIAN)
    val cdSize = buf.getInt(eocdOffset + 12)
    val cdOffset = buf.getInt(eocdOffset + 16)

    val beforeCd = zipBytes.copyOfRange(0, cdOffset)
    val cdBytes = zipBytes.copyOfRange(cdOffset, cdOffset + cdSize)
    val eocdBytes = zipBytes.copyOfRange(eocdOffset, zipBytes.size)

    // Compute APK v2 chunked SHA-256 digest over (beforeCd, cdBytes, eocdBytes)
    val rootDigest = computeApkV2Digest(beforeCd, cdBytes, eocdBytes)

    // Build SignerData:
    // SignedData: digests, certificates, additionalAttributes (empty)
    val digestEntry = lengthPrefixed(
      ByteBuffer.allocate(4 + 4 + rootDigest.size).order(ByteOrder.LITTLE_ENDIAN).apply {
        putInt(SIG_ALG_RSA_PKCS1_SHA256)
        putInt(rootDigest.size)
        put(rootDigest)
      }.array()
    )
    val digestsList = lengthPrefixed(digestEntry)
    val certsList = lengthPrefixed(lengthPrefixed(identity.x509CertDer))
    val additionalAttrs = ByteArray(0)

    val signedDataRaw = ByteArrayOutputStream().apply {
      write(digestsList)
      write(certsList)
      write(lengthPrefixed(additionalAttrs))
    }.toByteArray()

    // Sign SignedData using SHA256withRSA
    val sig = Signature.getInstance("SHA256withRSA")
    sig.initSign(identity.privateKey)
    sig.update(signedDataRaw)
    val signatureBytes = sig.sign()

    val sigEntry = lengthPrefixed(
      ByteBuffer.allocate(4 + 4 + signatureBytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
        putInt(SIG_ALG_RSA_PKCS1_SHA256)
        putInt(signatureBytes.size)
        put(signatureBytes)
      }.array()
    )
    val signaturesList = lengthPrefixed(sigEntry)
    val publicKeyBytes = identity.publicKey.encoded

    val signerBytes = ByteArrayOutputStream().apply {
      write(lengthPrefixed(signedDataRaw))
      write(signaturesList)
      write(lengthPrefixed(publicKeyBytes))
    }.toByteArray()

    val signersBlock = lengthPrefixed(lengthPrefixed(signerBytes))

    // Construct ID-value pair inside APK Signing Block:
    // uint64 pairSize = 4 (id) + signersBlock.size
    // uint32 id = APK_SIGNATURE_SCHEME_V2_BLOCK_ID
    // byte[] value = signersBlock
    val pairSize = 4L + signersBlock.size
    val totalSizeOfBlockAfterFirstUint64 = 8L + pairSize + 8L + 16L
    // Pad block to 4096-byte boundary or keep clean exact size; exact size is fully valid!
    val apkSigBlock = ByteBuffer.allocate((8 + totalSizeOfBlockAfterFirstUint64).toInt())
      .order(ByteOrder.LITTLE_ENDIAN)
    apkSigBlock.putLong(totalSizeOfBlockAfterFirstUint64)
    apkSigBlock.putLong(pairSize)
    apkSigBlock.putInt(APK_SIGNATURE_SCHEME_V2_BLOCK_ID)
    apkSigBlock.put(signersBlock)
    apkSigBlock.putLong(totalSizeOfBlockAfterFirstUint64)
    apkSigBlock.putLong(APK_SIG_BLOCK_MAGIC_LO)
    apkSigBlock.putLong(APK_SIG_BLOCK_MAGIC_HI)

    val sigBlockBytes = apkSigBlock.array()
    val newCdOffset = beforeCd.size + sigBlockBytes.size
    val patchedEocd = eocdBytes.copyOf()
    ByteBuffer.wrap(patchedEocd).order(ByteOrder.LITTLE_ENDIAN).putInt(16, newCdOffset)

    return ByteArrayOutputStream(
      beforeCd.size + sigBlockBytes.size + cdBytes.size + patchedEocd.size
    ).apply {
      write(beforeCd)
      write(sigBlockBytes)
      write(cdBytes)
      write(patchedEocd)
    }.toByteArray()
  }

  private fun computeApkV2Digest(
    beforeCd: ByteArray,
    cd: ByteArray,
    eocd: ByteArray
  ): ByteArray {
    // Per APK Signature Scheme v2 spec:
    // Each of the 3 sections is split into 1MB chunks;
    // chunk digest = SHA-256(0xa5 || uint32_le(chunkSize) || chunkBytes)
    // root digest = SHA-256(0x5a || uint32_le(totalChunkCount) || chunkDigest_0 || ...)
    val chunkDigests = ArrayList<ByteArray>()
    val sections = listOf(beforeCd, cd, eocd)
    for (sec in sections) {
      if (sec.isEmpty()) {
        chunkDigests.add(hashChunk(sec, 0, 0))
      } else {
        var off = 0
        while (off < sec.size) {
          val len = minOf(CHUNK_SIZE, sec.size - off)
          chunkDigests.add(hashChunk(sec, off, len))
          off += len
        }
      }
    }

    val topDigest = MessageDigest.getInstance("SHA-256")
    topDigest.update(0x5a.toByte())
    val countBuf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(chunkDigests.size)
    topDigest.update(countBuf.array())
    for (d in chunkDigests) {
      topDigest.update(d)
    }
    return topDigest.digest()
  }

  private fun hashChunk(data: ByteArray, offset: Int, len: Int): ByteArray {
    val md = MessageDigest.getInstance("SHA-256")
    md.update(0xa5.toByte())
    md.update(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(len).array())
    md.update(data, offset, len)
    return md.digest()
  }

  private fun lengthPrefixed(data: ByteArray): ByteArray {
    return ByteBuffer.allocate(4 + data.size)
      .order(ByteOrder.LITTLE_ENDIAN)
      .putInt(data.size)
      .put(data)
      .array()
  }

  private fun findEocdOffset(zipBytes: ByteArray): Int {
    for (i in zipBytes.size - 22 downTo maxOf(0, zipBytes.size - 65557)) {
      if (zipBytes[i] == 0x50.toByte() &&
        zipBytes[i + 1] == 0x4b.toByte() &&
        zipBytes[i + 2] == 0x05.toByte() &&
        zipBytes[i + 3] == 0x06.toByte()
      ) {
        return i
      }
    }
    error("Invalid ZIP: EOCD not found")
  }

  // --- Minimal ASN.1 DER X.509 & PKCS#7 SignedData Builders ---

  private fun buildSelfSignedX509Certificate(kp: KeyPair): ByteArray {
    val serial = derInteger(BigInteger.valueOf(System.currentTimeMillis() and 0x7FFFFFFFL).max(BigInteger.ONE))
    val sigAlgId = derSequence(derOid(OID_SHA256_WITH_RSA), derNull())
    val name = derSequence(
      derSet(derSequence(derOid(OID_CN), derUtf8String("Bushtech Dev Offline Signer"))),
      derSet(derSequence(derOid(OID_O), derUtf8String("Bushtech Dev")))
    )

    val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    val notBefore = derUtcTime(fmt.format(Date(System.currentTimeMillis() - 86_400_000L)))
    val notAfter = derUtcTime("491231235959Z")
    val validity = derSequence(notBefore, notAfter)

    val spki = kp.public.encoded // Already valid X.509 SubjectPublicKeyInfo DER

    // TBSCertificate (v3 = [0] EXPLICIT INTEGER 2)
    val version = derContextExplicit(0, derInteger(BigInteger.valueOf(2)))
    val tbsCertificate = derSequence(
      version,
      serial,
      sigAlgId,
      name,
      validity,
      name,
      spki
    )

    val sig = Signature.getInstance("SHA256withRSA")
    sig.initSign(kp.private)
    sig.update(tbsCertificate)
    val signatureBytes = sig.sign()

    return derSequence(
      tbsCertificate,
      sigAlgId,
      derBitString(signatureBytes)
    )
  }

  private fun buildPkcs7SignedData(sfBytes: ByteArray, identity: SigningIdentity): ByteArray {
    val sig = Signature.getInstance("SHA256withRSA")
    sig.initSign(identity.privateKey)
    sig.update(sfBytes)
    val signatureBytes = sig.sign()

    // Parse issuer & serialNumber from our generated X.509 certificate:
    // Reuse exact issuer & serial generated by extracting from TBS or rebuilding same deterministic fields
    // Wait: extracting issuer & serial directly from certDer TBS guarantees exact match!
    val (issuerDer, serialDer) = extractIssuerAndSerialFromX509(identity.x509CertDer)

    val digestAlgSha256 = derSequence(derOid(OID_SHA256), derNull())
    val digestAlgsSet = derSet(digestAlgSha256)
    val encapContentInfo = derSequence(derOid(OID_PKCS7_DATA))
    val certsImplicit = derContextImplicitConstructed(0, identity.x509CertDer)

    val issuerAndSerial = derSequence(issuerDer, serialDer)
    val sigEncAlg = derSequence(derOid(OID_RSA_ENCRYPTION), derNull())
    val signerInfo = derSequence(
      derInteger(BigInteger.ONE),
      issuerAndSerial,
      digestAlgSha256,
      sigEncAlg,
      derOctetString(signatureBytes)
    )
    val signerInfos = derSet(signerInfo)

    val signedData = derSequence(
      derInteger(BigInteger.ONE),
      digestAlgsSet,
      encapContentInfo,
      certsImplicit,
      signerInfos
    )

    return derSequence(
      derOid(OID_PKCS7_SIGNED_DATA),
      derContextExplicit(0, signedData)
    )
  }

  private fun extractIssuerAndSerialFromX509(certDer: ByteArray): Pair<ByteArray, ByteArray> {
    // Certificate ::= SEQUENCE { tbsCertificate, signatureAlgorithm, signatureValue }
    val certChildren = readDerSequenceChildren(certDer)
    val tbsChildren = readDerSequenceChildren(certChildren[0])
    // In v3: [0]=version, [1]=serial, [2]=sigAlg, [3]=issuer
    // In v1: [0]=serial, [1]=sigAlg, [2]=issuer
    val hasExplicitVersion = (tbsChildren[0][0].toInt() and 0xFF) == 0xA0
    val serial = if (hasExplicitVersion) tbsChildren[1] else tbsChildren[0]
    val issuer = if (hasExplicitVersion) tbsChildren[3] else tbsChildren[2]
    return issuer to serial
  }

  private fun readDerSequenceChildren(tlv: ByteArray): List<ByteArray> {
    val (_, contentStart, contentEnd) = parseTlvBounds(tlv, 0)
    val children = ArrayList<ByteArray>()
    var pos = contentStart
    while (pos < contentEnd) {
      val (_, _, childEnd) = parseTlvBounds(tlv, pos)
      children.add(tlv.copyOfRange(pos, childEnd))
      pos = childEnd
    }
    return children
  }

  private fun parseTlvBounds(data: ByteArray, offset: Int): Triple<Int, Int, Int> {
    val tag = data[offset].toInt() and 0xFF
    val lenByte = data[offset + 1].toInt() and 0xFF
    var pos = offset + 2
    val len = if ((lenByte and 0x80) == 0) {
      lenByte
    } else {
      val count = lenByte and 0x7F
      var v = 0
      repeat(count) {
        v = (v shl 8) or (data[pos++].toInt() and 0xFF)
      }
      v
    }
    return Triple(tag, pos, pos + len)
  }

  private fun derTag(tag: Int, content: ByteArray): ByteArray {
    val out = ByteArrayOutputStream()
    out.write(tag)
    val len = content.size
    when {
      len < 0x80 -> out.write(len)
      len <= 0xFF -> {
        out.write(0x81)
        out.write(len)
      }
      len <= 0xFFFF -> {
        out.write(0x82)
        out.write((len shr 8) and 0xFF)
        out.write(len and 0xFF)
      }
      else -> {
        out.write(0x83)
        out.write((len shr 16) and 0xFF)
        out.write((len shr 8) and 0xFF)
        out.write(len and 0xFF)
      }
    }
    out.write(content)
    return out.toByteArray()
  }

  private fun derSequence(vararg items: ByteArray): ByteArray {
    val content = ByteArrayOutputStream()
    items.forEach { content.write(it) }
    return derTag(0x30, content.toByteArray())
  }

  private fun derSet(vararg items: ByteArray): ByteArray {
    val content = ByteArrayOutputStream()
    items.forEach { content.write(it) }
    return derTag(0x31, content.toByteArray())
  }

  private fun derInteger(value: BigInteger): ByteArray = derTag(0x02, value.toByteArray())

  private fun derBitString(bytes: ByteArray): ByteArray {
    val content = ByteArray(bytes.size + 1)
    content[0] = 0 // unused bits
    System.arraycopy(bytes, 0, content, 1, bytes.size)
    return derTag(0x03, content)
  }

  private fun derOctetString(bytes: ByteArray): ByteArray = derTag(0x04, bytes)

  private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)

  private fun derUtf8String(str: String): ByteArray =
    derTag(0x0C, str.toByteArray(StandardCharsets.UTF_8))

  private fun derUtcTime(utc: String): ByteArray =
    derTag(0x17, utc.toByteArray(StandardCharsets.US_ASCII))

  private fun derContextExplicit(tagNumber: Int, inner: ByteArray): ByteArray =
    derTag(0xA0 or tagNumber, inner)

  private fun derContextImplicitConstructed(tagNumber: Int, inner: ByteArray): ByteArray =
    derTag(0xA0 or tagNumber, inner)

  private fun derOid(arcs: IntArray): ByteArray {
    val out = ByteArrayOutputStream()
    out.write(arcs[0] * 40 + arcs[1])
    for (i in 2 until arcs.size) {
      encodeOidComponent(out, arcs[i])
    }
    return derTag(0x06, out.toByteArray())
  }

  private fun encodeOidComponent(out: ByteArrayOutputStream, value: Int) {
    val bytes = ByteArray(5)
    var v = value
    var idx = 4
    bytes[idx--] = (v and 0x7F).toByte()
    v = v ushr 7
    while (v > 0) {
      bytes[idx--] = ((v and 0x7F) or 0x80).toByte()
      v = v ushr 7
    }
    out.write(bytes, idx + 1, 4 - idx)
  }
}
