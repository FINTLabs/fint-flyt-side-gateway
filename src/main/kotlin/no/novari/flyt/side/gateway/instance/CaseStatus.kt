package no.novari.flyt.side.gateway.instance

import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Status for a source application instance.")
data class CaseStatus(
    @JsonProperty("archiveCaseId")
    @field:Schema(description = "Archive case id for the Flyt case.", example = "2026/456")
    val archiveCaseId: String,
)
