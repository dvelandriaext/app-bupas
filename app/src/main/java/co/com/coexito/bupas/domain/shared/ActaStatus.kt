package co.com.coexito.bupas.domain.shared

enum class EstadoGeneracionActa(val displayName: String) {
    GENERADA("Generada"),
    ERROR_GENERACION("Error de generación");

    companion object {
        fun fromRaw(raw: String?): EstadoGeneracionActa =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.displayName.equals(raw, ignoreCase = true)
            } ?: GENERADA
    }
}

enum class EstadoEnvioActa(val displayName: String) {
    ENVIADA("Enviada"),
    ERROR_ENVIO("Error de envío");

    companion object {
        fun fromRaw(raw: String?): EstadoEnvioActa =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.displayName.equals(raw, ignoreCase = true)
            } ?: ENVIADA
    }
}
