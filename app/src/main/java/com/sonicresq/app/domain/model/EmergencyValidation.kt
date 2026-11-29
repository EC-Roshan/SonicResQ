package com.sonicresq.app.domain.model

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList()
)

object EmergencyValidator {

    private const val MIN_SEVERITY = 1
    private const val MAX_SEVERITY = 5

    private const val MIN_VICTIMS = 1
    private const val MAX_VICTIMS = 99

    fun validate(
        type: EmergencyType?,
        severity: Int?,
        victims: Int?,
        condition: EmergencyCondition?,
        location: String?,
        locationSource: LocationSource?
    ): ValidationResult {

        val errors = mutableListOf<String>()

        // Emergency type
        if (type == null) {
            errors.add("Emergency type is required")
        }

        // Severity
        if (severity == null) {
            errors.add("Severity is required")
        } else if (severity !in MIN_SEVERITY..MAX_SEVERITY) {
            errors.add("Severity must be between 1 and 5")
        }

        // Victims
        if (victims == null) {
            errors.add("Number of people is required")
        } else if (victims !in MIN_VICTIMS..MAX_VICTIMS) {
            errors.add("Number of people must be between 1 and 99")
        }

        // Condition
        if (condition == null) {
            errors.add("Emergency condition is required")
        }

        // Location
        if (location.isNullOrBlank()) {
            errors.add("Location is required")
        }

        // Location source
        if (locationSource == null) {
            errors.add("Location source is required")
        }

        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors
        )
    }
}