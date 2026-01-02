package com.wind.mdm.service.vpn



import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.wind.mdm.data.datastore.VpnPolicyController
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class MdmVpnService : VpnService() {

    companion object {
        const val TAG = "MdmVpnService"
        const val CHANNEL_ID = "mdm_vpn_channel"
        const val NOTIF_ID = 1001

        const val ACTION_START_IPV6_VPN = "START_IPV6_VPN"
        const val ACTION_START_FORCE_PROXY_VPN = "START_FORCE_PROXY_VPN"

        const val ACTION_START_VPN = "START_VPN"
        const val ACTION_STOP_VPN = "STOP"
        const val START_DISABLE_WEBVIEW_VPN = "START_DISABLE_WEBVIEW_VPN"

        const val WHATSAPP_PKG = "com.whatsapp"
    }

    private var tun: ParcelFileDescriptor? = null
    private val running = AtomicBoolean(false)
    private var vpnThread: Thread? = null



    // -------------------- Service lifecycle --------------------

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        // 🔑 MUST ALWAYS BE FIRST — prevents ANR
        startForeground(NOTIF_ID, buildNotification())

        when (intent?.action) {



            ACTION_START_IPV6_VPN -> {
                Log.d(TAG, "START_IPV6_VPN received")
                startIpv4Vpn()
                return START_STICKY
            }

            ACTION_START_FORCE_PROXY_VPN -> {
                val host = intent?.getStringExtra("proxy_host") ?: return START_NOT_STICKY
                val port = intent.getIntExtra("proxy_port", 0)
                Log.d(TAG, "ACTION_START_FORCE_PROXY_VPN received")
                startForceProxyVpn(host, port)
                return START_STICKY
            }

            ACTION_STOP_VPN -> {
                Log.d(TAG, "STOP_VPN received")
                teardownVpn()
                return START_NOT_STICKY
            }

            else -> {
                Log.d(TAG, "START_VPN received")
                startVpn()
                return START_STICKY
            }
        }

    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy")
        teardownVpn()
        super.onDestroy()
    }

    override fun onRevoke() {
        Log.d(TAG, "VPN revoked by system")
        teardownVpn()
    }







    private fun startForceProxyVpn(proxyHost: String, proxyPort: Int) {
        if (running.get()) return

        tun = Builder()
            .setSession("MDM Proxy VPN")
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .establish()

        running.set(true)

        Thread {
            forceProxyVpnLoop(proxyHost, proxyPort)
        }.start()
    }

    private fun forceProxyVpnLoop(proxyHost: String, proxyPort: Int) {
        val fd = tun?.fileDescriptor ?: return
        val input = FileInputStream(fd)
        val output = FileOutputStream(fd)
        val buffer = ByteArray(32767)

        while (running.get()) {
            val len = input.read(buffer)
            if (len <= 0) continue

            // 🔑 Forward packet to proxy (simplified)
            Socket(proxyHost, proxyPort).use { socket ->
                socket.getOutputStream().write(buffer, 0, len)
                socket.getInputStream().read(buffer)
            }

            output.write(buffer, 0, len)
        }
    }

    private fun startIpv4Vpn() {
        if (running.get()) return

        tun = Builder()
            .setSession("MDM IPv4 Only VPN")

            // ✅ IPv4 address
            .addAddress("10.0.0.2", 32)

            // ✅ IPv4 default route
            .addRoute("0.0.0.0", 0)

            // ❌ DO NOT add any IPv6 address
            // ❌ DO NOT add ::/0 route

            .addAllowedApplication("com.whatsapp") // or your scope
            .establish()

        running.set(true)
        vpnThread = Thread { ipv6VpnLoop() }.apply { start() }
    }


    private fun ipv6VpnLoop() {
        val fd = tun?.fileDescriptor ?: return
        val input = FileInputStream(fd)
        val output = FileOutputStream(fd)
        val buffer = ByteArray(32767)

        while (running.get()) {
            val len = input.read(buffer)
            if (len <= 0) continue

            // 🔑 Drop IPv6 packets (first nibble = 6)
            val ipVersion = (buffer[0].toInt() shr 4) and 0xF
            if (ipVersion == 6) {
                continue // DROP IPv6
            }

            output.write(buffer, 0, len)
        }
    }

    private fun startVpn() {
        if (running.get()) {
            Log.d(TAG, "VPN already running")
            return
        }

        try {
            tun = Builder()
                .setSession("WhatsApp Media Control")
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)

                // 🔑 Per-app VPN
                .addAllowedApplication(WHATSAPP_PKG)

                .establish()

            if (tun == null) {
                Log.e(TAG, "Failed to establish VPN (tun == null)")
                teardownVpn()
                return
            }

            running.set(true)
            vpnThread = Thread { vpnLoop() }.apply { start() }

            Log.d(TAG, "VPN started successfully")

        } catch (e: Exception) {
            Log.e(TAG, "Error starting VPN", e)
            teardownVpn()
        }
    }

    // -------------------- VPN loop --------------------

    private fun vpnLoop() {
        val fd = tun?.fileDescriptor ?: return

        val input = FileInputStream(fd)
        val output = FileOutputStream(fd)
        val buffer = ByteArray(32767)

        try {
            while (running.get()) {
                val len = input.read(buffer)
                if (len <= 0) continue

                // TODO: Your PacketHeuristics here
                // if (PacketHeuristics.shouldDrop(buffer)) continue

                output.write(buffer, 0, len)
            }
        } catch (e: IOException) {
            // EBADF is normal on stop/revoke
            Log.w(TAG, "VPN loop ended: ${e.message}")
        } finally {
            try { input.close() } catch (_: Exception) {}
            try { output.close() } catch (_: Exception) {}
        }
    }

    // -------------------- VPN teardown (KEY ICON FIX) --------------------

    private fun teardownVpn() {
        if (!running.get()) return

        Log.d(TAG, "Tearing down VPN")

        running.set(false)

        try {
            tun?.close()      // 🔑 removes system VPN / key icon
        } catch (_: Exception) {}

        tun = null

        vpnThread?.interrupt()
        vpnThread = null

        stopForeground(true)
        stopSelf()
    }

    // -------------------- Notification --------------------

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MDM VPN",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("MDM VPN active")
            .setContentText("WhatsApp media restriction enabled")
            .setSmallIcon(android.R.drawable.ic_lock_lock) // or android.R.drawable.stat_sys_vpn_ic
            .setOngoing(true)
            .build()
    }
}