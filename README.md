# hamXlate
A tool for translating Amateur Radio handset exports. For example, from a specific AnyTone model to a specific Baofeng model.

## Run

Requires Java 21 (the Gradle wrapper is included). This is a multi-module Gradle
build:

| Module | Purpose |
| --- | --- |
| `HamXlateService` | Spring Boot web service that translates CSV files |
| `HamXlateUI` | React + TypeScript front end (see `HamXlateUI/README.md`) |

```sh
./gradlew :HamXlateService:bootRun
```

The service makes no assumptions about the uploaded CSV's column names or order.
The UI supplies the file (and its file name) plus the desired output layout.

1. `POST /api/headers` (multipart `file`) returns the file's header names, in file
   order, as a JSON array, so the UI can offer a column mapping.
2. `POST /api/translations` (multipart `file`, optional `columns`) returns the
   rebuilt CSV. `columns` is a JSON array describing each output column in order:
   `output` is the header to write and `input` is the uploaded column that fills it
   (defaults to `output`). Without `columns` the file is returned unchanged.

```sh
curl -f -o channels-translated.csv -X POST http://localhost:8080/api/translations \
  -F 'file=@channels.csv' \
  -F 'columns=[{"output":"Name","input":"Channel Name"},{"output":"Frequency","input":"Freq"}]'
```

The response is named after the upload (`channels.csv` becomes
`channels-translated.csv`) in the `Content-Disposition` header.

### Separate UI (React / Angular)

The UI lives in another project and calls this API directly. Browser (CORS) access
is allowed for `http://localhost:3000` (React) and `http://localhost:4200` (Angular)
by default; override with a comma-separated list, e.g.
`hamxlate.cors.allowed-origins=https://ui.example.com` (or the
`HAMXLATE_CORS_ALLOWED_ORIGINS` environment variable). Upload with `FormData`
(`file`, `columns`) and read the response as a `Blob`; `Content-Disposition` is
exposed to the browser. Alternatively, proxy `/api` in the UI's dev server.

### Input rules

Files must be UTF-8 (an optional BOM is accepted), at most 10 MB, and use
comma-separated CSV with standard double-quote escaping; the first row is the header.
Header-only files are supported. Header matching is case-sensitive. Values are
copied as-is; the application does not validate radio-specific values. HTTP 400 is
returned for an empty or malformed file, rows with the wrong number of columns, an
invalid `columns` value, an `input` column that doesn't exist, or one that appears
more than once in the header. Treat downloaded CSV as untrusted when opening it in
spreadsheet software: cells beginning with formula characters may be interpreted as
formulas.

Run unit tests with `./gradlew test`, integration tests (`*IntegrationTest`) with
`./gradlew integrationTest`, or both with `./gradlew check`.
