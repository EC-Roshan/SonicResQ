package com.sonicresq.app.domain.model

enum class EmergencyType(
    val code: String,
    val displayName: String
) {
    SOS(
        code = "SOS",
        displayName = "General SOS"
    ),

    MEDICAL(
        code = "MED",
        displayName = "Medical Emergency"
    ),

    FIRE(
        code = "FIR",
        displayName = "Fire Hazard"
    ),

    FLOOD(
        code = "FLD",
        displayName = "Flood / Water Hazard"
    ),

    COLLAPSE(
        code = "COL",
        displayName = "Building Collapse"
    ),

    SECURITY(
        code = "SEC",
        displayName = "Security Threat"
    )
}

enum class EmergencyCondition(
    val code: String,
    val displayName: String
) {
    NONE(
        code = "NONE",
        displayName = "None / Normal"
    ),

    BLEEDING(
        code = "BLD",
        displayName = "Severe Bleeding"
    ),

    TRAPPED(
        code = "TRP",
        displayName = "Person Trapped"
    ),

    BURN(
        code = "BURN",
        displayName = "Burn Injury"
    ),

    UNCONSCIOUS(
        code = "UNCN",
        displayName = "Unconscious Person"
    ),

    WATER(
        code = "WTR",
        displayName = "Water Emergency"
    ),

    FIRE(
        code = "FIRE",
        displayName = "Fire Emergency"
    ),

    BUILDING_COLLAPSE(
        code = "COL",
        displayName = "Building Collapse"
    )
}

enum class EmergencyStatus {
    DRAFT,
    READY,
    SENDING,
    SENT,
    RECEIVED,
    ACKNOWLEDGED,
    FAILED
}

enum class LocationSource {
    GPS,
    MANUAL,
    LAST_KNOWN,
    UNKNOWN
}

data class Emergency(
    val messageId: String,
    val type: EmergencyType,
    val severity: Int,
    val victims: Int,
    val condition: EmergencyCondition,
    val location: String,
    val locationSource: LocationSource,
    val timestamp: Long,
    val status: EmergencyStatus
)