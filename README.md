# Statistics-UI

Compose Multiplatform frontend (desktop JVM, web) of the universal statistics platform. Backend and the platform
spec live in the `StatisticsService` repo (specs 004 and 006).

How it fits with statistics-service, NATS, Postgres and the homelab (diagrams):
[homelab-infra `docs/architecture.md`](https://github.com/jagieloadrian/homelab-infra/blob/main/docs/architecture.md).
How data gets into the dashboards:
[statistics-service README](https://github.com/jagieloadrian/statistics-service#how-data-gets-in).

## Backend URL

The app calls `http://127.0.0.1:8080/api/v3`. Another backend is a build-time setting, e.g.
`./gradlew :composeApp:wasmJsBrowserDistribution -PbackendUrl=https://stats.example.com`; an empty value
(`-PbackendUrl=`) makes the web build call the origin it was loaded from (see Deployment).

## Run locally

Backend first, with its local profile (a fixed local admin, no sign-in, CORS for this dev server), in `StatisticsService`:

```shell
docker compose -f .devops/postgres-compose/compose.yaml up -d
./gradlew runLocal
```

Then the UI; the defaults already point at that backend (`http://127.0.0.1:8080`).

Web: the dev server opens `http://localhost:8081` (`jsBrowserDevelopmentRun` runs the JS build instead of Wasm):

```shell
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

Desktop (JVM window):

```shell
./gradlew :composeApp:run
```

The local profile needs no sign-in: the app opens as user `local`.

Tests: `./gradlew :composeApp:jvmTest` (the common tests run on the JVM). Lint: `./gradlew ktlintCheck`
(ktlint, official style; `./gradlew ktlintFormat` fixes most findings). `./gradlew check` runs both.

## Sign in

People sign in with Authentik (OpenID Connect, authorization code with PKCE). The app reads the issuer and client ID
from the backend (`GET /auth/config`) and sends the access token with every request. Without a provider in that answer
the backend runs its local profile, and the app opens without sign-in.

- web: the page goes to Authentik and comes back to the app's origin. It must be `https://statistics.<domain>/`;
  Authentik refuses other addresses, including `http://statistics.home.arpa/`;
- desktop: the system browser opens Authentik; the app waits on `http://127.0.0.1:<random port>/callback`
  (**Cancel** stops waiting). Close the browser tab when it says so.

Tokens stay in memory only and last 15 minutes. After that, or after a page reload, click **Sign in with Authentik**
again; Authentik usually remembers you. **Sign out** in **Account** also ends the Authentik session.

Accounts, roles and teams are managed in Authentik groups:

| Group | Can |
|-------|-----|
| `statistics-viewer` | open dashboards shared with their teams or with everyone |
| `statistics-editor` | also create dashboards, edit and share their own |
| `statistics-admin` | everything: sources, datasets, export/import, all dashboards |
| `statistics-team-<name>` | gives no role; dashboards with visibility `groups` are shared with these teams |

In **Sources** the channel picks how data arrives: `push` (HTTP, address `/api/v2/ingest/<id>`) or `pubsub`
(the broker the backend runs with). For `pubsub` the editor shows where collectors publish, from the `pubsub` field of
`GET /auth/config`: the Kafka topic with the source id as record key, or the JetStream subject `<prefix>.<id>`, each
with header `Authorization: Bearer <source token>`; without a broker (`BROKER=none`) it says nothing is consumed.
Like the backend, a `pubsub` source needs at least one mapping rule and an `identity` in every rule (redelivered
messages are deduplicated by it).

**Account** sets time zone, units (metric/imperial), theme, colour and home dashboard (opened after sign-in).

## Deployment (homelab)

The web UI ships as `ghcr.io/jagieloadrian/statistics-ui` (`Dockerfile`, nginx-unprivileged with
`.devops/nginx/nginx.conf`) and follows the homelab platform contract. It is stateless, needs no configuration
and no secrets: the image holds only the static files, built with `-PbackendUrl=` so the browser calls the API
on the origin it loaded the UI from.

- **Who calls it:** only the ingress gateway (`home-gateway` in `istio-ingress`, principal
  `cluster.local/ns/istio-ingress/sa/home-gateway-istio`) through the HTTPRoute for `statistics.home.arpa` and `statistics.<domain>`.
- **Whom it calls:** nobody inside the cluster. The browser calls the backend at `https://statistics.<domain>/api/` and Authentik at `https://auth.<domain>`,
  routed by the `statistics-service` HTTPRoute (PathPrefix `/api/`, same host) from the `StatisticsService` repo.
- **Image:** UID/GID 10001, read-only root filesystem (writes only to `/tmp`), plain HTTP on `0.0.0.0:8080`,
  `GET /health/live` and `GET /health/ready`, JSON access log on stdout (`timestamp`, `level`, `message`,
  `logger`, `traceId` from `traceparent`), errors on stderr, graceful stop on SIGQUIT, `.wasm` served as
  `application/wasm`. linux/amd64 and linux/arm64; the Dockerfile has no `RUN`, so buildx needs no emulation.
- **Manifests:** `.devops/helm/release.yaml`, a Flux HelmRelease of the shared homelab-infra chart `charts/app`
  (ServiceAccount, Deployment, Service, HTTPRoute, AuthorizationPolicy, namespace `apps`), is read directly by Flux
  from `main` of this repo (registered in homelab-infra `clusters/home/apps/statistics-ui.yaml`).
- **CI:** `.github/workflows/build.yml` pushes `main-<yyyyMMddHHmmss>-<sha7>` on main and `<semver>` on `v*` tags,
  never `latest`; on main it then commits the new tag to `.devops/helm/release.yaml`, which Flux rolls out.

Local image build:

```shell
./gradlew :composeApp:wasmJsBrowserDistribution -PbackendUrl=
docker buildx build --platform linux/amd64,linux/arm64 -t ghcr.io/jagieloadrian/statistics-ui:<tag> --push .
yq .spec.values .devops/helm/release.yaml | helm template statistics-ui ../homelab-infra/charts/app -f -
```

homelab-infra is private: CI `devops.yml` fetches `charts/app` with a token of the deploy GitHub App (variable
`DEPLOY_APP_CLIENT_ID`, secret `DEPLOY_APP_PRIVATE_KEY`), limited to homelab-infra and Contents: read. The app must be
installed on homelab-infra too (GitHub → Settings → GitHub Apps → the app → Configure → Repository access → add
`homelab-infra`); without it the step fails with `Not Found`.

The redirect URIs are part of the Authentik client `statistics` in homelab-infra (`docs/authentik.md`).

### Definition of Ready

Verified locally (multi-arch push to a local registry, container run with `--read-only --tmpfs /tmp
--user 10001:10001 --cap-drop ALL`; manifests: `helm template` + kubeconform with the CRD catalog in CI `devops.yml`):

- [x] Manifest list has `linux/amd64` and `linux/arm64` (`docker buildx imagetools inspect`)
- [x] Immutable tag `main-<yyyyMMddHHmmss>-<sha7>` or semver, never `latest` (build.yml)
- [x] Starts as UID 10001 with a read-only root filesystem
- [x] `/health/live` and `/health/ready` answer 200 within a second
- [x] `docker stop` (SIGQUIT) exits 0 in under a second
- [x] Memory request = limit 32Mi, measured 7.6 MiB with 8 workers (24%); CPU request only
- [x] No configuration or secrets needed, none in the image
- [x] Service port `http` with `appProtocol: http`, no TLS in the container
- [x] ServiceAccount + AuthorizationPolicy admitting only the ingress gateway
- [x] JSON logs on stdout
- [x] Stateless, so no PVC, node selector or backup
- [ ] `docker manifest inspect ghcr.io/jagieloadrian/statistics-ui:<tag>` after the first push from CI
- [ ] Start time and memory measured on the RPi5 and the Wyse
