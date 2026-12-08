# HamXlateUI

React + TypeScript (Vite) front end for `HamXlateService`. The user picks a CSV file;
the UI asks the service for its headers (`POST /api/headers`), lets the user arrange
the output columns, sends the file to `POST /api/translations`, and downloads the
translated CSV using the file name the service returns.

## Run

Via Gradle (`./gradlew build` from the repo root) a pinned Node is downloaded automatically.
To run npm directly you need Node 20.19+ (or 22.12+). Start the service first (`./gradlew :HamXlateService:bootRun`
from the repo root), then:

```sh
npm install
npm run dev     # http://localhost:3000, proxies /api to http://localhost:8080
npm test        # unit tests
npm run build   # type-check and production build into dist/
```

Configuration (optional):

- `HAMXLATE_SERVICE_URL`: service URL the dev server proxies `/api` to.
- `VITE_API_BASE`: call the service directly from the browser instead of proxying
  (the service must allow the UI's origin via `hamxlate.cors.allowed-origins`).
