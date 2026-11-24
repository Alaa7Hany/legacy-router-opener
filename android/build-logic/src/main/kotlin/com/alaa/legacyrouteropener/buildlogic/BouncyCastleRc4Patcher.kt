package com.alaa.legacyrouteropener.buildlogic

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Label
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes.ASM9
import org.objectweb.asm.Opcodes.F_SAME
import org.objectweb.asm.Opcodes.IF_ICMPNE
import org.objectweb.asm.Opcodes.ILOAD
import org.objectweb.asm.Opcodes.IRETURN

/**
 * Restores the `TLS_RSA_WITH_RC4_128_MD5` and `TLS_RSA_WITH_RC4_128_SHA` lookup mappings in
 * Bouncy Castle's `TlsUtils` class.
 *
 * Bouncy Castle 1.78.1 still supports SSLv3 and RC4 stream records internally, but omits these two
 * legacy RSA/RC4 cipher suite mappings from `TlsUtils`. The app advertises these suites only in
 * its legacy router connection profiles.
 */
object BouncyCastleRc4Patcher {
    private const val TLS_RSA_WITH_RC4_128_MD5 = 4
    private const val TLS_RSA_WITH_RC4_128_SHA = 5

    private const val KEY_EXCHANGE_RSA = 1
    private const val ENCRYPTION_RC4_128 = 2
    private const val MAC_HMAC_MD5 = 1
    private const val MAC_HMAC_SHA1 = 2

    private const val INT_UNARY_DESCRIPTOR = "(I)I"

    private val cipherSuiteMappings = mapOf(
        "getKeyExchangeAlgorithm" to (KEY_EXCHANGE_RSA to KEY_EXCHANGE_RSA),
        "getEncryptionAlgorithm" to (ENCRYPTION_RC4_128 to ENCRYPTION_RC4_128),
        "getMACAlgorithm" to (MAC_HMAC_MD5 to MAC_HMAC_SHA1),
    )

    fun restoreLegacyRsaRc4Mappings(bytes: ByteArray): ByteArray {
        val reader = ClassReader(bytes)
        val writer = ClassWriter(reader, ClassWriter.COMPUTE_MAXS)
        val patchedMethods = mutableSetOf<String>()

        reader.accept(
            object : ClassVisitor(ASM9, writer) {
                override fun visitMethod(
                    access: Int,
                    name: String,
                    descriptor: String,
                    signature: String?,
                    exceptions: Array<out String>?,
                ): MethodVisitor {
                    val delegate = super.visitMethod(access, name, descriptor, signature, exceptions)
                    val values = cipherSuiteMappings[name] ?: return delegate
                    if (descriptor != INT_UNARY_DESCRIPTOR) return delegate

                    patchedMethods.add(name)
                    return Rc4SuiteMappingMethodVisitor(delegate, values)
                }
            },
            0,
        )

        check(patchedMethods == cipherSuiteMappings.keys) {
            "Unexpected Bouncy Castle cipher table: patched $patchedMethods"
        }
        return writer.toByteArray()
    }

    private class Rc4SuiteMappingMethodVisitor(
        delegate: MethodVisitor,
        private val mappedValues: Pair<Int, Int>,
    ) : MethodVisitor(ASM9, delegate) {
        override fun visitCode() {
            super.visitCode()
            emitReturnIfMatches(TLS_RSA_WITH_RC4_128_MD5, mappedValues.first)
            emitReturnIfMatches(TLS_RSA_WITH_RC4_128_SHA, mappedValues.second)
        }

        private fun emitReturnIfMatches(cipherSuite: Int, returnValue: Int) {
            val next = Label()
            visitVarInsn(ILOAD, 0)
            visitLdcInsn(cipherSuite)
            visitJumpInsn(IF_ICMPNE, next)
            visitLdcInsn(returnValue)
            visitInsn(IRETURN)
            visitLabel(next)
            visitFrame(F_SAME, 0, null, 0, null)
        }
    }
}
