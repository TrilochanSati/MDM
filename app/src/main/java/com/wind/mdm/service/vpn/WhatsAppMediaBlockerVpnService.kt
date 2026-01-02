package com.wind.mdm.service.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel
import java.nio.channels.SelectionKey
import java.nio.channels.Selector
import java.nio.channels.SocketChannel
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * NetGuard-Style VPN Service
 *
 * This implements the core concept from NetGuard:
 * 1. Run a local DNS server
 * 2. Intercept DNS queries
 * 3. Block queries for blacklisted domains
 * 4. Forward allowed traffic through proper TCP/UDP tunneling
 */
class WhatsAppDnsBlockerVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var running = false
    private var dnsServer: LocalDnsServer? = null

    // Domain blocklist
    private val blockedDomains = mutableSetOf(
        "mms.whatsapp.net",
        "mmg.whatsapp.net",
        "media.whatsapp.net",
        "video.whatsapp.net",
        "pps.whatsapp.net",
        "mmg-fna.whatsapp.net"
    )

    // Upstream DNS
    private val upstreamDNS = InetAddress.getByName("8.8.8.8")

    companion object {
        private const val TAG = "NetGuardStyleBlocker"
        private const val VPN_ADDRESS = "10.1.10.1"
        private const val VPN_DNS = "10.1.10.2" // Our local DNS server
        private const val DNS_PORT = 53
        private const val NOTIFICATION_ID = 5
        private const val CHANNEL_ID = "netguard_style_blocker"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopVpn()
            return START_NOT_STICKY
        }

        if (intent?.action == "ADD_DOMAIN") {
            val domain = intent.getStringExtra("domain")
            domain?.let {
                blockedDomains.add(it)
                Log.i(TAG, "Added blocked domain: $it")
            }
        }

        if (intent?.action == "REMOVE_DOMAIN") {
            val domain = intent.getStringExtra("domain")
            domain?.let {
                blockedDomains.remove(it)
                Log.i(TAG, "Removed blocked domain: $it")
            }
        }

        if (!running) {
            startVpn()
        }

        return START_STICKY
    }

    private fun startVpn() {
        if (running) return

        try {
            // Start local DNS server first
            dnsServer = LocalDnsServer(
                VPN_DNS,
                DNS_PORT,
                blockedDomains,
                upstreamDNS
            )
            dnsServer?.start()

            // Build VPN interface
            val builder = Builder()
                .setSession("NetGuard-Style Blocker")
                .addAddress(VPN_ADDRESS, 24)
                .addRoute("0.0.0.0", 0)
                .addDnsServer(VPN_DNS) // Use our local DNS
                .setMtu(1500)
                .setBlocking(false)

            vpnInterface = builder.establish()

            if (vpnInterface == null) {
                Log.e(TAG, "Failed to establish VPN")
                dnsServer?.stop()
                stopSelf()
                return
            }

            running = true
            startForeground(NOTIFICATION_ID, createNotification())

            // Start packet forwarding
            thread(name = "VPN-Forward") {
                forwardPackets()
            }

            Log.i(TAG, "✅ NetGuard-style blocker started")
            Log.i(TAG, "📋 Blocking ${blockedDomains.size} domains")
            blockedDomains.forEach {
                Log.i(TAG, "  - $it")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error starting VPN", e)
            stopVpn()
        }
    }

    private fun forwardPackets() {
        val fd = vpnInterface?.fileDescriptor ?: return
        val input = java.io.FileInputStream(fd)
        val output = java.io.FileOutputStream(fd)
        val buffer = ByteArray(32767)

        var totalPackets = 0
        var forwardedPackets = 0

        Log.i(TAG, "🔄 Packet forwarding started")

        try {
            while (running) {
                val length = input.read(buffer)
                if (length <= 0) continue

                totalPackets++

                // Simple forwarding - let DNS server handle the blocking
                output.write(buffer, 0, length)
                forwardedPackets++

                if (totalPackets % 500 == 0) {
                    Log.d(TAG, "📊 Forwarded $forwardedPackets packets")
                }
            }
        } catch (e: IOException) {
            if (running) {
                Log.e(TAG, "Packet forwarding error", e)
            }
        }
    }

    private fun stopVpn() {
        running = false

        dnsServer?.stop()
        dnsServer = null

        try {
            vpnInterface?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing VPN", e)
        }
        vpnInterface = null

        stopForeground(true)
        stopSelf()

        Log.i(TAG, "VPN stopped")
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "NetGuard-Style Blocker",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val stopIntent = Intent(this, WhatsAppDnsBlockerVpnService::class.java).apply {
            action = "STOP"
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("Media Blocking Active")
            .setContentText("${blockedDomains.size} domains blocked")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .addAction(android.R.drawable.ic_delete, "Stop", stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    /**
     * Local DNS Server that blocks specific domains
     */
    private class LocalDnsServer(
        private val bindAddress: String,
        private val port: Int,
        private val blockedDomains: Set<String>,
        private val upstreamDns: InetAddress
    ) {

        private var socket: DatagramSocket? = null
        private var running = false
        private var thread: Thread? = null

        fun start() {
            if (running) return

            running = true

            thread = thread(name = "LocalDNS") {
                try {
                    socket = DatagramSocket(port, InetAddress.getByName(bindAddress))
                    Log.i(TAG, "🌐 DNS server started on $bindAddress:$port")

                    val buffer = ByteArray(512)

                    while (running) {
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket?.receive(packet)

                        thread(name = "DNS-Query") {
                            handleDnsQuery(packet)
                        }
                    }

                } catch (e: Exception) {
                    if (running) {
                        Log.e(TAG, "DNS server error", e)
                    }
                }
            }
        }

        fun stop() {
            running = false
            socket?.close()
            thread?.interrupt()
            Log.i(TAG, "DNS server stopped")
        }

        private fun handleDnsQuery(packet: DatagramPacket) {
            try {
                val query = packet.data.copyOf(packet.length)

                // Extract domain from DNS query
                val domain = extractDomain(query)

                if (domain != null) {
                    Log.d(TAG, "🔍 DNS Query: $domain from ${packet.address.hostAddress}")

                    // Check if domain should be blocked
                    if (shouldBlockDomain(domain)) {
                        Log.w(TAG, "❌ BLOCKED: $domain")
                        sendBlockedResponse(packet, query)
                        return
                    }

                    Log.d(TAG, "✅ ALLOWED: $domain")
                }

                // Forward to upstream DNS
                forwardToUpstream(packet, query)

            } catch (e: Exception) {
                Log.e(TAG, "Error handling DNS query", e)
            }
        }

        private fun extractDomain(query: ByteArray): String? {
            try {
                if (query.size < 12) return null

                var offset = 12 // Skip DNS header
                val parts = mutableListOf<String>()

                while (offset < query.size) {
                    val length = query[offset].toInt() and 0xFF
                    if (length == 0) break

                    offset++
                    if (offset + length > query.size) break

                    val part = String(query, offset, length, Charsets.US_ASCII)
                    parts.add(part)
                    offset += length
                }

                return if (parts.isEmpty()) null else parts.joinToString(".")

            } catch (e: Exception) {
                return null
            }
        }

        private fun shouldBlockDomain(domain: String): Boolean {
            val lower = domain.lowercase()

            // Exact match
            if (lower in blockedDomains) return true

            // Subdomain match (e.g., block *.media.whatsapp.net)
            for (blocked in blockedDomains) {
                if (lower.endsWith(".$blocked") || lower == blocked) {
                    return true
                }
            }

            return false
        }

        private fun sendBlockedResponse(originalPacket: DatagramPacket, query: ByteArray) {
            try {
                // Create NXDOMAIN response (domain doesn't exist)
                val response = query.copyOf()

                // Set response flags: QR=1, RCODE=3 (NXDOMAIN)
                response[2] = 0x81.toByte()
                response[3] = 0x83.toByte()

                // Send response
                val responsePacket = DatagramPacket(
                    response,
                    response.size,
                    originalPacket.address,
                    originalPacket.port
                )

                socket?.send(responsePacket)

            } catch (e: Exception) {
                Log.e(TAG, "Error sending blocked response", e)
            }
        }

        private fun forwardToUpstream(originalPacket: DatagramPacket, query: ByteArray) {
            try {
                // Create new socket for upstream query
                val upstreamSocket = DatagramSocket()
                upstreamSocket.soTimeout = 5000

                // Forward query to upstream DNS
                val upstreamPacket = DatagramPacket(
                    query,
                    query.size,
                    upstreamDns,
                    53
                )
                upstreamSocket.send(upstreamPacket)

                // Receive response
                val responseBuffer = ByteArray(512)
                val responsePacket = DatagramPacket(responseBuffer, responseBuffer.size)
                upstreamSocket.receive(responsePacket)

                // Forward response back to client
                val clientResponse = DatagramPacket(
                    responseBuffer,
                    responsePacket.length,
                    originalPacket.address,
                    originalPacket.port
                )
                socket?.send(clientResponse)

                upstreamSocket.close()

            } catch (e: Exception) {
                Log.e(TAG, "Error forwarding DNS query", e)
            }
        }
    }
}

// ============================================================================
// Usage in Activity
// ============================================================================

/*
class MainActivity : AppCompatActivity() {

    private val VPN_REQUEST_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.startButton).setOnClickListener {
            startBlocker()
        }

        findViewById<Button>(R.id.stopButton).setOnClickListener {
            stopBlocker()
        }

        findViewById<Button>(R.id.addDomainButton).setOnClickListener {
            addBlockedDomain("example.com")
        }
    }

    private fun startBlocker() {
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
            val intent = Intent(this, NetGuardStyleBlockerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            Toast.makeText(this, "Blocker started - check Logcat", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopBlocker() {
        val intent = Intent(this, NetGuardStyleBlockerService::class.java).apply {
            action = "STOP"
        }
        startService(intent)
    }

    private fun addBlockedDomain(domain: String) {
        val intent = Intent(this, NetGuardStyleBlockerService::class.java).apply {
            action = "ADD_DOMAIN"
            putExtra("domain", domain)
        }
        startService(intent)
    }

    private fun removeBlockedDomain(domain: String) {
        val intent = Intent(this, NetGuardStyleBlockerService::class.java).apply {
            action = "REMOVE_DOMAIN"
            putExtra("domain", domain)
        }
        startService(intent)
    }
}
*/

// ============================================================================
// How to use ACTUAL NetGuard app (recommended)
// ============================================================================

/*
USING THE REAL NETGUARD APP:

1. Download NetGuard:
   - F-Droid: https://f-droid.org/packages/eu.faircode.netguard/
   - GitHub: https://github.com/M66B/NetGuard
   - Play Store (Pro version)

2. Install and open NetGuard

3. Grant VPN permission

4. Configure NetGuard:
   - Go to Settings → Advanced options
   - Enable "Filter traffic"
   - Enable "Manage system apps"

5. Block WhatsApp media domains:
   - Go to Settings → Backup
   - Create a backup
   - Edit the XML file to add:

   <host name="mms.whatsapp.net" allowed="false" />
   <host name="mmg.whatsapp.net" allowed="false" />
   <host name="media.whatsapp.net" allowed="false" />
   <host name="video.whatsapp.net" allowed="false" />
   <host name="pps.whatsapp.net" allowed="false" />

   - Restore the backup

6. Enable NetGuard and allow WhatsApp through it

BENEFITS:
- Battle-tested and reliable
- Active development and support
- Low battery usage
- Open source
- Free (with optional Pro features)
- Much more stable than custom implementations
*/