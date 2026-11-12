# Innholdsoversikt

# Tjenestekall avhengigheter
```
Tjenestekall fra skattogtrekk-web

Tjeneste              | Kall                           | Formål
----------------------|--------------------------------|-------------------------------------
SkattOgTrekkServiceEJB | K231M760                      | Søke skatte- og trekkvedtak
SkattOgTrekkServiceEJB | K231M770                      | Hente trekkdetaljer fra UR
SkattOgTrekkServiceEJB | HENTVEDTAK                    | Hente vedtak og historikk
SkattOgTrekkServiceEJB | OPPDATERVEDTAK                | Opprette/oppdatere vedtak og maksbeløp
SkattOgTrekkServiceEJB | HENTMAKSBELOP                 | Hente maksbeløp
Direkte CICS           | K231M792                      | Behandle negative trekk
Direkte CICS           | K231M810                      | Søke/hente forpliktelser
Direkte CICS           | K231M870                      | Søke/hente effektuerte trekk
Direkte CICS           | K231M841Inn                   | Kvittere trekkhendelser
Skatteopplysning v1.10 | hentSkatteopplysning          | Hente skatteopplysninger/historikk
Skatteopplysning v1.10 | lagreSkatteopplysning         | Lagre skatteopplysninger
Skatteopplysning v2.00 | hentSkattevedtak              | Hente gjeldende skattevedtak
Skatteopplysning v2.00 | hentHistoriskeSkattevedtak    | Hente historiske skattevedtak
Skatteopplysning v2.00 | oppdatereSkattetrekkvedtak    | Oppdatere vedtak og skattekort
Skatteopplysning v2.00 | lagreEtterbetalingTidligereAar| Lagre skatt for tidligere års etterbet.
Skatteopplysning v2.00 | omregnSkatt                   | Starte omregning av skatt
PDL                    | hentPerson                    | Hente navn/adresser/adressebeskyttelse
PDL                    | hentPersonBolk                | Kontrollere adressebeskyttelse i bolk
NOM/skjerming          | skjermet                      | Kontrollere skjerming av én person
NOM/skjerming          | skjermetBulk                  | Kontrollere skjerming i bolk
Azure AD               | client_credentials            | Hente token til PDL og NOM
TSS                    | B910                          | Hente/søke samhandlere med ID
TSS                    | B985                          | Søke samhandlere etter navn
TSS                    | B986                          | Søke samhandlere etter gironummer
TSS                    | B990                          | Hente kodeverk
Enhetsregisteret       | SR01                          | Hente organisasjonsnavn
Elektronisk mottak     | sendMessage → jms/innrappTrekk| Sende XML på nytt ved manuell oppfølging
SessionHolderEJB       | getSessionTable               | Hente sesjonsdata ved innlogging
SessionHolderEJB       | removeUserContainer           | Hente brukerdata ved innlogging
Oppdrag DB2            | JDBC/Hibernate → jdbc/Oppdrag | Lese/oppdatere trekkdata og kodeverk

Omfatter direkte kall og kall gjennom fellesmodulene.
Basert på kildekoden, ikke observerte produksjonskall.
```

## SOAP-klienter i proxyen

`soap/SkatteopplysningV110ClientService` og `soap/SkatteopplysningV200ClientService`
dekker de sju SOAP-operasjonene i listen over:

| Klient | Operasjoner |
|--------|-------------|
| Skatteopplysning v1.10 | `hentSkatteopplysning`, `lagreSkatteopplysning` |
| Skatteopplysning v2.00 | `hentSkattevedtak`, `hentHistoriskeSkattevedtak`, `oppdatereSkattetrekkvedtak`, `lagreEtterbetalingTidligereAar`, `omregnSkatt` |

Klientene er utgående integrasjoner, ikke REST-endepunkter. De kan opprettes med
standardkonstruktøren etter at `PropertiesConfig` er lastet, eller injiseres med
SOAP-porter i tester. Metodene er `suspend` og kjører blokkerende SOAP-kall på
`Dispatchers.IO`. Faglige returmeldinger og SOAP-feil videreformidles uendret;
klientene foretar ikke automatiske applikasjonsretries av oppdateringer.

### Kontrakter og klientoppsett

WSDL-ene i `src/main/resources/wsdl/` er hentet fra `nav-oppdrag`:

- v1.10: `nav-oppdrag-cics-ws/src/main/resources/wsdl/Skatteopplysningv110.wsdl`
- v2.00: `nav-oppdrag-skattogtrekk-web/src/main/resources/eskattekort/Skatteopplysningv200.wsdl`

