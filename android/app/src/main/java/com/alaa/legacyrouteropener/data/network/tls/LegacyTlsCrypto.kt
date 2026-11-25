package com.alaa.legacyrouteropener.data.network.tls

import org.bouncycastle.crypto.engines.RC4Engine
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.tls.EncryptionAlgorithm
import org.bouncycastle.tls.crypto.TlsCipher
import org.bouncycastle.tls.crypto.TlsCryptoParameters
import org.bouncycastle.tls.crypto.impl.TlsImplUtils
import org.bouncycastle.tls.crypto.impl.TlsSuiteHMac
import org.bouncycastle.tls.crypto.impl.bc.BcTlsCrypto
import java.security.SecureRandom

internal class LegacyTlsCrypto : BcTlsCrypto(SecureRandom()) {
    override fun hasEncryptionAlgorithm(algorithm: Int) =
        algorithm == EncryptionAlgorithm.RC4_128 || super.hasEncryptionAlgorithm(algorithm)

    override fun createCipher(parameters: TlsCryptoParameters, encryption: Int, mac: Int): TlsCipher {
        if (encryption != EncryptionAlgorithm.RC4_128) return super.createCipher(parameters, encryption, mac)
        val clientMac = createMAC(parameters, mac)
        val serverMac = createMAC(parameters, mac)
        val keySize = 16
        val macSize = clientMac.macLength
        val material = TlsImplUtils.calculateKeyBlock(parameters, 2 * (macSize + keySize))
        try {
            clientMac.setKey(material, 0, macSize)
            serverMac.setKey(material, macSize, macSize)
            val client = RC4Engine().apply { init(true, KeyParameter(material, 2 * macSize, keySize)) }
            val server = RC4Engine().apply { init(true, KeyParameter(material, 2 * macSize + keySize, keySize)) }
            return if (parameters.isServer) {
                Rc4RecordCipher(server, client, TlsSuiteHMac(parameters, serverMac), TlsSuiteHMac(parameters, clientMac))
            } else {
                Rc4RecordCipher(client, server, TlsSuiteHMac(parameters, clientMac), TlsSuiteHMac(parameters, serverMac))
            }
        } finally {
            material.fill(0)
        }
    }

    companion object {
        val shared = LegacyTlsCrypto()
    }
}
