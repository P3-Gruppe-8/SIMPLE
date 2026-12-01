# SIMPLE

Streamlined inventory management plus loan equipment

## Build and run instructions

Requires JDK 21 or newer (`java -version` should show 21 or higher)

### Linux/macOS/WSL

Build and run:

```bash
./mvnw
```

With no arguments, the wrapper compiles and runs the app.

Test:

```bash
./mvnw test
```

### Windows

Build and run:

```powershell
.\mvnw.cmd
```

Test:

```powershell
.\mvnw.cmd test
```

## Integration tests

`test` only runs the unit tests. The integration tests (classes ending in `IT`) run with `verify`
and need the test database, which is separate from the development database:

```bash
docker compose -f compose.test.yaml up -d --wait
./mvnw verify
```

## Troubleshooting

Scanning does nothing: browser extensions with keyboard shortcuts (e.g. Vimium) can stop the
scanner's keystrokes from reaching the interface. Disable them for the app's site, or test in an incognito window.
