package com.example.groceryapp.voip

import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Network scanning with Ping (ICMP), used by the Voice call screen to find the other phone.
 *
 * It pings every address of this phone's Wi-Fi network (x.x.x.1 – x.x.x.254) with the system
 * `ping` command, which sends real ICMP Echo Requests (Java's InetAddress.isReachable() may use TCP
 * instead, so it isn't used). Devices that answer with an ICMP Echo Reply are returned.
 * In Wireshark, filter `icmp` to see the requests and replies.
 *
 * Note: some devices (e.g. Windows PCs with the default firewall) don't answer pings.
 */
object NetworkScanner {

    private const val THREADS = 32        // pings running at the same time
    private const val TIMEOUT_SECONDS = 1 // wait for each reply

    /** The first three parts of [myIp], e.g. "192.168.1" for "192.168.1.10"; null if not IPv4. */
    fun subnetOf(myIp: String): String? =
        myIp.split(".").takeIf { it.size == 4 }?.take(3)?.joinToString(".")

    /** Sends one ICMP Echo Request to [ip]; true if it answered. Blocks for up to about 1 second. */
    fun ping(ip: String): Boolean = try {
        val process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", TIMEOUT_SECONDS.toString(), ip)
            .redirectErrorStream(true)
            .start()
        process.inputStream.readBytes() // drain the output so the process can finish
        process.waitFor() == 0          // ping exits with 0 when a reply was received
    } catch (e: Exception) {
        false
    }

    /**
     * Pings x.x.x.1 – x.x.x.254 of [myIp]'s network (skipping [myIp] itself) and returns the
     * addresses that replied, in order. Blocking: call it from a background thread (about 10 s).
     */
    fun scan(myIp: String): List<String> {
        val subnet = subnetOf(myIp) ?: return emptyList()
        val targets = (1..254).map { "$subnet.$it" }.filter { it != myIp }
        val pool = Executors.newFixedThreadPool(THREADS)
        return try {
            val results = pool.invokeAll(targets.map { ip -> Callable { ip to ping(ip) } }, 60, TimeUnit.SECONDS)
            results.mapNotNull { future ->
                runCatching { future.get() }.getOrNull()?.takeIf { it.second }?.first
            }
        } finally {
            pool.shutdownNow()
        }
    }
}
