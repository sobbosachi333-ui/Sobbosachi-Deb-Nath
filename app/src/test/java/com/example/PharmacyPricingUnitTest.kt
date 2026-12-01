package com.example

import com.example.data.local.MedicineEntity
import com.example.data.repository.CartLineCalculation
import com.example.data.repository.PricingCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class PharmacyPricingUnitTest {

    @Test
    fun boxAndTabletPriceConversionsAreAccurate() {
        // 20 tablets per box at $12.00 buying box price = $0.60 per tablet
        val perTab = PricingCalculator.perTabletFromBox(12.00, 20)
        assertEquals(0.60, perTab, 0.0001)

        // 100 tablets per box at $12.50 buying box price = $0.125 per tablet
        val subCentPerTab = PricingCalculator.perTabletFromBox(12.50, 100)
        assertEquals(0.125, subCentPerTab, 0.0001)

        // Reverse: $0.60 per tablet * 20 tabs = $12.00 box
        val boxPrice = PricingCalculator.boxFromPerTablet(0.60, 20)
        assertEquals(12.00, boxPrice, 0.001)
    }

    @Test
    fun markupAndCartCalculationComputeExactProfit() {
        val med = MedicineEntity(
            id = 1L,
            name = "Amoxicillin 500mg",
            tabletsPerBox = 20,
            buyingBoxPrice = 10.00,
            buyingTabletPrice = 0.50,
            sellingBoxPrice = 15.00,
            sellingTabletPrice = 0.80, // higher loose tablet price
            stockTablets = 100
        )

        assertEquals(5.00, med.boxProfit, 0.001)
        assertEquals(50.0, med.boxMarginPercent, 0.01)
        assertEquals(0.30, med.tabletProfit, 0.001)
        assertEquals(60.0, med.tabletMarginPercent, 0.01)

        // Cart line: 2 boxes + 5 loose tablets
        val line = CartLineCalculation(medicine = med, boxes = 2, tablets = 5)
        assertEquals(45, line.totalTabletsToDeduct)
        assertEquals(22.50, line.lineBuyingCost, 0.001)   // 2*10 + 5*0.50
        assertEquals(34.00, line.lineSellingTotal, 0.001) // 2*15 + 5*0.80
        assertEquals(11.50, line.lineProfit, 0.001)
    }
}
