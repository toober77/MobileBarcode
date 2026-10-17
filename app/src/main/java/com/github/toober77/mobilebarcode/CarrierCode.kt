package com.github.toober77.mobilebarcode

/**
 * 財政部電子發票「手機條碼」載具號碼：
 * 第 1 碼固定為 "/"，後面 7 碼由 0-9、A-Z（大寫）、"."、"+"、"-" 組成，共 8 碼，以 Code 39 編碼。
 */
object CarrierCode {
    const val LENGTH = 8
    private val PATTERN = Regex("^/[0-9A-Z.+\\-]{7}$")
    private val ALLOWED_BODY = Regex("[0-9A-Z.+\\-]")

    /** 去除空白、轉大寫；若使用者只輸入 7 碼，自動在前面補上 "/"。 */
    fun normalize(input: String): String {
        val cleaned = input.filterNot { it.isWhitespace() }.uppercase()
        return if (cleaned.length == LENGTH - 1 && !cleaned.startsWith("/")) "/$cleaned" else cleaned
    }

    fun isValid(code: String): Boolean = PATTERN.matches(code)

    /** 回傳錯誤訊息（繁體中文），格式正確時回傳 null。輸入應先經過 [normalize]。 */
    fun validationError(code: String): String? = when {
        code.isEmpty() -> "請輸入手機條碼"
        !code.startsWith("/") -> "手機條碼第一碼必須是「/」"
        code.drop(1).any { !ALLOWED_BODY.matches(it.toString()) } ->
            "只能包含數字 0-9、大寫英文 A-Z 與 . + - 符號"
        code.length != LENGTH -> "手機條碼共 8 碼（「/」加 7 碼），目前 ${code.length} 碼"
        else -> null
    }
}
