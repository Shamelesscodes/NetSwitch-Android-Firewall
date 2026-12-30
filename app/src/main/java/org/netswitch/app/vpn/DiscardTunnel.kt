package org.netswitch.app.vpn

import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/** A nonblocking TUN, with a pipe that wakes an otherwise indefinite poll on shutdown. */
internal class DiscardTunnel private constructor(
    private val tun: ParcelFileDescriptor,
    private val wake: Array<ParcelFileDescriptor>,
    private val readerFailed: (DiscardTunnel) -> Unit,
) : Closeable {
    private val closed = AtomicBoolean()
    private val reader = Thread({
        try {
            drain()
        } catch (_: Exception) {
            if (!closed.get()) readerFailed(this)
        }
    }, "NetSwitch-discard")

    private fun drain() {
        val buffer = ByteArray(65535)
        val descriptors = arrayOf(tun, wake[0]).map { descriptor ->
            StructPollfd().apply {
                fd = descriptor.fileDescriptor
                events = OsConstants.POLLIN.toShort()
            }
        }.toTypedArray()
        while (!closed.get()) {
            try {
                Os.poll(descriptors, -1)
                if (closed.get() || descriptors[1].revents.toInt() != 0) return
                if (descriptors[0].revents.toInt() and OsConstants.POLLIN == 0) {
                    throw IOException("Tunnel disconnected")
                }
                if (Os.read(tun.fileDescriptor, buffer, 0, buffer.size) <= 0) {
                    throw IOException("Tunnel ended")
                }
            } catch (error: ErrnoException) {
                if (error.errno != OsConstants.EINTR && error.errno != OsConstants.EAGAIN) throw error
            }
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        try {
            wake[1].close() // POLLHUP wakes the reader without a polling timer.
            reader.join()
        } finally {
            try {
                wake[0].close()
            } finally {
                tun.close()
            }
        }
    }

    companion object {
        fun open(tun: ParcelFileDescriptor, failed: (DiscardTunnel) -> Unit): DiscardTunnel {
            try {
                val pipe = ParcelFileDescriptor.createPipe()
                try {
                    return DiscardTunnel(tun, pipe, failed).also { it.reader.start() }
                } catch (error: Throwable) {
                    pipe.forEach { runCatching { it.close() } }
                    throw error
                }
            } catch (error: Throwable) {
                tun.close()
                throw error
            }
        }
    }
}
