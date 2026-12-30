package io.github.bozinsky2023.ingameassistant.core

/** Come chiedere al sistema di aprire un'app in finestra fluttuante. */
data class LaunchSpec(val windowingMode: Int, val useBounds: Boolean, val booleanExtras: List<String>) {
    companion object {
        /** WINDOWING_MODE_FREEFORM di Android. */
        private val STANDARD = LaunchSpec(5, true, emptyList())

        /** Finestra piccola di Funtouch/OriginOS: valori ricavati da progetti pubblici, non provati. */
        private val VIVO = LaunchSpec(106, false, listOf("vivo_small_window", "is_vivo_freeform"))

        /**
         * Vista pop-up di Nothing OS. Con la modalità 5 Android tiene visibile la barra di stato
         * finché la finestra è aperta; questa non rientra in quel controllo. Da provare sul telefono.
         */
        val NOTHING = LaunchSpec(102, false, emptyList())

        fun forManufacturer(name: String): LaunchSpec = when (name.lowercase()) {
            "nothing" -> NOTHING
            "vivo", "iqoo" -> VIVO
            else -> STANDARD
        }
    }
}
