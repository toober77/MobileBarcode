package com.github.toober77.mobilebarcode

import com.google.zxing.oned.Code39Writer

object Code39 {
    /** 條碼兩側的靜區（quiet zone）寬度，單位為模組數，規範要求至少 10 倍窄條寬。 */
    const val QUIET_ZONE_MODULES = 10

    /** 以 ZXing 產生 Code 39 模組（true = 黑條），不含靜區、不加檢查碼。 */
    fun encode(contents: String): BooleanArray = Code39Writer().encode(contents)
}
