package com.modzx.argentum

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Depuración inalámbrica: emparejamiento por código desde una NOTIFICACIÓN
// (sin PC, sin salir de la pantalla de Ajustes) y conexión ADB local.

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.IBinder
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import android.sun.security.x509.AlgorithmId
import android.sun.security.x509.CertificateAlgorithmId
import android.sun.security.x509.CertificateExtensions
import android.sun.security.x509.CertificateIssuerName
import android.sun.security.x509.CertificateSerialNumber
import android.sun.security.x509.CertificateSubjectName
import android.sun.security.x509.CertificateValidity
import android.sun.security.x509.CertificateVersion
import android.sun.security.x509.CertificateX509Key
import android.sun.security.x509.KeyIdentifier
import android.sun.security.x509.PrivateKeyUsageExtension
import android.sun.security.x509.SubjectKeyIdentifierExtension
import android.sun.security.x509.X500Name
import android.sun.security.x509.X509CertImpl
import android.sun.security.x509.X509CertInfo
import java.io.File
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.Random

/** Gestor de conexión ADB con clave persistente: se empareja UNA vez. */
class ArgAdb private constructor(private val ctx: Context) : AbsAdbConnectionManager() {

    private lateinit var priv: PrivateKey
    private lateinit var cert: Certificate

    init {
        setApi(Build.VERSION.SDK_INT)
        if (!load()) generate()
    }

    private fun load(): Boolean = try {
        val kf = File(ctx.filesDir, "adb_key.pk8")
        val cf = File(ctx.filesDir, "adb_cert.der")
        if (!kf.exists() || !cf.exists()) false else {
            priv = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(kf.readBytes()))
            cert = cf.inputStream().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }
            true
        }
    } catch (_: Exception) { false }

    private fun generate() {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048, SecureRandom.getInstance("SHA1PRNG"))
        val kp = kpg.generateKeyPair()
        val pub = kp.public
        priv = kp.private
        val algo = "SHA512withRSA"
        val notBefore = Date()
        val notAfter = Date(System.currentTimeMillis() + 3650L * 86_400_000L)
        val ext = CertificateExtensions()
        ext.set("SubjectKeyIdentifier", SubjectKeyIdentifierExtension(KeyIdentifier(pub).identifier))
        ext.set("PrivateKeyUsage", PrivateKeyUsageExtension(notBefore, notAfter))
        val name = X500Name("CN=ARGENTUM")
        val info = X509CertInfo()
        info.set("version", CertificateVersion(2))
        info.set("serialNumber", CertificateSerialNumber(Random().nextInt() and Integer.MAX_VALUE))
        info.set("algorithmID", CertificateAlgorithmId(AlgorithmId.get(algo)))
        info.set("subject", CertificateSubjectName(name))
        info.set("key", CertificateX509Key(pub))
        info.set("validity", CertificateValidity(notBefore, notAfter))
        info.set("issuer", CertificateIssuerName(name))
        info.set("extensions", ext)
        val impl = X509CertImpl(info)
        impl.sign(priv, algo)
        cert = impl
        File(ctx.filesDir, "adb_key.pk8").writeBytes(priv.encoded)
        File(ctx.filesDir, "adb_cert.der").writeBytes(cert.encoded)
    }

    override fun getPrivateKey(): PrivateKey = priv
    override fun getCertificate(): Certificate = cert
    override fun getDeviceName(): String = "ARGENTUM"

    companion object {
        @Volatile private var inst: ArgAdb? = null

        fun get(ctx: Context): ArgAdb = inst ?: synchronized(this) {
            inst ?: ArgAdb(ctx.applicationContext).also { inst = it }
        }

        fun connected(): Boolean = try { inst?.isConnected == true } catch (_: Throwable) { false }
        fun paired(ctx: Context): Boolean = File(ctx.filesDir, "adb_paired").exists()
        fun markPaired(ctx: Context) { try { File(ctx.filesDir, "adb_paired").writeText("1") } catch (_: Exception) { } }

        fun shell(cmd: String, timeoutMs: Long): Cmd {
            val m = inst ?: return Cmd(false, "ADB no iniciado")
            val box = arrayOfNulls<Cmd>(1)
            val th = Thread {
                try {
                    val s = m.openStream("shell:($cmd) 2>&1; echo __rc=\$?")
                    val txt = s.openInputStream().bufferedReader().readText()
                    try { s.close() } catch (_: Exception) { }
                    val idx = txt.lastIndexOf("__rc=")
                    val rc = if (idx >= 0) txt.substring(idx + 5).trim().toIntOrNull() ?: 1 else 1
                    val out = if (idx >= 0) txt.substring(0, idx).trim() else txt.trim()
                    box[0] = Cmd(rc == 0, out)
                } catch (e: Exception) { box[0] = Cmd(false, e.message ?: "error ADB") }
            }
            th.start(); th.join(timeoutMs)
            if (th.isAlive) { th.interrupt(); return Cmd(false, "tiempo agotado") }
            return box[0] ?: Cmd(false, "sin respuesta")
        }
    }
}

