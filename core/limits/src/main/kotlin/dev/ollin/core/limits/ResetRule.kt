package dev.ollin.core.limits

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId

/** When a quota starts over. JSON shape: `{"type": "Daily", "zone": "UTC", "time": "00:00"}`. */
@Serializable
sealed interface ResetRule {
    @Serializable
    @SerialName("Daily")
    data class Daily(
        @Serializable(ZoneIdSerializer::class) val zone: ZoneId,
        @Serializable(LocalTimeSerializer::class) val time: LocalTime,
    ) : ResetRule

    @Serializable
    @SerialName("Weekly")
    data class Weekly(
        @Serializable(ZoneIdSerializer::class) val zone: ZoneId,
        val day: DayOfWeek,
        @Serializable(LocalTimeSerializer::class) val time: LocalTime,
    ) : ResetRule

    /** First day of each calendar month, 00:00 in [zone]. */
    @Serializable
    @SerialName("MonthlyCalendar")
    data class MonthlyCalendar(
        @Serializable(ZoneIdSerializer::class) val zone: ZoneId,
    ) : ResetRule

    /** [duration] after the resource's last activity (e.g. pause after a week idle). */
    @Serializable
    @SerialName("Rolling")
    data class Rolling(
        @Serializable(DurationSerializer::class) val duration: Duration,
    ) : ResetRule

    /** A hard expiry. The API's expiry wins; otherwise creation time + [afterCreation]. */
    @Serializable
    @SerialName("ExpiresAt")
    data class ExpiresAt(
        @Serializable(DurationSerializer::class) val afterCreation: Duration? = null,
    ) : ResetRule

    @Serializable
    @SerialName("None")
    data object None : ResetRule
}

internal object ZoneIdSerializer : KSerializer<ZoneId> {
    override val descriptor = PrimitiveSerialDescriptor("dev.ollin.ZoneId", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): ZoneId {
        val raw = decoder.decodeString()
        // Offsets like "+03:00" are rejected on purpose: only IANA ids follow DST changes.
        require(raw == "UTC" || raw.contains('/')) { "Zone must be an IANA id, got '$raw'" }
        return ZoneId.of(raw)
    }

    override fun serialize(encoder: Encoder, value: ZoneId) = encoder.encodeString(value.id)
}

internal object LocalTimeSerializer : KSerializer<LocalTime> {
    override val descriptor = PrimitiveSerialDescriptor("dev.ollin.LocalTime", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): LocalTime = LocalTime.parse(decoder.decodeString())

    override fun serialize(encoder: Encoder, value: LocalTime) = encoder.encodeString(value.toString())
}

internal object DurationSerializer : KSerializer<Duration> {
    override val descriptor = PrimitiveSerialDescriptor("dev.ollin.Duration", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Duration = Duration.parse(decoder.decodeString())

    override fun serialize(encoder: Encoder, value: Duration) = encoder.encodeString(value.toString())
}
