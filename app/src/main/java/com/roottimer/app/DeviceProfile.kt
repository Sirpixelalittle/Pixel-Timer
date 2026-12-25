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

    private const val KERNEL_61_CURRENT = "6.1.172-android14-11-g685790ab5382-ab16614533"
    private const val KERNEL_61_STALLION = "6.1.172-android14-11-g7275f8d02a81-ab16585500"
    private const val KERNEL_612_PIXEL10 = "6.12.81-android16-6-ge0dafbce8d5c-ab16588451-4k"
    private const val KERNEL_612_PIXEL11 = "6.12.81-android16-6-gda51e9e59a3c-ab16583845-4k"

    private fun pixel9(device: String, label: String) = Profile(
        device = device,
        kernel = KERNEL_61_CURRENT,
        pageSize = 4096L,
        label = label,
        build = "CP4A.261205.008.B2",
        payload = "libtimer_pixel9.so",
    )

    private fun profile(
        device: String,
        kernel: String,
        label: String,
        build: String,
        payload: String,
    ) = Profile(device, kernel, 4096L, label, build, payload)

    val PROFILES = listOf(
        profile(
            device = "husky",
            kernel = "6.1.162-android14-11-g9dd05ae3a1de-ab16261587",
            label = "Pixel 8 Pro",
            build = "CP3A.261005.005",
            payload = "libtimer_husky.so",
        ),
        pixel9("tegu", "Pixel 9a"),
        pixel9("tokay", "Pixel 9"),
        pixel9("caiman", "Pixel 9 Pro"),
        pixel9("komodo", "Pixel 9 Pro XL"),
        pixel9("comet", "Pixel 9 Pro Fold"),
        profile(
            device = "stallion",
            kernel = KERNEL_61_STALLION,
            label = "Pixel 10a",
            build = "CP4A.261205.008.B4",
            payload = "libtimer_stallion.so",
        ),
        profile(
            device = "frankel",
            kernel = KERNEL_612_PIXEL10,
            label = "Pixel 10",
            build = "CP4A.261205.008.B3",
            payload = "libtimer_pixel10.so",
        ),
        profile(
            device = "blazer",
            kernel = KERNEL_612_PIXEL10,
            label = "Pixel 10 Pro",
            build = "CP4A.261205.008.B3",
            payload = "libtimer_pixel10.so",
        ),
        profile(
            device = "mustang",
            kernel = KERNEL_612_PIXEL10,
            label = "Pixel 10 Pro XL",
            build = "CP4A.261205.008.B3",
            payload = "libtimer_pixel10.so",
        ),
        profile(
            device = "rango",
            kernel = KERNEL_612_PIXEL10,
            label = "Pixel 10 Pro Fold",
            build = "CP4A.261205.008.B3",
            payload = "libtimer_pixel10.so",
        ),
        profile(
            device = "cubs",
            kernel = KERNEL_612_PIXEL11,
            label = "Pixel 11",
            build = "CP4A.261205.008.A2/B2",
            payload = "libtimer_pixel11.so",
        ),
        profile(
            device = "grizzly",
            kernel = KERNEL_612_PIXEL11,
            label = "Pixel 11 Pro",
            build = "CP4A.261205.008.A2/B2",
            payload = "libtimer_pixel11.so",
        ),
        profile(
            device = "kodiak",
            kernel = KERNEL_612_PIXEL11,
            label = "Pixel 11 Pro XL",
            build = "CP4A.261205.008.A2/B2",
            payload = "libtimer_pixel11.so",
        ),
        profile(
            device = "yogi",
            kernel = KERNEL_612_PIXEL11,
            label = "Pixel 11 Pro Fold",
            build = "CP4A.261205.008.A2/B2",
            payload = "libtimer_pixel11.so",
        ),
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
