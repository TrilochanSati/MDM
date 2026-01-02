package com.wind.mdm.service.vpn

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel
import kotlin.concurrent.thread

class IPv4OnlyVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var vpnThread: Thread? = null
    private var isRunning = false

    companion object {
        private const val TAG = "IPv4OnlyVPN"
        private const val VPN_ADDRESS = "10.0.0.2"
        private const val VPN_ROUTE = "0.0.0.0"
        private const val VPN_DNS = "8.8.8.8" // Google DNS
        private const val VPN_DNS_SECONDARY = "8.8.4.4"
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
        if (isRunning) return

        try {
            // Configure VPN interface
            val builder = Builder()
                .setSession("IPv4 Only VPN")
                .addAddress(VPN_ADDRESS, 24)
                .addRoute(VPN_ROUTE, 0) // Route all IPv4 traffic
                .addDnsServer(VPN_DNS)
                .addDnsServer(VPN_DNS_SECONDARY)
                .setBlocking(false)
                .setMtu(1500)

            // Block all IPv6 by not adding any IPv6 routes or addresses
            // The VPN will only handle IPv4 traffic

            // Establish VPN connection
            vpnInterface = builder.establish()

            if (vpnInterface == null) {
                Log.e(TAG, "Failed to establish VPN interface")
                stopSelf()
                return
            }

            isRunning = true
            Log.i(TAG, "IPv4 Only VPN started successfully")

            // Start packet forwarding thread
            vpnThread = thread(start = true) {
                runVpn()
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error starting VPN", e)
            stopSelf()
        }
    }

    private fun runVpn() {
        val vpnFileDescriptor = vpnInterface ?: return

        try {
            val inputStream = FileInputStream(vpnFileDescriptor.fileDescriptor)
            val outputStream = FileOutputStream(vpnFileDescriptor.fileDescriptor)
            val buffer = ByteBuffer.allocate(32767)
            val packet = ByteArray(32767)

            while (isRunning && !Thread.interrupted()) {
                // Read packet from VPN interface
                val length = inputStream.read(packet)
                if (length > 0) {
                    buffer.clear()
                    buffer.put(packet, 0, length)
                    buffer.flip()

                    // Check IP version (first 4 bits)
                    val ipVersion = (packet[0].toInt() shr 4) and 0x0F

                    when (ipVersion) {
                        4 -> {
                            // IPv4 packet - forward it
                            handleIPv4Packet(buffer, outputStream)
                        }
                        6 -> {
                            // IPv6 packet - drop it silently
                            Log.d(TAG, "Dropped IPv6 packet")
                        }
                        else -> {
                            Log.w(TAG, "Unknown IP version: $ipVersion")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            if (isRunning) {
                Log.e(TAG, "Error in VPN loop", e)
            }
        }
    }

    private fun handleIPv4Packet(buffer: ByteBuffer, outputStream: FileOutputStream) {
        try {
            // In a real implementation, you would:
            // 1. Parse the IPv4 packet
            // 2. Forward it to the actual destination
            // 3. Receive the response
            // 4. Write response back to VPN interface

            // For this basic example, we just demonstrate the structure
            // You would typically use a socket to forward the packet
            // and write the response back through outputStream

            // Note: A production VPN would need proper packet parsing,
            // NAT translation, and connection tracking

        } catch (e: Exception) {
            Log.e(TAG, "Error handling IPv4 packet", e)
        }
    }

    private fun stopVpn() {
        isRunning = false

        try {
            vpnThread?.interrupt()
            vpnThread?.join(1000)
            vpnInterface?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping VPN", e)
        } finally {
            vpnInterface = null
            vpnThread = null
            stopSelf()
        }

        Log.i(TAG, "IPv4 Only VPN stopped")
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }
}