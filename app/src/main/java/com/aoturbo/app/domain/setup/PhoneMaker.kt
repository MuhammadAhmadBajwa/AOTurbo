package com.aoturbo.app.domain.setup

import java.util.Locale

/**
 * Groups of phone makers whose settings use the same menu names. The names and steps that a person
 * reads are in strings.xml (see ui/setup/PhoneGuide.kt).
 */
enum class PhoneMaker(private vararg val names: String) {
    SAMSUNG("samsung"),
    XIAOMI("xiaomi", "redmi", "poco"),
    OPPO("oppo", "realme", "oneplus"),
    VIVO("vivo", "iqoo"),
    TRANSSION("infinix", "tecno", "itel", "transsion"),

    /** Settings close to plain Android, where opening and marking a line is known to work. */
    PIXEL("google", "motorola", "nokia", "hmd"),
    OTHER;

    companion object {
        /** Finds the group from `Build.MANUFACTURER` and `Build.BRAND`. The answer stays on the phone. */
        fun from(manufacturer: String?, brand: String?): PhoneMaker {
            val candidates = listOfNotNull(brand, manufacturer).map { it.trim().lowercase(Locale.ROOT) }
            return candidates.firstNotNullOfOrNull { name ->
                entries.firstOrNull { maker -> maker.names.any { name == it || name.startsWith("$it ") } }
            } ?: OTHER
        }
    }
}
