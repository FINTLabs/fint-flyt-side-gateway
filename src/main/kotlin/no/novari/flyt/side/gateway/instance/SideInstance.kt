package no.novari.flyt.side.gateway.instance

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import no.novari.flyt.gateway.instance.validation.constraints.ValidBase64

@Schema(description = "SiDE student record with one document that is mapped to a Flyt instance.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class SideInstance(
    @field:Schema(
        description = "SiDE instance id. Used as source application instance id in Flyt.",
        example = "12345678",
    )
    @JsonProperty("instans_id")
    val instanceId: String,
    @field:Schema(description = "Student record id in SiDE.", example = "1001")
    @JsonProperty("id")
    val id: Long,
    @field:Schema(description = "Student number.", example = "12345678")
    @JsonProperty("elevnummer")
    val studentNumber: String,
    @field:Schema(description = "National identity number (fødselsnummer).")
    @JsonProperty("fodselsnummer")
    val nationalId: String,
    @field:Schema(description = "Feide id.", example = "elev.normann")
    @JsonProperty("feideId")
    val feideId: String,
    @field:Schema(description = "Student name.", example = "Elev Normann")
    @JsonProperty("navn")
    val name: String,
    @field:Schema(description = "Whether the student record was created manually.", example = "false")
    @JsonProperty("manueltOpprettet")
    val manuallyCreated: Boolean,
    @field:Schema(description = "When the student record was last updated.", example = "2025-09-26T11:02:24.063Z")
    @JsonProperty("sistOppdatert")
    val lastUpdated: String,
    @field:Schema(description = "Notes.", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @JsonProperty("notater")
    val notes: List<Note> = emptyList(),
    @field:Schema(description = "Important information.", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @JsonProperty("viktigInformasjon")
    val importantInformation: List<ImportantInformation> = emptyList(),
    @field:Schema(description = "Markers.", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @JsonProperty("markeringer")
    val markers: List<Marker> = emptyList(),
    @field:Schema(
        description = "Log of who visited the student record.",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
    )
    @JsonProperty("besokLogg")
    val visitLog: List<VisitLogEntry> = emptyList(),
    @field:Schema(description = "The document to archive.")
    @field:Valid
    @JsonProperty("dokument")
    val document: SideDocument,
    @field:Schema(description = "Document type.", example = "SIDE-ELEV-DOKUMENTASJON")
    @JsonProperty("dokumenttype")
    val documentType: String,
)

@Schema(description = "Document with Base64 content.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class SideDocument(
    @field:Schema(description = "File name.", example = "SiDE-Elev-Normann-dokumentasjon.pdf")
    @JsonProperty("filnavn")
    val fileName: String,
    @field:Schema(description = "File content, Base64-encoded.", example = "Zm9v")
    @field:ValidBase64
    @JsonProperty("fil")
    val fileBase64: String,
    @field:Schema(description = "Document title.", example = "SiDE elevdokumentasjon for Elev Normann")
    @JsonProperty("tittel")
    val title: String,
    @field:Schema(
        description = "Media type of the file. If empty, it is taken from the file name's extension.",
        example = "application/pdf",
    )
    @JsonProperty("format")
    val format: String,
)

@Schema(description = "Note on the student.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class Note(
    @field:Schema(description = "Note id.", example = "2001")
    @JsonProperty("id")
    val id: Long,
    @field:Schema(description = "When the note was created.", example = "2025-08-06T21:35:37.000Z")
    @JsonProperty("dato")
    val date: String,
    @field:Schema(description = "Due date.")
    @JsonProperty("frist")
    val dueDate: String? = null,
    @field:Schema(description = "Title.", example = "test")
    @JsonProperty("tittel")
    val title: String,
    @field:Schema(description = "Note type.", example = "elev-notat")
    @JsonProperty("type")
    val type: String,
    @field:Schema(
        description = "Roles that can see the note.",
        example = "[\"elevtjenesten\",\"kontaktlarer\"]",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
    )
    @JsonProperty("roller")
    val roles: List<String> = emptyList(),
    @field:Schema(description = "Update frequency.")
    @JsonProperty("oppdateringsfrekvens")
    val updateFrequency: String? = null,
    @field:Schema(description = "Note content.", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @JsonProperty("innhold")
    val content: List<NoteContent> = emptyList(),
    @field:Schema(description = "When the note was deleted.")
    @JsonProperty("slettetDato")
    val deletedDate: String? = null,
    @field:Schema(description = "When the note was last edited.", example = "2025-08-07T10:00:00.000Z")
    @JsonProperty("redigertDato")
    val editedDate: String? = null,
    @field:Schema(description = "Updates to the note.", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @JsonProperty("oppdateringer")
    val updates: List<NoteUpdate> = emptyList(),
    @field:Schema(description = "Users responsible for the note.", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @JsonProperty("ansvarlige")
    val responsible: List<UserSummary> = emptyList(),
    @field:Schema(description = "Who last edited the note.")
    @JsonProperty("redigertAv")
    val editedBy: UserSummary? = null,
    @field:Schema(description = "Who created the note.")
    @JsonProperty("opprettetAv")
    val createdBy: UserSummary,
    @field:Schema(description = "When the note was closed.")
    @JsonProperty("avsluttet")
    val closed: String? = null,
)

@Schema(description = "Field in a note.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class NoteContent(
    @field:Schema(description = "Field label.", example = "beskrivelse")
    @JsonProperty("verdi")
    val label: String,
    @field:Schema(description = "Field text.", example = "test")
    @JsonProperty("innhold")
    val text: String,
)

@Schema(description = "Update to a note.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class NoteUpdate(
    @field:Schema(description = "When the update was made.", example = "2025-08-07T10:00:00.000Z")
    @JsonProperty("dato")
    val date: String? = null,
    @field:Schema(description = "Update text.", example = "oppdatert")
    @JsonProperty("innhold")
    val content: String? = null,
    @field:Schema(description = "Who made the update.")
    @JsonProperty("oppdatertAv")
    val updatedBy: UserSummary? = null,
)

@Schema(description = "Important information about the student.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class ImportantInformation(
    @field:Schema(description = "Information text.", example = "test")
    @JsonProperty("informasjon")
    val information: String,
    @field:Schema(description = "When the information was last updated.", example = "2025-08-06T21:35:49.000Z")
    @JsonProperty("sistOppdatert")
    val lastUpdated: String,
    @field:Schema(description = "When the information was deleted.")
    @JsonProperty("slettetDato")
    val deletedDate: String? = null,
    @field:Schema(description = "Who last updated the information.")
    @JsonProperty("sistOppdatertAv")
    val lastUpdatedBy: UserSummary,
)

@Schema(description = "Marker on the student, such as boarding school.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class Marker(
    @field:Schema(description = "Marker id.", example = "3001")
    @JsonProperty("id")
    val id: Long,
    @field:Schema(description = "Marker value.", example = "internat")
    @JsonProperty("verdi")
    val value: String,
    @field:Schema(description = "When the marker was set.", example = "2025-08-06T00:38:13.000Z")
    @JsonProperty("dato")
    val date: String,
    @field:Schema(description = "When the marker was deleted.")
    @JsonProperty("slettetDato")
    val deletedDate: String? = null,
    @field:Schema(description = "Who set the marker.")
    @JsonProperty("opprettetAv")
    val createdBy: UserSummary,
    @field:Schema(description = "Who deleted the marker.")
    @JsonProperty("slettetAv")
    val deletedBy: UserSummary? = null,
)

@Schema(description = "Visit to the student record.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class VisitLogEntry(
    @field:Schema(description = "Log entry id.", example = "4001")
    @JsonProperty("id")
    val id: Long,
    @field:Schema(description = "When the visit happened.", example = "2025-08-06T00:41:43.000Z")
    @JsonProperty("dato")
    val date: String,
    @field:Schema(
        description = "Access roles of the visitor.",
        example = "[\"larer\",\"administrator\"]",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
    )
    @JsonProperty("tilganger")
    val accesses: List<String> = emptyList(),
    @field:Schema(description = "Who visited.")
    @JsonProperty("bruker")
    val user: UserSummary,
)

@Schema(description = "SiDE user.")
@JsonIgnoreProperties(ignoreUnknown = true)
data class UserSummary(
    @field:Schema(description = "Username.", example = "ola.larer")
    @JsonProperty("brukernavn")
    val username: String? = null,
    @field:Schema(description = "Name.", example = "Ola Lærer")
    @JsonProperty("navn")
    val name: String? = null,
)