Gradle genererer Jakarta JAX-WS/JAXB-typer under `build/generated/sources/soap/`
før kompilering. Kontraktene bruker SOAP 1.1 RPC/literal, inkludert det eksisterende
avviket der operasjonen `oppdatereSkattetrekkvedtak` har SOAPAction
`oppdaterSkattetrekkvedtak`.

Apache CXF og `callId`-headeren følger mønsteret fra `sokos-trekk`.
STS/SAML og WS-Addressing er ikke aktivert: Skatteopplysning-portene i
`nav-oppdrag` bruker ikke dette, og WSDL-ene krever det ikke. SOAP-bodyer logges
ikke, og TLS-sertifikatvalidering er ikke deaktivert.

### Konfigurasjon

| Miljøvariabel | Bruk |
|--------------|------|
| `SKATTEOPPLYSNING_V110_HENT_ENDPOINT_URL` | Endepunkt for henting i v1.10 |
| `SKATTEOPPLYSNING_V110_LAGRE_ENDPOINT_URL` | Endepunkt for lagring i v1.10 |
| `SKATTEOPPLYSNING_V200_ENDPOINT_URL` | Felles endepunkt for de fem operasjonene i v2.00 |
| `SOAP_CONNECTION_TIMEOUT_MS` | Tilkoblingstimeout, standard 10000 ms |
| `SOAP_RECEIVE_TIMEOUT_MS` | Svartimeout, standard 60000 ms |

Endepunktene må konfigureres før klientene opprettes. Miljøspesifikke adresser og
tilhørende utgående Nais-tilgang må avklares før integrasjon mot dev/prod.
SOAP-delen omfatter ikke de øvrige integrasjonene i listen. Oppdrag CICS er
beskrevet nedenfor.

## CICS-klienter i proxyen

`cics/SkattOgTrekkCicsClientService` dekker de ni Oppdrag-operasjonene som
skattogtrekk-web kaller direkte eller gjennom `SkattOgTrekkServiceEJB`.
EJB/JNDI-laget er erstattet med utgående Kotlin-klienter; det er ikke opprettet
REST-endepunkter eller en erstatning for `SessionHolderEJB`.

| Tidligere operasjon | Klientmetode | Request → response |
|--------------------|--------------|--------------------|
| K231M760 | `sokSkattOgTrekk` | 760 → 761 |
| K231M770 | `hentTrekkdetaljer` | 770 → 771 |
| HENTVEDTAK | `hentVedtak` | 780 → 781 |
| OPPDATERVEDTAK | `oppdaterVedtak` | 782 → 783 |
| HENTMAKSBELOP | `hentMaksbelop` | 785 → 786 |
| K231M792 | `behandleNegativeTrekk` | 792 → 793 |
| K231M810 | `hentForpliktelser` | 810 → 811 |
| K231M870 | `hentEffektuerteTrekk` | 870 → 871 |
| K231M841Inn | `kvitterTrekkhendelse` | 841Inn → 841 |

TSS (`B910`, `B985`, `B986`, `B990`) er uttrykkelig utelatt. `SR01` er også
utelatt: `SearchEnhetTask`/`BaseTask` i nav-oppdrag kaller Enhetsregisteret med
MQ request/reply mot `ER_FORBINDELSE`, ikke CICS. Øvrige REST-, MQ- og
databaseintegrasjoner er ikke migrert her.

### Transport og meldingskontrakter

Transporten følger `sokos-oppdrag-proxy`: Jakarta CCI/ECI gjennom IBM CICS TG,
dispatcher `K231CCTG`, tjeneste `K231BWEB` og tegnsett `Cp277`.
Begge de gamle kallveiene bruker denne tjenesten; se `SkattOgTrekkEJB.xml`
og `WebContent/WEB-INF/skattogtrekk-servlet.xml` i nav-oppdrag.

`CicsTransController` legger til en dispatcher-header på 298 tegn.
Forespørsler under 10 000 byte sendes inline. Fra og med 10 000 byte sendes
innholdet som en MQ TextMessage, mens CTG mottar headeren med MQMD-message-ID.
Svar kan også hentes fra MQ, uavhengig av størrelsen på forespørselen.
MQ-mottak bruker en validert `JMSMessageID`-selektor og en endelig timeout.
CTG- og JMS-ressurser lukkes også ved feil. Det foretas ingen
applikasjonsretries; en transportfeil ved oppdatering kan bety at resultatet er
ukjent, og må ikke automatisk føre til at oppdateringen sendes på nytt.

De statiske modellene i `cics/model/OppdragMessages.kt` bygger på
frmapper-kontraktene i nav-oppdrag:

- `nav-oppdrag-common-java/src/main/resources/no/nav/oppdrag/skattogtrekk/resources/K231M*.xml`
  for 760–786.
