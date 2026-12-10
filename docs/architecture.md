# Architecture

The SiDE gateway receives instances from SiDE and hands them to FINT Flyt through
[flyt-gateway-starter](https://github.com/FINTLabs/fint-flyt-gateway-starter), which does the processing; see its
[architecture](https://github.com/FINTLabs/fint-flyt-gateway-starter/blob/main/docs/architecture.md). Blue is the
gateway, turquoise is other systems.

## C4 level 1: System context

```mermaid
C4Context
    title SiDE gateway

    System_Ext(source, "SiDE", "Sends instances.")
    System_Ext(nam, "NAM", "OAuth2 tokens.")
    System(gateway, "fint-flyt-side-gateway", "Maps SiDE instances to Flyt.")
    System_Ext(kafka, "Kafka", "Instance and error events.")
    System_Ext(flyt, "FLYT services", "intgr-conf, file-service, history-service.")

    Rel(source, nam, "Fetches token")
    Rel(source, gateway, "HTTP")
    Rel(gateway, nam, "Validates, fetches token")
    Rel(gateway, kafka, "Publishes")
    Rel(gateway, flyt, "HTTP")

    UpdateRelStyle(source, nam, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="-35", $offsetY="-30")
    UpdateRelStyle(source, gateway, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="10")
    UpdateRelStyle(gateway, nam, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="20")
    UpdateRelStyle(gateway, kafka, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="-35", $offsetY="-30")
    UpdateRelStyle(gateway, flyt, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="10")
    UpdateElementStyle(gateway, $bgColor="#93C5FD", $fontColor="#1F2937", $borderColor="#3B82F6")
    UpdateElementStyle(source, $bgColor="#A5F3FC", $fontColor="#1F2937", $borderColor="#06B6D4")
    UpdateElementStyle(nam, $bgColor="#A5F3FC", $fontColor="#1F2937", $borderColor="#06B6D4")
    UpdateElementStyle(kafka, $bgColor="#A5F3FC", $fontColor="#1F2937", $borderColor="#06B6D4")
    UpdateElementStyle(flyt, $bgColor="#A5F3FC", $fontColor="#1F2937", $borderColor="#06B6D4")
    UpdateLayoutConfig($c4ShapeInRow="2", $c4BoundaryInRow="1")
```

- **Security:** flyt-security-starter only lets SiDE's NAM client reach `/api/side/**` (`novari.flyt.security.external`,
  source application `SIDE`). The client ID comes from the secret `fint-flyt-side-oauth2-client`, which
  authorization-service owns. Internal calls use NAM client credentials.

## C4 level 3: Components

```mermaid
C4Component
    title Components of the SiDE gateway

    Component_Ext(source, "SiDE", "HTTP client", "Instances and status.")
    Component(controller, "SideController", "Spring MVC", "POST instance, GET status.")
    Component(status, "CaseStatusService", "Kotlin", "Archive case ID of an instance.")
    Component_Ext(processors, "InstanceProcessor", "flyt-gateway-starter", "Created in SideProcessorConfiguration. Validates, checks, publishes.")
    Component_Ext(services, "Kafka and services", "flyt-gateway-starter", "Events, files, history.")
    Component(mappers, "SideMappingService", "Kotlin", "SiDE model to InstanceObject.")

    Rel(source, controller, "Posts")
    Rel(controller, processors, "Delegates")
    Rel(processors, mappers, "Maps")
    Rel(controller, status, "Status")
    Rel(processors, services, "Publishes")
    Rel(status, services, "Looks up")

    UpdateRelStyle(source, controller, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="-35", $offsetY="-30")
    UpdateRelStyle(controller, processors, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="10")
    UpdateRelStyle(processors, mappers, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="20")
    UpdateRelStyle(controller, status, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="-35", $offsetY="-30")
    UpdateRelStyle(processors, services, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="10")
    UpdateRelStyle(status, services, $textColor="#3B82F6", $lineColor="#3B82F6", $offsetX="20")
    UpdateElementStyle(controller, $bgColor="#93C5FD", $fontColor="#1F2937", $borderColor="#3B82F6")
    UpdateElementStyle(mappers, $bgColor="#93C5FD", $fontColor="#1F2937", $borderColor="#3B82F6")
    UpdateElementStyle(status, $bgColor="#93C5FD", $fontColor="#1F2937", $borderColor="#3B82F6")
    UpdateElementStyle(source, $bgColor="#A5F3FC", $fontColor="#1F2937", $borderColor="#06B6D4")
    UpdateElementStyle(processors, $bgColor="#A5F3FC", $fontColor="#1F2937", $borderColor="#06B6D4")
    UpdateElementStyle(services, $bgColor="#A5F3FC", $fontColor="#1F2937", $borderColor="#06B6D4")
    UpdateLayoutConfig($c4ShapeInRow="2", $c4BoundaryInRow="1")
```

- **SideController:** `POST /api/side/instances` takes a SiDE instance as JSON; `GET .../{sourceApplicationInstanceId}/status`
  returns the archive case ID.
- **SideProcessorConfiguration:** creates the `InstanceProcessor` with `InstanceProcessorFactoryService`, the integration ID
  `side` and `instanceId` from the payload.
- **SideMappingService:** maps the instance and stores the main document through the `persistFile` callback. The lists
  (notes, markers, visit log) are written as JSON strings in declaration order, as before Jackson 3.
- **CaseStatusService:** looks up the archive case ID in history-service through the starter's `HistoryClient`.
- **Swagger UI:** `/api/side/instances/swagger-ui`, public through the exact routes in `novari.flyt.security.public-paths`.
