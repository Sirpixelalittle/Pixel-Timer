package com.roottimer.app

import android.os.Build
import android.system.Os
import android.system.OsConstants

/** Exact device/kernel profiles the native payloads are derived from. */
object DeviceProfile {
    data class Profile(
        val device: String,
        val kernel: String,
        val pageSize: Long,
        val label: String,
        val build: String,
        val payload: String,
    )

    private const val KERNEL_PIXEL9 = "6.1.172-android14-11-g685790ab5382-ab16614533"

    private fun pixel9(device: String, label: String) = Profile(
        device = device,
        kernel = KERNEL_PIXEL9,
        pageSize = 4096L,
        label = label,
        build = "CP4A.261205.008.B2",
        payload = "libtimer_pixel9.so",
    )

    val PROFILES = listOf(
        Profile(
            device = "husky",
            kernel = "6.1.162-android14-11-g9dd05ae3a1de-ab16261587",
            pageSize = 4096L,
            label = "Pixel 8 Pro",
            build = "CP3A.261005.005",
            payload = "libtimer_husky.so",
        ),
        pixel9("tegu", "Pixel 9a"),
        pixel9("tokay", "Pixel 9"),
        pixel9("caiman", "Pixel 9 Pro"),
        pixel9("komodo", "Pixel 9 Pro XL"),
        pixel9("comet", "Pixel 9 Pro Fold"),
    )

    /** The matching profile for this device/kernel, or null if unsupported. */
    fun current(): Profile? = try {
        val release = Os.uname().release
        val pageSize = Os.sysconf(OsConstants._SC_PAGESIZE)
        PROFILES.firstOrNull {
            it.device == Build.DEVICE && it.kernel == release && it.pageSize == pageSize
        }
    } catch (_: Exception) {
        null
    }

    fun isSupported(): Boolean = current() != null
}
