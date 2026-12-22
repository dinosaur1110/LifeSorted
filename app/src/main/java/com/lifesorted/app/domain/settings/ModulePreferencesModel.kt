package com.lifesorted.app.domain.settings

data class ModulePreferencesModel(
    val isBillsEnabled: Boolean = true,
    val isDuesEnabled: Boolean = true,
    val isDailyEnabled: Boolean = true,
    val dailyItemName: String = DEFAULT_DAILY_ITEM_NAME,
    val dailyItemUnit: String = DEFAULT_DAILY_ITEM_UNIT
) {
    companion object {
        const val DEFAULT_DAILY_ITEM_NAME = "Milk"
        const val DEFAULT_DAILY_ITEM_UNIT = "kg"

        val ITEM_PRESETS = listOf("Milk", "Water Jars", "Tiffin", "Coconut Water", "Newspaper")
        val UNIT_PRESETS = listOf("kg", "L", "jar", "pkt", "pc")
    }
}