- `nav-oppdrag-common-java/src/main/resources/no/nav/oppdrag/trekk/resources/K231M*.xml`
  for 792/793, 810/811, 870/871 og 841Inn/841.

Mapperen bruker annoterte fastlengdefelt etter samme prinsipp som i
sokos-oppdrag-proxy, uten Spring. Den håndterer datofelt, beløp som
`BigDecimal` med to desimaler, telte søkeresultater og nestede
710/720/725/730/740-poster. Oppdateringer støtter også 715-posten for omregning
og avsluttende 999; 783-svaret har sitt eget 10-tegns vedtaks-ID-felt før
vedtakspostene. For lange felt, ukjente poster, trunkerte svar og beløp som
krever avrunding avvises fremfor å endre eller miste data.

Klientmetodene er `suspend` og kjører blokkerende CTG/MQ-kall på
`Dispatchers.IO`. Forespørselen må inneholde `header.brukerid`. Manglende
aksjonskode/kilde fylles med `TREKK`/`INFO`, manglende dato/tid fylles ved
kallet, og meldingslengden beregnes. De øvrige søke- og oppdateringsfeltene
leveres av kalleren. Nye trekkvedtak (`NY`) krever minst ett fagområde,
unntatt trekktype `FRIS`, som i det gamle EJB-laget.

Returmeldinger med alvorlighetsgrad `00` eller `04` beholdes i svaret.
`B760008W` tillates også, og pagingfeltene returneres uten automatiske
oppfølgingskall. Andre faglige feil kastes som `CicsBusinessException` med
den opprinnelige `tilbakemelding`, også når baksystemet bare returnerer
header og feilmelding. Meldingsinnhold, bruker-ID-er og faglige
feilbeskrivelser logges ikke av klientene.

### CICS/MQ-konfigurasjon

Konfigurasjon lastes gjennom `PropertiesConfig.cicsProperties` og
`PropertiesConfig.mqProperties`. Standardkonstruktøren oppretter transportene
etter at `PropertiesConfig` er lastet. Tester kan injisere
`CicsTransController`, `CicsGateway` og `LargeMessageGateway`.

| Miljøvariabel | Bruk |
|--------------|------|
| `CICS_SERVER_NAME` | CICS-server/region i CTG |
| `CICS_CONNECTION_URL` | CTG-tilkoblingsadresse |
| `CICS_PORT` | CTG-port, standard 2006 |
| `CICS_TIMEOUT_SECONDS` | ECI execution timeout, standard 60 sekunder |
| `MQ_HOST` | MQ-vert |
| `MQ_PORT` | MQ-port, standard 1414 |
| `MQ_QUEUE_MANAGER` | Queue manager klienten kobler til |
| `MQ_CHANNEL` | Klientkanal |
| `MQ_USERNAME`, `MQ_PASSWORD` | MQ-legitimasjon fra secrets |
| `MQ_REQUEST_QUEUE`, `MQ_REPLY_QUEUE` | Køer for store forespørsler og svar |
| `MQ_REQUEST_QUEUE_MANAGER`, `MQ_REPLY_QUEUE_MANAGER` | Queue managers i dispatcher-headeren |
| `MQ_RECEIVE_TIMEOUT_MS` | Ventetid på MQ-svar, standard 60000 ms |
| `MQ_TIME_TO_LIVE_MS` | Levetid for MQ-forespørselen, standard 60000 ms |

MQ-rutingen må konfigureres også for små forespørsler, siden svaret kan
komme på MQ. Adresser, køer, legitimasjon og utgående Nais-tilgang til CTG/MQ
må avklares før integrasjon mot dev/prod. Ingen reelle baksystemer brukes i
enhetstestene.

### IBM-avhengigheter ved bygg

Som sokos-oppdrag-proxy bruker klienten IBM CICS TG SDK 9.3.0:
`com.ibm.cics:ccf2` og `cicseci` med classifier `jakarta`, samt `ctgclient`
og `ctgserver`. Gradle søker i lokalt Maven-repository for disse SDK-jarene,
deretter i GitHub Packages for `navikt/sokos-oppdrag-proxy`.
IBM-jarene distribueres ikke i dette repositoryet.

Bygg uten lokalt installert SDK krever `GITHUB_TOKEN` eller `GH_TOKEN` med
lesetilgang til pakkene. I CI må gjenbrukbare byggearbeidsflyter få tokenet
som miljøvariabel og ha `packages: read`, og dette repositoryet må være
gitt tilgang til de aktuelle pakkene. De eksisterende arbeidsflytene setter
ikke opp denne nye pakketilgangen; den må avklares før CI kan hente SDK-et.
IBM MQ Jakarta-klienten hentes fra Maven Central.