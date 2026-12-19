package com.example.yunzhangben

import com.example.yunzhangben.ui.format.formatAmount
import com.example.yunzhangben.ui.format.formatMoney
import com.example.yunzhangben.ui.format.parseAmountToCents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun yuanToCents() {
        assertEquals(1234L, parseAmountToCents("12.34"))
        assertEquals(10L, parseAmountToCents("0.1"))
        assertEquals(0L, parseAmountToCents("0"))
    }

    @Test
    fun centsToYuanKeepsTwoDecimals() {
        assertEquals("12.34", formatAmount(1234))
        assertEquals("0.05", formatAmount(5))
        assertEquals("1,234.56", formatAmount(123456))
    }

    @Test
    fun moneyIncludesSymbol() {
        assertEquals("¥ 1,234.56", formatMoney(123456))
    }

    @Test
    fun invalidInputRejected() {
        assertNull(parseAmountToCents(""))
        assertNull(parseAmountToCents("."))
        assertNull(parseAmountToCents("-1"))
        assertNull(parseAmountToCents("abc"))
    }
}
