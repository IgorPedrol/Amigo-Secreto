package br.com.amigosecreto.api.model

/**
 * Variações visuais da meia de Natal definidas aleatoriamente ao criar cada link.
 * Não contém nenhum dado sensível (zero spoiler).
 */
enum class EstiloMeia(val codigo: String) {
    CLASSIC_RED("classic-red"),
    EMERALD_TREE("emerald-tree"),
    CANDY_CANE("candy-cane"),
    MIDNIGHT_SNOW("midnight-snow"),
    GINGER_COCOA("ginger-cocoa"),
    ROYAL_GOLD("royal-gold")
}
