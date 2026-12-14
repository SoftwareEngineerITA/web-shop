# webshop

[![CI](https://github.com/SoftwareEngineerITA/web-shop/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/SoftwareEngineerITA/web-shop/actions/workflows/ci.yml)
[![CodeQL](https://github.com/SoftwareEngineerITA/web-shop/actions/workflows/codeql.yml/badge.svg?branch=main)](https://github.com/SoftwareEngineerITA/web-shop/actions/workflows/codeql.yml)

Small Spring Boot service (Java 21, Maven) used to practise CI/CD.

## Requirements
- Java 21 (`java -version` and `javac -version` must both say 21)
- Maven 3.9+ (`mvn -v` must also show Java 21), or simply the included wrapper `./mvnw` (`mvnw.cmd` on Windows), which downloads the pinned Maven version

## Commands
```bash
./mvnw test               # run unit + integration tests
./mvnw verify             # tests + coverage check + build the jar (target/webshop-0.0.1-SNAPSHOT.jar)
./mvnw spring-boot:run    # start the app on http://localhost:8080
```
`verify` writes the JaCoCo report to `target/site/jacoco/index.html` and fails if line coverage drops below 90% or branch coverage below 80%.

## Try it
```bash
curl http://localhost:8080/api/products
curl http://localhost:8080/api/products/1
curl -X POST http://localhost:8080/api/orders/total \
     -H "Content-Type: application/json" -d '{"productIds":[1,3]}'
curl http://localhost:8080/actuator/health
```

## Docker
The image is built from source (multi-stage), runs as an unprivileged user (uid 10001) and needs no pre-built jar. `podman` works the same as `docker`:

```bash
docker build -t webshop:local .
docker run --rm -p 8080:8080 webshop:local
```
A hardened run (read-only filesystem, no capabilities, no privilege escalation), as verified with Podman:

```bash
docker run --rm -p 8080:8080 --read-only --tmpfs /tmp --cap-drop=ALL --security-opt no-new-privileges webshop:local
```
Tune the JVM with the standard `JAVA_TOOL_OPTIONS` environment variable. The base images use fully qualified names, so Podman needs no registry configuration, and are pinned by digest; Dependabot keeps them current.

## Continuous deployment
After CI succeeds for a push to `main`, the [CD workflow](.github/workflows/cd.yml) builds the image from that exact commit, smoke-tests the container and publishes it to GitHub Container Registry as `ghcr.io/softwareengineerita/web-shop:<commit-sha>`. The run summary shows the immutable `@sha256:` reference, which is what a deployment should use. Pull requests and forks never publish.

The deploy job stays **inactive until a target exists**. To enable it:
1. Create a GitHub Environment named `production` with required reviewers (Settings > Environments). That is the approval gate.
2. Replace the placeholder deploy step in `cd.yml` with the deploy command of your platform (prefer OIDC over stored credentials) and deploy exactly the image digest it receives.
3. Set the repository variables `DEPLOY_URL` (base URL of the deployment) and `DEPLOY_ENABLED=true`.

After the deploy step, `scripts/smoke-test.sh` waits until `/actuator/health` reports `UP`. Check the visibility of the package in its settings after the first publish.

## API
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/products` | All products |
| GET | `/api/products/{id}` | One product (404 if unknown) |
| POST | `/api/orders/total` | Total price of an order |
| GET | `/actuator/health` | Health check |

### Order total
Request body: `{"productIds": [1, 3]}`

- Every id adds the price of that product. An id may be repeated: each occurrence orders one more unit, so `[1, 1]` is two keyboards.
- A missing, `null` or empty `productIds` is an empty order and costs `0.00`.
- At most 100 ids per order. A `null` id inside the list is rejected.
- Orders above 100.00 get a 10% discount. The total is rounded half-up to 2 decimals.
- An unknown product id gives 404.

### Errors
Every error is an [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem detail (`application/problem+json`) with `status`, `title`, `detail` and `instance`. Validation errors (400) add an `errors` array of `{field, message}`:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed.",
  "instance": "/api/orders/total",
  "errors": [{ "field": "productIds[1]", "message": "must not be null" }]
}
```

| Status | When |
|--------|------|
| 400 | Invalid or malformed request |
| 404 | Unknown product or unknown path |
| 405 / 415 | Wrong HTTP method / unsupported content type |
| 500 | Unexpected server error; the cause is only logged, never returned |
