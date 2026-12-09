package no.novari.flyt.side.gateway.instance

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import no.novari.flyt.gateway.instance.InstanceProcessor
import no.novari.flyt.security.UrlPaths.EXTERNAL_API
import no.novari.flyt.side.gateway.OPEN_API_BEARER_AUTH_SCHEME
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@Tag(name = "Instances", description = "Receive SiDE instances and retrieve case status.")
@SecurityRequirement(name = OPEN_API_BEARER_AUTH_SCHEME)
@RestController
@RequestMapping("$EXTERNAL_API/side/instances")
class SideController(
    private val sideProcessor: InstanceProcessor<SideInstance>,
    private val caseStatusService: CaseStatusService,
) {
    @Operation(
        summary = "Get case status",
        description = "Returns the archive case id for a SiDE instance when a Flyt case exists.",
        responses = [
            ApiResponse(responseCode = "200", description = "Case status found."),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
            ApiResponse(
                responseCode = "403",
                description = "Source application is not authorized.",
                content = [Content()],
            ),
            ApiResponse(
                responseCode = "404",
                description = "No archived case: the instance is unknown, still in progress, or failed.",
                content = [Content()],
            ),
        ],
    )
    @GetMapping("{sourceApplicationInstanceId}/status")
    fun getCaseStatus(
        @Parameter(description = "The `instans_id` the instance was sent with.", example = "19643037")
        @PathVariable sourceApplicationInstanceId: String,
    ): ResponseEntity<CaseStatus> =
        caseStatusService
            .getCaseStatus(sourceApplicationInstanceId)
            ?.let { ResponseEntity.ok(it) }
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Case with sourceApplicationInstanceId=$sourceApplicationInstanceId could not be found",
            )

    @Operation(
        summary = "Submit instance",
        description = "Receives a SiDE instance and maps it to a Flyt instance.",
        responses = [
            ApiResponse(responseCode = "202", description = "Instance accepted for processing.", content = [Content()]),
            ApiResponse(responseCode = "400", description = "Invalid instance payload.", content = [Content()]),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
            ApiResponse(
                responseCode = "403",
                description = "Source application is not authorized.",
                content = [Content()],
            ),
            ApiResponse(responseCode = "413", description = "Request is too large.", content = [Content()]),
            ApiResponse(
                responseCode = "422",
                description = "Instance was rejected: validation error, or no active integration for it.",
                content = [Content()],
            ),
            ApiResponse(
                responseCode = "500",
                description = "File upload or other system error. Send the instance again later.",
                content = [Content()],
            ),
        ],
    )
    @PostMapping
    fun createSideInstance(
        @RequestBody sideInstance: SideInstance,
    ): ResponseEntity<Void> = sideProcessor.processInstance(sideInstance)
}
