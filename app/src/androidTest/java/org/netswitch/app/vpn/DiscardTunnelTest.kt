package org.netswitch.app.vpn

import android.os.ParcelFileDescriptor
import android.system.Os
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscardTunnelTest {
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
