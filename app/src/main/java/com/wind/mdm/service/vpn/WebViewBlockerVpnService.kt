package com.wind.mdm.service.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel
import java.nio.channels.SocketChannel
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class WebViewBlockerVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private val running = AtomicBoolean(false)
    private var vpnThread: Thread? = null

    // Track TCP connections
    private val tcpConnections = ConcurrentHashMap<String, TcpConnection>()
    private val browserUIDs = mutableSetOf<Int>()

    companion object {
        private const val TAG = "WebViewBlockerVPN"
        private const val VPN_ADDRESS = "10.0.0.2"
        private const val VPN_ROUTE = "0.0.0.0"
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "webview_blocker_vpn"
    }

    override fun onCreate() {
        super.onCreate()
        initializeBrowserUIDs()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopVpn()
            return START_NOT_STICKY
        }

        startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        if (running.get()) return

        try {
            // Build VPN interface
            val builder = Builder()
                .setSession("WebView Blocker VPN")
                .addAddress(VPN_ADDRESS, 32)
                .addRoute(VPN_ROUTE, 0)
                .addDnsServer("8.8.8.8")
                .addDnsServer("8.8.4.4")

            // Don't route browser apps through our VPN
            for (pkg in getBrowserPackages()) {
                try {
                    builder.addDisallowedApplication(pkg)
                } catch (e: PackageManager.NameNotFoundException) {
                    // Package not installed
                }
            }

            // Allow our own app
            try {
                builder.addDisallowedApplication(packageName)
            } catch (e: Exception) {
                Log.w(TAG, "Could not exclude own package")
            }

            vpnInterface = builder.establish()

            if (vpnInterface == null) {
                Log.e(TAG, "Failed to establish VPN")
                stopSelf()
                return
            }

            running.set(true)
            startForeground(NOTIFICATION_ID, createNotification())

            // Start VPN packet processing thread
            vpnThread = thread(start = true, name = "VPN-Thread") {
                runVpnLoop()
            }

            Log.i(TAG, "VPN started successfully")

        } catch (e: Exception) {
            Log.e(TAG, "Error starting VPN", e)
            stopVpn()
        }
    }

    private fun runVpnLoop() {
        val fd = vpnInterface?.fileDescriptor ?: return
        val input = FileInputStream(fd)
        val output = FileOutputStream(fd)
        val packet = ByteBuffer.allocate(32767)
        val buffer = ByteArray(32767)

        try {
            while (running.get() && !Thread.interrupted()) {
                // Read packet from TUN interface
                val length = input.read(buffer)
                if (length <= 0) continue

                packet.clear()
                packet.put(buffer, 0, length)
                packet.flip()

                try {
                    // Process the packet
                    val result = processPacket(packet, length)

                    when (result) {
                        PacketResult.FORWARD -> {
                            // Forward packet to destination
                            forwardPacket(buffer, length, output)
                        }
                        PacketResult.BLOCK -> {
                            // Block WebView traffic - send TCP RST
                            Log.d(TAG, "Blocking WebView packet")
                            sendTcpReset(buffer, length, output)
                        }
                        PacketResult.DROP -> {
                            // Silently drop
                            Log.d(TAG, "Dropping packet")
                        }
                    }

                } catch (e: Exception) {
                    Log.e(TAG, "Error processing packet", e)
                }
            }
        } catch (e: IOException) {
            if (running.get()) {
                Log.e(TAG, "VPN loop IO error", e)
            }
        } catch (e: Exception) {
            Log.e(TAG, "VPN loop error", e)
        } finally {
            closeAllConnections()
        }
    }

    private enum class PacketResult {
        FORWARD,  // Forward packet normally
        BLOCK,    // Block and send RST
        DROP      // Silently drop
    }

    private fun processPacket(packet: ByteBuffer, length: Int): PacketResult {
        if (length < 20) return PacketResult.DROP

        val data = packet.array()
        val version = (data[0].toInt() shr 4) and 0xF

        if (version != 4 && version != 6) return PacketResult.DROP

        try {
            if (version == 4) {
                return processIPv4Packet(data, length)
            } else {
                return processIPv6Packet(data, length)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing packet", e)
            return PacketResult.DROP
        }
    }

    private fun processIPv4Packet(data: ByteArray, length: Int): PacketResult {
        val ipHeaderLength = (data[0].toInt() and 0xF) * 4
        val protocol = data[9].toInt() and 0xFF

        // Only check TCP packets (protocol 6)
        if (protocol != 6) return PacketResult.FORWARD

        if (length < ipHeaderLength + 20) return PacketResult.FORWARD

        // Extract TCP header
        val tcpHeaderOffset = ipHeaderLength
        val srcPort = ((data[tcpHeaderOffset].toInt() and 0xFF) shl 8) or
                (data[tcpHeaderOffset + 1].toInt() and 0xFF)
        val dstPort = ((data[tcpHeaderOffset + 2].toInt() and 0xFF) shl 8) or
                (data[tcpHeaderOffset + 3].toInt() and 0xFF)

        // Check if this is HTTP/HTTPS traffic
        if (dstPort != 80 && dstPort != 443 && dstPort != 8080) {
            return PacketResult.FORWARD
        }

        val tcpDataOffset = ((data[tcpHeaderOffset + 12].toInt() shr 4) and 0xF) * 4
        val payloadOffset = ipHeaderLength + tcpDataOffset

        if (payloadOffset >= length) return PacketResult.FORWARD

        // Check if payload contains HTTP request
        val payloadLength = length - payloadOffset
        if (payloadLength < 10) return PacketResult.FORWARD

        val payload = String(data, payloadOffset, payloadLength, Charsets.ISO_8859_1)

        // Check if this is a WebView request
        if (isWebViewRequest(payload)) {
            Log.d(TAG, "Detected WebView request to port $dstPort")
            return PacketResult.BLOCK
        }

        return PacketResult.FORWARD
    }

    private fun processIPv6Packet(data: ByteArray, length: Int): PacketResult {
        // Similar to IPv4 but with IPv6 header structure
        val nextHeader = data[6].toInt() and 0xFF

        if (nextHeader != 6) return PacketResult.FORWARD // Not TCP

        val ipHeaderLength = 40 // IPv6 fixed header size
        if (length < ipHeaderLength + 20) return PacketResult.FORWARD

        val tcpHeaderOffset = ipHeaderLength
        val dstPort = ((data[tcpHeaderOffset + 2].toInt() and 0xFF) shl 8) or
                (data[tcpHeaderOffset + 3].toInt() and 0xFF)

        if (dstPort != 80 && dstPort != 443 && dstPort != 8080) {
            return PacketResult.FORWARD
        }

        val tcpDataOffset = ((data[tcpHeaderOffset + 12].toInt() shr 4) and 0xF) * 4
        val payloadOffset = ipHeaderLength + tcpDataOffset

        if (payloadOffset >= length) return PacketResult.FORWARD

        val payloadLength = length - payloadOffset
        if (payloadLength < 10) return PacketResult.FORWARD

        val payload = String(data, payloadOffset, payloadLength, Charsets.ISO_8859_1)

        if (isWebViewRequest(payload)) {
            return PacketResult.BLOCK
        }

        return PacketResult.FORWARD
    }

    private fun isWebViewRequest(payload: String): Boolean {
        if (!payload.startsWith("GET") &&
            !payload.startsWith("POST") &&
            !payload.startsWith("PUT") &&
            !payload.startsWith("DELETE") &&
            !payload.startsWith("HEAD")) {
            return false
        }

        val lower = payload.lowercase()

        // Most reliable: X-Requested-With header
        if (lower.contains("x-requested-with:")) {
            Log.d(TAG, "Found X-Requested-With header")
            return true
        }

        // Check User-Agent for WebView markers
        if (lower.contains("user-agent:")) {
            val lines = payload.lines()
            val uaLine = lines.find { it.lowercase().startsWith("user-agent:") }

            if (uaLine != null) {
                val ua = uaLine.lowercase()

                // WebView specific markers
                if (ua.contains("; wv)") || ua.contains(";wv)")) {
                    Log.d(TAG, "Found 'wv' marker in User-Agent")
                    return true
                }

                // WebView combination: Version + Mobile Safari + Chrome
                if (ua.contains("version/") &&
                    ua.contains("mobile safari") &&
                    ua.contains("chrome/")) {
                    Log.d(TAG, "Found WebView UA pattern")
                    return true
                }
            }
        }

        return false
    }

    private fun forwardPacket(data: ByteArray, length: Int, output: FileOutputStream) {
        try {
            output.write(data, 0, length)
        } catch (e: IOException) {
            Log.e(TAG, "Error forwarding packet", e)
        }
    }

    private fun sendTcpReset(data: ByteArray, length: Int, output: FileOutputStream) {
        try {
            if (length < 20) return

            val version = (data[0].toInt() shr 4) and 0xF
            if (version != 4) return // Only IPv4 for now

            val ipHeaderLength = (data[0].toInt() and 0xF) * 4
            val protocol = data[9].toInt() and 0xFF

            if (protocol != 6) return // Must be TCP

            // Create TCP RST packet
            val rstPacket = data.copyOf(ipHeaderLength + 20)

            // Swap source and destination IPs
            for (i in 0 until 4) {
                val temp = rstPacket[12 + i]
                rstPacket[12 + i] = rstPacket[16 + i]
                rstPacket[16 + i] = temp
            }

            // Swap source and destination ports
            val tcpOffset = ipHeaderLength
            for (i in 0 until 2) {
                val temp = rstPacket[tcpOffset + i]
                rstPacket[tcpOffset + i] = rstPacket[tcpOffset + 2 + i]
                rstPacket[tcpOffset + 2 + i] = temp
            }

            // Set RST flag
            rstPacket[tcpOffset + 13] = 0x14.toByte() // RST + ACK flags

            // Recalculate checksums (simplified - should use proper checksum calculation)
            rstPacket[10] = 0
            rstPacket[11] = 0
            rstPacket[tcpOffset + 16] = 0
            rstPacket[tcpOffset + 17] = 0

            output.write(rstPacket, 0, ipHeaderLength + 20)

        } catch (e: Exception) {
            Log.e(TAG, "Error sending TCP RST", e)
        }
    }

    private fun initializeBrowserUIDs() {
        for (pkg in getBrowserPackages()) {
            try {
                val appInfo = packageManager.getApplicationInfo(pkg, 0)
                browserUIDs.add(appInfo.uid)
            } catch (e: PackageManager.NameNotFoundException) {
                // Package not installed
            }
        }
        Log.d(TAG, "Initialized ${browserUIDs.size} browser UIDs")
    }

    private fun getBrowserPackages(): List<String> {
        return listOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.chrome.canary",
            "org.mozilla.firefox",
            "org.mozilla.firefox_beta",
            "com.microsoft.emmx",
            "com.opera.browser",
            "com.brave.browser",
            "com.duckduckgo.mobile.android",
            "com.vivaldi.browser",
            "com.kiwibrowser.browser"
        )
    }

    private fun stopVpn() {
        running.set(false)

        vpnThread?.interrupt()
        vpnThread = null

        try {
            vpnInterface?.close()
        } catch (e: IOException) {
            Log.e(TAG, "Error closing VPN interface", e)
        }
        vpnInterface = null

        closeAllConnections()
        stopForeground(true)
        stopSelf()

        Log.i(TAG, "VPN stopped")
    }

    private fun closeAllConnections() {
        tcpConnections.values.forEach { it.close() }
        tcpConnections.clear()
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "WebView Blocker VPN",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Blocks in-app browser traffic"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val stopIntent = Intent(this, WebViewBlockerVpnService::class.java).apply {
            action = "STOP"
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("WebView Blocker Active")
            .setContentText("Blocking in-app browsers")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .addAction(
                android.R.drawable.ic_delete,
                "Stop",
                stopPendingIntent
            )
            .build()
    }

    private data class TcpConnection(
        val channel: SocketChannel,
        val key: String
    ) {
        fun close() {
            try {
                channel.close()
            } catch (e: IOException) {
                // Ignore
            }
        }
    }
}

// Add to AndroidManifest.xml:
/*
<manifest>
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />

    <application>
        <service
            android:name=".WebViewBlockerVpnService"
            android:permission="android.permission.BIND_VPN_SERVICE"
            android:foregroundServiceType="specialUse">
            <intent-filter>
                <action android:name="android.net.VpnService" />
            </intent-filter>
        </service>
    </application>
</manifest>
*/

// Usage in Activity:
/*
class MainActivity : AppCompatActivity() {
    private val VPN_REQUEST_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        findViewById<Button>(R.id.startVpnButton).setOnClickListener {
            startVpn()
        }

        findViewById<Button>(R.id.stopVpnButton).setOnClickListener {
            stopVpn()
        }
    }

    private fun startVpn() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            startActivityForResult(intent, VPN_REQUEST_CODE)
        } else {
            onActivityResult(VPN_REQUEST_CODE, RESULT_OK, null)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VPN_REQUEST_CODE && resultCode == RESULT_OK) {
            val intent = Intent(this, WebViewBlockerVpnService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        }
    }

    private fun stopVpn() {
        val intent = Intent(this, WebViewBlockerVpnService::class.java).apply {
            action = "STOP"
        }
        startService(intent)
    }
}
*/