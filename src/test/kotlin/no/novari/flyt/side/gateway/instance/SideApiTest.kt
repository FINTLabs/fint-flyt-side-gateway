package no.novari.flyt.side.gateway.instance

import no.novari.flyt.gateway.instance.FileClient
import no.novari.flyt.gateway.instance.HistoryClient
import no.novari.flyt.gateway.instance.InstanceProcessorFactoryService
import no.novari.flyt.gateway.instance.IntgrConfClient
import no.novari.flyt.gateway.instance.error.GlobalExceptionHandler
import no.novari.flyt.gateway.instance.kafka.InstanceErrorEventProducerService
import no.novari.flyt.gateway.instance.kafka.ReceivedInstanceEventProducerService
import no.novari.flyt.gateway.instance.model.File
import no.novari.flyt.gateway.instance.model.Integration
import no.novari.flyt.gateway.instance.validation.InstanceValidationService
import no.novari.flyt.security.FlytSecurityProperties
import no.novari.flyt.security.SourceApplication
import no.novari.flyt.side.gateway.instance.mapping.SideMappingService
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean
import org.springframework.web.client.RestClient
import tools.jackson.module.kotlin.jsonMapper
import tools.jackson.module.kotlin.kotlinModule
import java.util.UUID

/** The HTTP routes with gateway-starter's processor, `HistoryClient` and `GlobalExceptionHandler`. */
class SideApiTest {
    private val objectMapper = jsonMapper { addModule(kotlinModule()) }
    private val validator = LocalValidatorFactoryBean().apply { afterPropertiesSet() }
    private val fileClient = mock<FileClient>()
    private val receivedInstanceEventProducerService = mock<ReceivedInstanceEventProducerService>()
    private val instanceErrorEventProducerService = mock<InstanceErrorEventProducerService>()
    private val intgrConfClient =
        mock<IntgrConfClient> {
            on { getIntegration(any()) } doReturn
                Integration(
                    id = 1L,
                    sourceApplicationId = SourceApplication.SIDE.id,
                    sourceApplicationIntegrationId = "side",
                    destination = "arkiv",
                    state = Integration.State.ACTIVE,
                    activeConfigurationId = 2L,
                )
        }
    private val historyBuilder = RestClient.builder().baseUrl("http://history/api/intern-klient")
    private val history = MockRestServiceServer.bindTo(historyBuilder).build()

    private val processor =
        SideProcessorConfiguration().sideProcessor(
            InstanceProcessorFactoryService(
                intgrConfClient,
                InstanceValidationService(validator),
                receivedInstanceEventProducerService,
                instanceErrorEventProducerService,
                FlytSecurityProperties(
                    external =
                        FlytSecurityProperties.External(
                            paths = listOf("$INSTANCES/**"),
                            sourceApplication = SourceApplication.SIDE,
                        ),
                ),
                fileClient,
            ),
            SideMappingService(),
        )
    private val mvc =
        standaloneSetup(SideController(processor, CaseStatusService(HistoryClient(historyBuilder.build()))))
            .setControllerAdvice(GlobalExceptionHandler())
            .setMessageConverters(JacksonJsonHttpMessageConverter(objectMapper))
            .setValidator(validator)
            .build()

    @AfterEach
    fun closeValidator() = validator.close()

    @Test
    fun `rejects an instance with an invalid format with 422 before uploading the document`() {
        mvc
            .perform(instancePost(sideInstance(document().copy(format = "pdf"))))
            .andExpect(status().isUnprocessableContent)
            .andExpect(jsonPath("$.message").value("Invalid media type 'pdf'"))

        verifyNoInteractions(fileClient)
        verify(instanceErrorEventProducerService).publishInstanceRejectedErrorEvent(any(), any())
        verify(receivedInstanceEventProducerService, never()).publish(any(), any())
    }

    @Test
    fun `rejects a document without format and with an unknown extension with 422`() {
        mvc
            .perform(instancePost(sideInstance(document().copy(fileName = "dokument.ukjent", format = ""))))
            .andExpect(status().isUnprocessableContent)
            .andExpect(jsonPath("$.message").value(UNKNOWN_EXTENSION_ERROR))

        verifyNoInteractions(fileClient)
        verify(instanceErrorEventProducerService).publishInstanceRejectedErrorEvent(any(), any())
    }

    @Test
    fun `rejects a document that is not Base64 with 422 before uploading it`() {
        mvc
            .perform(instancePost(sideInstance(document().copy(fileBase64 = "ikke base64!"))))
            .andExpect(status().isUnprocessableContent)
            .andExpect(jsonPath("$.message").value(BASE64_ERROR))

        verifyNoInteractions(fileClient)
        verify(instanceErrorEventProducerService).publishInstanceValidationErrorEvent(any(), any())
    }

    @Test
    fun `accepts Base64 with line breaks, like file-service`() {
        val content = "Zm9v\r\nYmFy"
        whenever(fileClient.postFile(any<File>())).thenReturn(UUID.randomUUID())

        mvc.perform(instancePost(sideInstance(document().copy(fileBase64 = content)))).andExpect(status().isAccepted)

        verify(fileClient).postFile(argThat<File> { base64Contents == content })
    }

    @Test
    fun `returns the archive case id`() {
        expectCaseStatus().andRespond(withSuccess("2026/456", MediaType.TEXT_PLAIN))

        mvc
            .perform(get("$INSTANCES/123456789/status"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.archiveCaseId").value("2026/456"))

        history.verify()
    }

    @ParameterizedTest
    @CsvSource("404, 404", "503, 502", "500, 502")
    fun `tells a missing case from a history-service failure`(
        historyStatus: Int,
        gatewayStatus: Int,
    ) {
        expectCaseStatus().andRespond(withStatus(HttpStatus.valueOf(historyStatus)))

        mvc.perform(get("$INSTANCES/123456789/status")).andExpect(status().`is`(gatewayStatus))

        history.verify()
    }

    private fun expectCaseStatus() =
        history.expect(
            requestTo(
                "http://history/api/intern-klient/archive-instance-id" +
                    "?sourceApplicationId=${SourceApplication.SIDE.id}&sourceApplicationInstanceId=123456789",
            ),
        )

    private fun document() =
        SideDocument(
            fileName = "dokumentasjon.pdf",
            fileBase64 = "Zm9v",
            title = "Elevdokumentasjon",
            format = "application/pdf",
        )

    private fun sideInstance(document: SideDocument) =
        SideInstance(
            instanceId = "123456789",
            id = 1,
            studentNumber = "123456789",
            nationalId = "12345678901",
            feideId = "elev.normann",
            name = "Elev Normann",
            manuallyCreated = false,
            lastUpdated = "2025-09-26T11:02:24.063Z",
            document = document,
            documentType = "SIDE-ELEV-DOKUMENTASJON",
        )

    private fun instancePost(instance: SideInstance) =
        post(INSTANCES).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(instance))

    private companion object {
        const val INSTANCES = "/api/side/instances"
        const val BASE64_ERROR = "Validation error: 'document.fileBase64 Invalid Base64-encoded string'"
        const val UNKNOWN_EXTENSION_ERROR =
            "No media type for file name 'dokument.ukjent'. Set 'format' to the file's media type."
    }
}
