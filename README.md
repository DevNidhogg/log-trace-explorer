# Trace · Log Investigation Desk

Trace collects application logs from multiple local files and helps a developer reconstruct an individual request. It addresses a common debugging problem: a failing operation produces messages in several services, but the relevant events are buried among unrelated requests.

![Trace with a sample application log](docs/media/screenshot.png)

## Run

Use Java 17 or newer. Open `run.bat` on Windows or execute `sh run.sh` on Linux/macOS. A compiled JAR is included. Rebuild with `build.bat` or `sh build.sh` using a JDK. No observability server or third-party library is required.

Add a UTF-8 log file using the open button or drag and drop. Add another file to extend the investigation. Filter by severity, message substring or an exact trace/request/correlation identifier. Select a matching event to see the original line and its source path. The follow action applies the selected event's identifier across all loaded sources. Export produces a new text file with source and line numbers.

## Event model

Each event records its source file, one-based line number, timestamp string, inferred severity, correlation identifier and original message. The original line is retained even when no structured fields can be extracted.

The parser recognizes ISO-like timestamps at the beginning of lines, standard severity tokens, and identifiers written as `traceId`, `trace_id`, `requestId`, `request_id`, `correlationId` and similar forms. It recognizes simple quoted JSON-style key/value fields through patterns; it is not a general JSON parser.

```java
record Event(String source, int line, String time,
             String level, String trace, String message) {}
```

Source identities use normalized absolute paths. Importing a nonempty file with the same identity replaces its previous events. Other files remain loaded. Correlation is exact string equality rather than a model-generated guess. Source order is retained, and the table can be sorted by timestamp when inputs share a compatible timestamp representation.

## Investigation example

Load `examples/service.log.txt`. Select the ERROR event at line 6 and follow its trace. The request `ab12` contains five events: request arrival, database lookup, pool saturation, query timeout and a 503 response. This sequence is a synthetic example provided for reproduction, not telemetry from a deployed system. A second input with matching request IDs will be included in the same filtered view.

The severity chart represents all loaded events. The row count distinguishes filtered events from total events. Unknown formats are preserved with an `OTHER` severity where no recognized token is found.

## Code organization

| File | Responsibility |
|:---|:---|
| `Engine.java` | Regular expression extraction, event model, merging, filters and counts |
| `Main.java` | Investigation workflow, event grid, inspector, severity visualization and export |
| `Ui.java` | Desktop controls and background file reading |
| `examples/service.log.txt` | Reproducible request failure example |

Parsing traverses the input lines and applies precompiled patterns. Filtering performs a linear scan over the loaded events; each message substring check depends on message length. The merge operation is linear in the combined event count. The app deliberately avoids a database, allowing a portable, small installation.

## Boundaries

Inputs are limited to 40 MB per file and 250,000 lines across sources. Stack trace continuation lines are retained separately, not reconstructed into multline exceptions. Timestamp strings are not normalized across time zones. Identifiers must actually match; unrelated services with different IDs cannot be correlated automatically. Severity extraction is heuristic. No live tailing, network log collection or OpenTelemetry ingestion is implemented. Logs may contain credentials or personal data; the app never sends them to a remote service, but exported reports may still contain sensitive contents.
