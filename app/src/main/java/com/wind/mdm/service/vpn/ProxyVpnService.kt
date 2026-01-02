package com.wind.mdm.service.vpn







import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class ProxyVpnService : VpnService() {

    companion object {
        const val ACTION_STOP = "STOP"
        const val EXTRA_PROXY_HOST = "host"
        const val EXTRA_PROXY_PORT = "port"
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "mdm_vpn"
    }

    private var tun: ParcelFileDescriptor? = null
    private val running = AtomicBoolean(false)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }

        val host = intent?.getStringExtra(EXTRA_PROXY_HOST) ?: return START_NOT_STICKY
        val port = intent.getIntExtra(EXTRA_PROXY_PORT, -1)
        if (port <= 0) return START_NOT_STICKY

        startForeground(NOTIFICATION_ID, createNotification())
        startVpn(host, port)

        return START_STICKY
    }

    private fun startVpn(proxyHost: String, proxyPort: Int) {
        if (running.get()) return

        tun = Builder()
            .setSession("MDM Forced Proxy VPN")
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .establish()

        running.set(true)

        Thread {
            vpnLoop(proxyHost, proxyPort)
        }.start()
    }

    private fun vpnLoop(proxyHost: String, proxyPort: Int) {
        val fd = tun?.fileDescriptor ?: return
        val input = FileInputStream(fd)
        val output = FileOutputStream(fd)
        val buffer = ByteArray(32767)

        while (running.get()) {
            val len = input.read(buffer)
            if (len <= 0) continue

            try {
                Socket(proxyHost, proxyPort).use { socket ->
                    // Send packet to proxy
                    socket.getOutputStream().write(buffer, 0, len)
                    socket.getOutputStream().flush()

                    // Read proxy response
                    val responseLen = socket.getInputStream().read(buffer)
                    if (responseLen > 0) {
                        output.write(buffer, 0, responseLen)
                        output.flush()
                    }
                }
            } catch (e: Exception) {
                // Network errors are expected
                e.printStackTrace()
            }
        }
    }

    private fun stopVpn() {
        running.set(false)
        tun?.close()
        tun = null
        stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    // ---------------- Notification ----------------

    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MDM VPN",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("MDM VPN Active")
            .setContentText("All traffic routed through secure proxy")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()
    }
}