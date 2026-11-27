package dev.lkz.autoadb

import android.content.Context
import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.AdbPairingRequiredException
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date

class Adb(context: Context) : AbsAdbConnectionManager() {
    private val key: PrivateKey
    private val cert: Certificate

    init {
        setApi(Build.VERSION.SDK_INT)
        val keyFile = File(context.filesDir, "adb.key")
        val certFile = File(context.filesDir, "adb.crt")
        if (keyFile.exists() && certFile.exists()) {
            key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
            cert = certFile.inputStream().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }
        } else {
            val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
            val name = X500Name("CN=auto-adb")
            val now = Date()
            val holder = JcaX509v3CertificateBuilder(
                name, BigInteger.ONE, now, Date(now.time + 100L * 365 * 86_400_000), name, pair.public,
            ).build(JcaContentSignerBuilder("SHA256withRSA").build(pair.private))
            key = pair.private
            cert = JcaX509CertificateConverter().getCertificate(holder)
            keyFile.writeBytes(key.encoded)
            certFile.writeBytes(cert.encoded)
        }
    }

    override fun getPrivateKey() = key
    override fun getCertificate() = cert
    override fun getDeviceName() = "auto-adb"

    companion object {
        const val PORT = 5555

        fun portOpen() = try {
            Socket().use { it.connect(InetSocketAddress("127.0.0.1", PORT), 1000) }
            true
        } catch (_: Exception) {
            false
        }

        /** Live check: adbd only accepts a TLS connection from a paired key. Throws if wireless debugging can't be reached. */
        fun paired(context: Context): Boolean {
            val adb = Adb(context)
            return try {
                adb.connectTls(context, 5_000)
            } catch (_: AdbPairingRequiredException) {
                false
            } finally {
                runCatching { adb.disconnect() }
            }
        }

        fun fixPort(context: Context) {
            val adb = Adb(context)
            try {
                adb.connectTls(context, 20_000)
                adb.openStream("tcpip:$PORT").use { stream ->
                    // adbd replies, then restarts and drops this connection, so the read is expected to fail.
                    runCatching { stream.openInputStream().readBytes() }
                }
            } finally {
                runCatching { adb.disconnect() }
            }
        }
    }
}
