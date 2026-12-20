package isr.offlineproject.bcsguru.model

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Broadcasts the device pairing code over the local network via UDP
 * so the desktop reset code generator app can auto-detect and pair.
 *
 * Protocol:
 *   1. Android broadcasts JSON via UDP to 255.255.255.255:54322
 *      containing: {"app":"bcsguru","pairing_code":"...."}
 *   2. Desktop app listens on port 54322 and auto-fills when received
 */
class DeviceBroadcaster(context: Context) {

    companion object {
        private const val TAG = "DeviceBroadcaster"
        private const val BROADCAST_PORT = 54322
        private const val BROADCAST_ADDR = "255.255.255.255"
        private const val BROADCAST_COUNT = 5  // Send 5 times for reliability
    }

    private val wifiManager = context.applicationContext
        .getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val multicastLock = wifiManager.createMulticastLock("bcsguru_broadcast")

    /**
     * Broadcast the pairing code to the local network.
     * Sends the code multiple times for reliability.
     */
    fun broadcastPairingCode(pairingCode: String) {
        if (pairingCode.length != 32) return

        val message = """{"app":"bcsguru","pairing_code":"$pairingCode"}""".toByteArray(Charsets.UTF_8)
        val address = InetAddress.getByName(BROADCAST_ADDR)

        try {
            multicastLock.acquire()

            val socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 500
            }

            for (i in 1..BROADCAST_COUNT) {
                val packet = DatagramPacket(message, message.size, address, BROADCAST_PORT)
                socket.send(packet)
                Log.d(TAG, "Broadcast $i/$BROADCAST_COUNT: ${pairingCode.take(8)}...")
                Thread.sleep(200)
            }

            socket.close()
            Log.d(TAG, "Pairing code broadcast sent")

        } catch (e: Exception) {
            Log.e(TAG, "Broadcast failed", e)
        } finally {
            try { multicastLock.release() } catch (_: Exception) {}
        }
    }
}
