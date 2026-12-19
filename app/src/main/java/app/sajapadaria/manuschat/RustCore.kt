package app.sajapadaria.manuschat

object RustCore {
    init { try { System.loadLibrary("rustcore") } catch (_: UnsatisfiedLinkError) { } }
    external fun nativeVersion(): String
    external fun clampHistoryLimit(requested: Int): Int
    fun safeLimit(requested: Int) = try { clampHistoryLimit(requested) } catch (_: UnsatisfiedLinkError) { requested.coerceIn(1, 100) }
}
