# ClimateCanary Edge Device

ClimateCanary Edge Device is the edge gateway component of the ClimateCanary system. It connects to Arduino-based sensor stations via BLE, validates and installs a selected runtime configuration, deploys the project to the target device, and runs the Edge Device through Docker Compose under systemd control for reliable office climate monitoring.

## Project Overview

The Edge Device acts as the bridge between Arduino sensor stations and the backend. It handles BLE communication, local persistence, backend synchronization, logging, and deployment on the Raspberry Pi through a dedicated `configure` script that validates `conf.yaml`, copies the project to `/opt/climatecanary-rpi`, installs the systemd unit, builds the Docker image, and starts the service.

## Tech Stack

- Python 3.x
- Raspberry Pi as the current hardware platform
- Docker Engine with Docker Compose plugin
- systemd for service management
- PyYAML for configuration validation and loading
- SQLite for local persistence
- BLE-based communication with Arduino sensor stations
- FastAPI for internal notify endpoints
- requests for backend HTTP communication
- pytest for unit tests
- rsync for deployment to the target install directory

## Setup & Installation

### Prerequisites

The configure script expects the following tools and files to be available on the target system:

- Raspberry Pi OS or another Linux-based system on the current device platform
- Python 3.x
- `rsync`
- Docker Engine
- Docker Compose plugin (`docker compose`)
- `PyYAML` available for `python3`
- network access to the backend
- BLE-capable hardware and permissions for Bluetooth access
- a valid configuration file, defaulting to `conf.yaml`

The script explicitly checks for `python3`, `rsync`, `docker`, and the Docker Compose plugin before deployment. Compose-based services are commonly integrated with `systemd` for startup and restart behavior on Linux systems [web:27][web:32].

### Runtime configuration

The deployment script validates a selected config file before installation. By default it uses `conf.yaml`, but you can also pass a custom path as the first argument.

Required configuration keys:

- `server.base_url`
- `raspberry_pi.id`
- `raspberry_pi.room_id`
- `database.path`
- `logging.file_path`

Example:

```bash
./configure
./configure conf.prod.yaml
./configure /absolute/path/to/conf.yaml
```

### Configure script flow

The `configure` script performs the following steps:

1. Resolves the project root and selected config file.
2. Verifies that the required files exist:
   - `conf.yaml` or the passed config file,
   - `docker-compose.rpi.yml`,
   - `Dockerfile.rpi`,
   - `src/main/rpi/systemd/climatecanary-rpi.service`.
3. Validates required YAML values using Python and `PyYAML`.
4. Extracts the database and log directories from the config.
5. Copies the complete project to `/opt/climatecanary-rpi` using `rsync`.
6. Installs the selected config as `/opt/climatecanary-rpi/conf.yaml`.
7. Creates runtime directories for the SQLite database and log file.
8. Installs and enables the `systemd` unit.
9. Builds the Docker image with Docker Compose.
10. Restarts the service.

This deployment flow matches common Linux patterns where Docker Compose workloads are tied into `systemd` for managed startup and restart handling [web:27][web:31].

## Running the Edge Device

### Recommended deployment

The intended deployment path is the `configure` script, because it validates configuration and installs all runtime artifacts consistently.

Typical usage:

```bash
chmod +x configure
./configure
```

With an explicit config file:

```bash
./configure conf.yaml
./configure conf.production.yaml
```

### Docker Compose runtime

The script expects a compose file named `docker-compose.rpi.yml` in the project root and builds it before first start. On Raspberry Pi systems, Docker and the Compose plugin are standard prerequisites for this setup [web:33][web:39].

Useful manual commands after installation:

```bash
sudo docker compose -f /opt/climatecanary-rpi/docker-compose.rpi.yml ps
sudo docker compose -f /opt/climatecanary-rpi/docker-compose.rpi.yml logs -f
sudo docker compose -f /opt/climatecanary-rpi/docker-compose.rpi.yml build
```

### systemd service

The installed service name is:

```text
climatecanary-rpi.service
```

The configure script copies the service file into `/etc/systemd/system/`, reloads the daemon, enables the unit, and restarts it immediately. Running Compose-managed workloads through `systemd` is a common deployment pattern for auto-start and recovery behavior [web:27][web:32].

Useful commands:

```bash
sudo systemctl status climatecanary-rpi.service
sudo journalctl -u climatecanary-rpi.service -f
sudo systemctl restart climatecanary-rpi.service
sudo systemctl stop climatecanary-rpi.service
```

## Configuration and mounts

The deployment installs the application into:

```text
/opt/climatecanary-rpi
```

The selected config file is always copied to:

```text
/opt/climatecanary-rpi/conf.yaml
```

The script also derives runtime directories from the YAML config and creates them below the install root, for example:

- `/opt/climatecanary-rpi/data`
- `/opt/climatecanary-rpi/logs`

Your `docker-compose.rpi.yml` should mount the following paths:

- `./conf.yaml -> /app/conf.yaml`
- `./<database-dir> -> /app/<database-dir>`
- `./<log-dir> -> /app/<log-dir>`
- `/run/dbus -> /run/dbus:ro`

It should also set:

```text
CONFIG_PATH=/app/conf.yaml
```

## Key Functions and Modules

### Deployment and bootstrap

The configure script is responsible for production-style bootstrap on the Raspberry Pi. It validates configuration, prepares directories, copies files, installs the service unit, and triggers the first image build and start.

### Application startup

The application entrypoint is implemented in `app/entrypoints/main.py`. This is where settings are loaded, dependencies are wired together, and the runtime services are started.

