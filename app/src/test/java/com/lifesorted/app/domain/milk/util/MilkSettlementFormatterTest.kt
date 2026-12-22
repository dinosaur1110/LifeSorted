package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MilkSettlementFormatterTest {

    @Test
    fun formatWhatsAppSummary_supportsCustomEighthToSeventhCycle() {
        val config = MilkConfigModel(
            startDate = LocalDate.of(2026, 12, 8),
            defaultQuantityKg = 1.0,
            billingCycleDay = 8,
            isSetupComplete = true
        )
        val cycle = BillingCycleUtils.buildCycle(YearMonth.of(2026, 12), cycleStartDay = 8)
        val rates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 8), ratePerKg = 70.0),
            RateEntry(id = 2, effectiveFrom = LocalDate.of(2027, 1, 1), ratePerKg = 75.0)
        )
        val overrides = listOf(
            DayOverride(date = LocalDate.of(2026, 12, 20), quantityKg = 0.0),
            DayOverride(date = LocalDate.of(2027, 1, 3), quantityKg = 1.5)
        )

        val summary = MilkCalculator.calculateCycle(
            cycle = cycle,
            config = config,
            rates = rates,
            overrides = overrides,
            asOfDate = LocalDate.of(2027, 1, 7)
        )

        val text = MilkSettlementFormatter.formatWhatsAppSummary(summary)

        assertTrue(text.contains("8 Dec 2026 – 7 Jan 2027"))
        assertTrue(text.contains("Days Delivered: 30"))
        assertTrue(text.contains("Days Skipped (1): Dec 20"))
        assertTrue(text.contains("Jan 3: 1.5 kg"))
        assertTrue(text.contains("Dec 8–31: 23 kg × ₹70 = ₹1,610"))
        assertTrue(text.contains("Jan 1–7: 7.5 kg × ₹75 = ₹562.50"))
        assertTrue(text.contains("30.5 kg"))
        assertTrue(text.contains("₹2,172.50"))

        val customItemText = MilkSettlementFormatter.formatWhatsAppSummary(
            summary = summary,
            itemName = "Water Jars",
            unitLabel = "jar"
        )
        assertTrue(customItemText.contains("Water Jars Bill Summary"))
        assertTrue(customItemText.contains("30.5 jar"))
    }
}
