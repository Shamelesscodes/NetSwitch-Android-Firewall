package org.netswitch.app.vpn

import android.os.ParcelFileDescriptor
import android.system.Os
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscardTunnelTest {
    @Test(timeout = 30000)
    fun repeatedIdleAndBusyShutdownReleasesEveryReader() {
        val failed = CountDownLatch(1)
        fun readers() = Thread.getAllStackTraces().keys.count { it.name == "NetSwitch-discard" && it.isAlive }
        fun descriptors() = checkNotNull(File("/proc/self/fd").list()).size
        val before = readers()
        val initial = descriptors()
        repeat(50) { index ->
            val pipe = ParcelFileDescriptor.createPipe()
            val fd = pipe[0].fileDescriptor
            pipe[1].use { writer ->
                DiscardTunnel.open(pipe[0]) { failed.countDown() }.use {
                    if (index % 2 == 0) Os.write(writer.fileDescriptor, ByteArray(1500), 0, 1500)
                }
            }
            assertFalse(fd.valid())
        }
        assertTrue(readers() == before)
        assertTrue(failed.count == 1L)
        Log.i("NetSwitchAudit", "50 pipe cycles process FDs before=$initial after=${descriptors()}")
    }

    @Test(timeout = 60000)
    fun syntheticPipeLoadAndIdleSample() {
        val pipe = ParcelFileDescriptor.createPipe()
        val failed = CountDownLatch(1)
        pipe[1].use { writer ->
            DiscardTunnel.open(pipe[0]) { failed.countDown() }.use {
                val buffer = ByteArray(1024)
                val pss = Debug.getPss()
                val idle = Process.getElapsedCpuTime()
                val start = SystemClock.elapsedRealtime()
                SystemClock.sleep(2000)
                val awake = SystemClock.elapsedRealtime()
                val busy = Process.getElapsedCpuTime()
                repeat(4096) {
                    assertTrue(Os.write(writer.fileDescriptor, buffer, 0, buffer.size) == buffer.size)
                }
                val end = Process.getElapsedCpuTime()
                val elapsed = SystemClock.elapsedRealtime() - awake
                Log.i("NetSwitchAudit", "Process PSS KiB=$pss idle wall ms=${awake-start} CPU ms=${busy-idle} " +
                    "4 MiB pipe writes wall ms=$elapsed CPU ms=${end-busy}")
            }
        }
        assertTrue(failed.count == 1L)
    }

    @Test(timeout = 10000)
    fun shutdownWakesIdleReaderAndClosesDescriptor() {
        val pipe = ParcelFileDescriptor.createPipe()
        val fd = pipe[0].fileDescriptor
        val failed = CountDownLatch(1)
        pipe[1].use { writer ->
            val tunnel = DiscardTunnel.open(pipe[0]) { failed.countDown() }
            try {
                Os.write(writer.fileDescriptor, byteArrayOf(1), 0, 1)
                assertFalse(failed.await(100, TimeUnit.MILLISECONDS))
            } finally {
                tunnel.close()
                tunnel.close()
            }
            assertFalse(fd.valid())
            assertFalse(failed.await(50, TimeUnit.MILLISECONDS))
        }
    }

    @Test(timeout = 10000)
    fun unexpectedDisconnectReportsFailureAndCanBeClosed() {
        val pipe = ParcelFileDescriptor.createPipe()
        val failed = CountDownLatch(1)
        DiscardTunnel.open(pipe[0]) { failed.countDown() }.use {
            pipe[1].close()
            assertTrue(failed.await(5, TimeUnit.SECONDS))
        }
    }
}