### Runtime settings

Configuration loading and typed runtime settings are implemented in `app/config/settings.py`, with shared fallback values in `app/config/constants.py`. The local configuration file `conf.yaml` provides environment-specific values such as backend URL, BLE device settings, local database path, and logging configuration.

### Logging

Logging setup is implemented in `app/config/logging_config.py`. The log path is configured through `logging.file_path` in `conf.yaml`, and the configure script ensures that the parent log directory exists before the service starts.

### Domain models

Shared runtime and data models are defined in `app/domain/models.py`. These include measurements, threshold configuration, room occupancy, sensor station assignments, registration results, alerts, and hint messages.

### Measurement handling

Measurement processing is implemented in `app/services/measurement_service.py`. This service handles incoming sensor measurements, buffering or aggregating them, and preparing them for synchronization with the backend.

### Backend synchronization

Synchronization logic is implemented in `app/services/sync_service.py`. This service orchestrates registration, heartbeat handling, config sync, threshold sync, occupancy sync, sensor station assignment sync, and measurement uploads.

### Arduino command handling

Command generation for Arduino BLE messages is implemented in `app/services/arduino_hint_service.py`. This module translates active alert states and control actions into compact command strings for the Arduino side.

### Database access

Local persistence is handled through the repository layer and SQLite-backed adapters. The actual database location is read from `database.path` in the selected config file and prepared during deployment.

## Important Files

| File / Directory | Responsibility |
|---|---|
| `configure` | Validates config, deploys the project, installs systemd unit, builds Docker image, and starts the service |
| `docker-compose.rpi.yml` | Defines the container runtime for the Raspberry Pi deployment |
| `Dockerfile.rpi` | Builds the Edge Device container image |
| `src/main/rpi/systemd/climatecanary-rpi.service` | systemd unit installed by the configure script |
| `app/entrypoints/main.py` | Application startup and dependency wiring |
| `app/config/constants.py` | Fallback defaults for local runtime settings |
| `app/config/settings.py` | Typed settings loading from YAML, environment variables, and defaults |
| `app/config/logging_config.py` | Logging setup and log file handling |
| `app/domain/models.py` | Domain models used throughout the Edge Device runtime |
| `app/services/measurement_service.py` | Measurement buffering, aggregation, and preparation |
| `app/services/sync_service.py` | Backend synchronization and runtime orchestration |
| `app/services/arduino_hint_service.py` | Arduino command building for alerts and device actions |
| `app/adapters/http/backend_client.py` | HTTP communication with the backend |
| `app/adapters/db/` | Local SQLite access and repositories |
| `conf.yaml` | Default local runtime configuration |
| `/opt/climatecanary-rpi` | Target installation directory on the device |

## Communication Flow

### Edge Device -> Backend

- `POST /api/raspberry/register` - Register the Edge Device and receive initial config
- `POST /api/raspberry/heartbeat` - Send heartbeat and status information
- `POST /api/raspberry/sensordata` - Upload measurement batches
- `POST /api/raspberry/alerts` - Report active threshold alerts
- `POST /api/raspberry/status` - Send device status updates
- `POST /api/raspberry/logs` - Upload logs if needed

### Backend -> Edge Device

- `GET /raspberry/api/config` - Fetch the complete runtime configuration
- `GET /raspberry/api/thresholds` - Fetch room threshold values
- `GET /raspberry/api/occupancy` - Fetch room occupancy and privacy status
- `GET /raspberry/api/sensorstations` - Fetch sensor station assignments
- `POST /raspberry/api/config/status` - Confirm that a config update was applied
- `POST /raspberry/api/notify/update` - Notify the Edge Device that config changed

## Design Patterns Used

- **Builder pattern**: Arduino commands are derived from runtime state in a dedicated builder.
- **Factory pattern**: Alert objects are derived dynamically from runtime state in a dedicated factory.

## Testing

- Unit tests are located in `rpi/tests`.
- Run the test suite with:

```bash
pytest
```

Recommended checks:

- configuration loading
- DTO mapping
- command building
- backend client behavior
- sync service orchestration
- measurement handling
- configure script execution in a test environment

## Troubleshooting

- **Config validation errors**: make sure `server.base_url`, `raspberry_pi.id`, `raspberry_pi.room_id`, `database.path`, and `logging.file_path` are set.
- **PyYAML missing**: install it for the system Python used by the script, for example with `pip install pyyaml`.
- **Docker Compose plugin missing**: verify that `docker compose version` works, because the script requires the plugin form rather than the legacy standalone binary [web:33].
- **Missing runtime files**: ensure `docker-compose.rpi.yml`, `Dockerfile.rpi`, and `src/main/rpi/systemd/climatecanary-rpi.service` exist in the expected locations.
- **Deployment copy issues**: confirm `rsync` is installed and that you have `sudo` privileges.
- **BLE issues**: verify Bluetooth permissions, DBus mount configuration, UUIDs, and device naming in `conf.yaml`.
- **Service startup issues**: inspect `systemctl status climatecanary-rpi.service` and `journalctl -u climatecanary-rpi.service -f`.
- **Compose startup issues**: inspect the installed compose file under `/opt/climatecanary-rpi/docker-compose.rpi.yml` and verify path mounts.
- **Database or log path issues**: ensure the configured parent directories are mounted and writable inside the container.

## Further Documentation

Additional documentation is available in the project repository and backend documentation. The Edge Device component should be kept aligned with the backend API, the Arduino BLE protocol, and the deployment contract expected by the `configure` script.
