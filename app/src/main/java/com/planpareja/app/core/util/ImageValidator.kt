package com.planpareja.app.core.util

object ImageValidator {

    const val MAX_BYTES = 5 * 1024 * 1024 // 5 MB (límite del bucket eventos-media)

    fun validarImagen(bytes: ByteArray) {
        require(bytes.isNotEmpty()) { "La imagen está vacía." }
        require(bytes.size <= MAX_BYTES) { "La imagen supera el máximo permitido de 5 MB." }
        require(esFormatoPermitido(bytes)) {
            "Formato de imagen no soportado. Usá JPG, PNG o WebP."
        }
    }

    fun esFormatoPermitido(bytes: ByteArray): Boolean =
        esJpeg(bytes) || esPng(bytes) || esWebp(bytes)

    private fun esJpeg(b: ByteArray): Boolean =
        b.size >= 3 &&
            b[0] == 0xFF.toByte() &&
            b[1] == 0xD8.toByte() &&
            b[2] == 0xFF.toByte()

    private fun esPng(b: ByteArray): Boolean =
        b.size >= 8 &&
            b[0] == 0x89.toByte() &&
            b[1] == 0x50.toByte() &&
            b[2] == 0x4E.toByte() &&
            b[3] == 0x47.toByte() &&
            b[4] == 0x0D.toByte() &&
            b[5] == 0x0A.toByte() &&
            b[6] == 0x1A.toByte() &&
            b[7] == 0x0A.toByte()

    private fun esWebp(b: ByteArray): Boolean =
        b.size >= 12 &&
            b[0] == 0x52.toByte() && b[1] == 0x49.toByte() && b[2] == 0x46.toByte() && b[3] == 0x46.toByte() &&
            b[8] == 0x57.toByte() && b[9] == 0x45.toByte() && b[10] == 0x42.toByte() && b[11] == 0x50.toByte()
}
