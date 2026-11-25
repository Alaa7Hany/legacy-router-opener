package com.alaa.legacyrouteropener.data.network.tls

import org.bouncycastle.crypto.engines.RC4Engine
import org.bouncycastle.tls.AlertDescription
import org.bouncycastle.tls.ProtocolVersion
import org.bouncycastle.tls.TlsFatalAlert
import org.bouncycastle.tls.crypto.TlsCipher
import org.bouncycastle.tls.crypto.TlsDecodeResult
import org.bouncycastle.tls.crypto.TlsEncodeResult
import org.bouncycastle.tls.crypto.impl.TlsSuiteHMac
import org.bouncycastle.util.Arrays

internal class Rc4RecordCipher(
    private val encoder: RC4Engine,
    private val decoder: RC4Engine,
    private val writeMac: TlsSuiteHMac,
    private val readMac: TlsSuiteHMac
) : TlsCipher {
    override fun getCiphertextDecodeLimit(limit: Int) = limit + readMac.size
    override fun getCiphertextEncodeLimit(limit: Int) = limit + writeMac.size
    override fun getPlaintextDecodeLimit(limit: Int) = limit - readMac.size
    override fun getPlaintextEncodeLimit(limit: Int) = limit - writeMac.size

    @Synchronized
    override fun encodePlaintext(sequence: Long, type: Short, version: ProtocolVersion, header: Int,
        bytes: ByteArray, offset: Int, length: Int): TlsEncodeResult {
        val tag = writeMac.calculateMac(sequence, type, null, bytes, offset, length)
        val output = ByteArray(header + length + tag.size)
        encoder.processBytes(bytes, offset, length, output, header)
        encoder.processBytes(tag, 0, tag.size, output, header + length)
        return TlsEncodeResult(output, 0, output.size, type)
    }

    @Synchronized
    override fun decodeCiphertext(sequence: Long, type: Short, version: ProtocolVersion,
        bytes: ByteArray, offset: Int, length: Int): TlsDecodeResult {
        val plaintextLength = getPlaintextDecodeLimit(length)
        if (plaintextLength < 0) throw TlsFatalAlert(AlertDescription.decode_error)
        decoder.processBytes(bytes, offset, length, bytes, offset)
        val tag = readMac.calculateMac(sequence, type, null, bytes, offset, plaintextLength)
        if (!Arrays.constantTimeAreEqual(tag.size, tag, 0, bytes, offset + plaintextLength)) {
            throw TlsFatalAlert(AlertDescription.bad_record_mac)
        }
        return TlsDecodeResult(bytes, offset, plaintextLength, type)
    }

    override fun rekeyDecoder() = throw TlsFatalAlert(AlertDescription.internal_error)
    override fun rekeyEncoder() = throw TlsFatalAlert(AlertDescription.internal_error)
    override fun usesOpaqueRecordTypeDecode() = false
    override fun usesOpaqueRecordTypeEncode() = false
}