/** Flujo completo: buscar servicio de emparejamiento → notificación con campo de código → emparejar → conectar. */
object PairFlow {
    const val CH = "argentum_pair"
    const val ACTION = "com.argentum.tuner.PAIR_CODE"
    const val KEY = "pair_code"
    const val NID = 4130

    @Volatile var status: String = "Sin iniciar"
    @Volatile var onStatus: ((String) -> Unit)? = null

    private var nsd: NsdManager? = null
    private var disc: NsdManager.DiscoveryListener? = null
    @Volatile private var port = -1
    @Volatile private var resolving = false
    private var appCtx: Context? = null

    fun update(ctx: Context, s: String, input: Boolean = false, ongoing: Boolean = true) {
        status = s
        onStatus?.invoke(s)
        try {
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NID, build(ctx, s, input, ongoing))
        } catch (_: Exception) { }
    }

    fun channel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CH, "Emparejamiento ADB", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Introduce aquí el código de la Depuración inalámbrica"
            })
        }
    }

    @Suppress("DEPRECATION")
    fun build(ctx: Context, text: String, input: Boolean, ongoing: Boolean): Notification {
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CH) else Notification.Builder(ctx)
        val flagsImm = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        b.setSmallIcon(R.drawable.ic_bolt)
            .setContentTitle("ARGENTUM · Emparejar depuración inalámbrica")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), flagsImm))
        if (input && Build.VERSION.SDK_INT >= 24) {
            val ri = RemoteInput.Builder(KEY).setLabel("Código de 6 dígitos").build()
            val flagsMut = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pi = PendingIntent.getBroadcast(ctx, 1, Intent(ctx, PairingReceiver::class.java).setAction(ACTION), flagsMut)
            b.addAction(Notification.Action.Builder(R.drawable.ic_bolt, "Introducir código", pi).addRemoteInput(ri).build())
        }
        return b.build()
    }

    fun beginDiscovery(ctx: Context) {
        appCtx = ctx.applicationContext
        stopDiscovery()
        port = -1
        val m = ctx.getSystemService(Context.NSD_SERVICE) as NsdManager
        nsd = m
        val l = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(t: String?, e: Int) { update(ctx, "No se pudo buscar el servicio de emparejamiento (error $e). ¿WiFi conectado?", false, false) }
            override fun onStopDiscoveryFailed(t: String?, e: Int) { }
            override fun onDiscoveryStarted(t: String?) {
                update(ctx, "Ahora abre Ajustes → Opciones de desarrollador → Depuración inalámbrica y toca «Emparejar dispositivo con código de vinculación».")
            }
            override fun onDiscoveryStopped(t: String?) { }
            override fun onServiceFound(info: NsdServiceInfo) { resolve(ctx, m, info) }
            override fun onServiceLost(info: NsdServiceInfo) {
                port = -1
                update(ctx, "Se cerró el diálogo del código. Vuelve a tocar «Emparejar dispositivo con código de vinculación».")
            }
        }
        disc = l
        try { m.discoverServices("_adb-tls-pairing._tcp", NsdManager.PROTOCOL_DNS_SD, l) }
        catch (e: Exception) { update(ctx, "Error al buscar: ${e.message}", false, false) }
    }

    private fun resolve(ctx: Context, m: NsdManager, info: NsdServiceInfo) {
        if (resolving) return
        resolving = true
        try {
            m.resolveService(info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(i: NsdServiceInfo?, e: Int) { resolving = false }
                override fun onServiceResolved(i: NsdServiceInfo) {
                    resolving = false
                    port = i.port
                    update(ctx, "Código detectado ✓ Baja esta notificación, toca «Introducir código» y escribe los 6 dígitos que ves en pantalla.", true)
                }
            })
        } catch (_: Exception) { resolving = false }
    }

    fun stopDiscovery() {
        try { disc?.let { nsd?.stopServiceDiscovery(it) } } catch (_: Exception) { }
        disc = null
    }

    fun handleCode(ctx: Context, code: String?) {
        val c = code?.filter { it.isDigit() }.orEmpty()
        if (c.length != 6 || port <= 0) {
            update(ctx, if (port <= 0) "El diálogo del código no está abierto. Toca «Emparejar dispositivo con código de vinculación» y vuelve a intentarlo." else "El código debe tener 6 dígitos.", port > 0)
            return
        }
        update(ctx, "Emparejando…", false)
        try {
            val mgr = ArgAdb.get(ctx)
            val ok = mgr.pair("127.0.0.1", port, c)
            if (!ok) { update(ctx, "Código incorrecto. Revisa los 6 dígitos y reintenta.", true); return }
            ArgAdb.markPaired(ctx)
            update(ctx, "Emparejado ✓ Conectando con el motor…", false)
            val connected = connectNow(ctx, 15000)
            stopDiscovery()
            if (connected) update(ctx, "Conectado ✓ ARGENTUM ya puede aplicar ajustes de verdad. Puedes cerrar Ajustes.", false, false)
            else update(ctx, "Emparejado, pero no pude conectar. Deja activa la Depuración inalámbrica y toca «Reconectar» en la app.", false, false)
            ctx.stopService(Intent(ctx, PairService::class.java))
        } catch (e: Exception) {
            update(ctx, "No se pudo emparejar: ${e.message ?: e.javaClass.simpleName}", true)
        }
    }

    fun connectNow(ctx: Context, timeoutMs: Long): Boolean {
        val mgr = ArgAdb.get(ctx)
        var ok = false
        try { ok = mgr.autoConnect(ctx, timeoutMs) } catch (e: Exception) { status = "Conexión: ${e.message}" }
        if (ok || ArgAdb.connected()) { Engine.afterConnected(); Engine.listener?.invoke() }
        return ok || ArgAdb.connected()
    }
}

/** Servicio en primer plano: mantiene vivo el proceso mientras buscas el código en Ajustes. */
class PairService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        PairFlow.channel(this)
        val n = PairFlow.build(this, "Buscando el servicio de emparejamiento…", false, true)
        if (Build.VERSION.SDK_INT >= 34) startForeground(PairFlow.NID, n, 0x40000000) else startForeground(PairFlow.NID, n)
        PairFlow.beginDiscovery(this)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        PairFlow.stopDiscovery()
        super.onDestroy()
    }
}

class PairingReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val code = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(PairFlow.KEY)?.toString()
        val pending = goAsync()
        Engine.io.execute {
            try { PairFlow.handleCode(ctx.applicationContext, code) } finally { pending.finish() }
        }
    }
}
