package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object SubstationConstraints {
    const val CONFIG_DOC_ID = "main"
    const val DEFAULT_SUBSTATION_NAME = "33/11 kV Substation Live Feeder Status"

    // Default Super Admin credentials (ID: gazoleccc, salted SHA-256 hash verified at login)
    const val SUPER_ADMIN_ID = "gazoleccc"
    const val SUPER_ADMIN_SALT = "gridpulse_gazole_v1"
    const val SUPER_ADMIN_HASH = "dba5b6b03196d5c4b4af74e1db0774ca701cd3cc47792382eb042832e7c3f7e0"

    const val DEFAULT_OPERATOR_ID = "gazoleccc"
    const val DEFAULT_OPERATOR_PIN = "1234"

    const val MIN_SUBSTATION_NAME = 1
    const val MAX_SUBSTATION_NAME = 120
    const val MIN_OPERATOR_ID = 2
    const val MAX_OPERATOR_ID = 40
    const val MIN_PIN_LENGTH = 4
    const val MAX_PIN_LENGTH = 16

    const val MIN_USER_DISPLAY_NAME = 1
    const val MAX_USER_DISPLAY_NAME = 80
    const val MIN_LOGIN_ID = 2
    const val MAX_LOGIN_ID = 40
    const val MIN_PASSWORD_LENGTH = 4
    const val MAX_PASSWORD_LENGTH = 64
    val LOGIN_ID_REGEX = Regex("^[a-zA-Z0-9_.\\-]+$")

    const val MIN_FEEDER_NAME = 1
    const val MAX_FEEDER_NAME = 80
    const val MAX_FEEDER_CODE = 32
    const val MAX_FEEDER_AREA = 100
    const val MAX_OUTAGE_REASON = 200
    const val MAX_ESTIMATED_RESTORATION = 80
    const val MAX_DISPLAY_ORDER = 10000L

    val OUTAGE_REASON_PRESETS = listOf(
        "Scheduled Maintenance",
        "Line Fault",
        "Load Shedding",
        "Transformer Inspection",
        "Tree Trimming / Clearance",
        "Emergency Shutdown"
    )

    val RESTORATION_ETA_PRESETS = listOf(
        "~30 mins",
        "~1 hour",
        "~2 hours",
        "Today, 05:00 PM",
        "Today, 08:00 PM"
    )
}

@Keep
@IgnoreExtraProperties
data class SubstationConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val substationName: String = SubstationConstraints.DEFAULT_SUBSTATION_NAME,
    val operatorId: String = SubstationConstraints.DEFAULT_OPERATOR_ID,
    val operatorPinHash: String = "",
    val operatorPinSalt: String = "",
    val initializedDefaults: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Feeder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val code: String = "",
    val area: String = "",
    val substationName: String = "",
    val powerOn: Boolean = true,
    val outageReason: String = "",
    val estimatedRestoration: String = "",
    val displayOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedSubstation(fallbackSubstationName: String): String {
        val clean = substationName.trim()
        return if (clean.isNotEmpty()) clean else fallbackSubstationName.trim()
    }

    fun detectedVoltageLevel(): VoltageLevelFilter {
        val combined = "$code $name"
        val has33 = VOLTAGE_33_REGEX.containsMatchIn(combined)
        val has11 = VOLTAGE_11_REGEX.containsMatchIn(combined)
        return when {
            has33 && !has11 -> VoltageLevelFilter.KV_33
            has11 && !has33 -> VoltageLevelFilter.KV_11
            has33 -> VoltageLevelFilter.KV_33
            else -> VoltageLevelFilter.KV_11
        }
    }

    fun voltageTag(): String = when (detectedVoltageLevel()) {
        VoltageLevelFilter.KV_33 -> "33 kV"
        else -> "11 kV"
    }

    private companion object {
        val VOLTAGE_33_REGEX = Regex("\\b33\\s*k\\s*v\\b", RegexOption.IGNORE_CASE)
        val VOLTAGE_11_REGEX = Regex("\\b11\\s*k\\s*v\\b", RegexOption.IGNORE_CASE)
    }
}

@Keep
@IgnoreExtraProperties
data class ManagedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val loginId: String = "",
    val password: String = "",
    val role: String = ManagedUserRole.VIEWER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedRole(): ManagedUserRole =
        enumValues<ManagedUserRole>().firstOrNull { it.name == role } ?: ManagedUserRole.VIEWER
}

enum class ManagedUserRole(val label: String) {
    OPERATOR("Operator"),
    VIEWER("Viewer")
}

enum class AccessRole {
    NONE,
    ADMIN,
    OPERATOR,
    VIEWER
}

data class LoggedInSession(
    val role: AccessRole,
    val loginId: String,
    val displayName: String
)

enum class AdminTab {
    FEEDERS,
    USERS
}

enum class FeederFilter {
    ALL,
    ON,
    OFF
}

enum class VoltageLevelFilter(val label: String) {
    ALL("All Voltages"),
    KV_33("33 kV"),
    KV_11("11 kV")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
