# ClimateCanary Edge Device

ClimateCanary Edge Device is the edge gateway component of the ClimateCanary system. It connects to Arduino-based sensor stations via BLE, buffers and processes measurements locally, and synchronizes configuration, status, and climate data with the backend for reliable office climate monitoring.


## Project Overview


The Edge Device acts as the bridge between the Arduino sensor stations and the backend. It handles BLE discovery and communication, local measurement aggregation, backend synchronization, logging, and the command flow from backend state to Arduino control messages.


## Tech Stack


- Python 3.x
- Raspberry Pi as the current hardware platform
- FastAPI for internal notify endpoints
- requests for backend HTTP communication
- PyYAML for configuration loading
- SQLite for local persistence
- BLE-based communication with Arduino sensor stations
- systemd for Linux service deployment
- pytest for unit tests


## Setup & Installation


### Prerequisites


- Raspberry Pi OS or another Linux-based system on the current device platform
- Python 3.x
- pip
- PyYAML installed as a dependency
- Network access to the backend
- BLE-capable hardware and permissions for Bluetooth access
- Optional: Docker and Docker Compose, if you want to run the Edge Device in a containerized setup


### Step-by-step


1. **Clone the project** into your workspace and switch into the `rpi` directory.
2. **Create a virtual environment** or use Docker, depending on your preferred deployment style.
3. **Install the dependencies** from `requirements.txt`.
4. **Configure the runtime** in `conf.yaml`:
   - backend URL,
   - device identity,
   - database path,
   - logging path,
   - BLE discovery and protocol values,
   - payload parsing and aggregation settings.
5. **Start the application**:
   - locally via the Python entrypoint,
   - or through Docker if you use a containerized workflow.
6. **Install the systemd service** if you want automatic startup on boot.
7. **Run the tests** from `rpi/tests` to verify the installation.


### Local run


Typical local startup is handled through the Python entrypoint in `app/entrypoints/main.py`.  
The exact command depends on your project layout, but the application is started from the Edge Device entrypoint after configuration has been loaded.


### Docker run


If you prefer Docker, the Edge Device can be built and started as a container.  
This is useful for reproducible deployment and consistent dependency handling across devices.

Typical workflow:

```bash
docker build -t climatecanary-edge-device .
docker run --rm --network host --device /dev/bus/usb --privileged climatecanary-edge-device
```

If your BLE stack needs additional host access or Linux capabilities, those should be added to the container run configuration.


### systemd deployment


For production use on the device, the project includes a `systemd` service definition.  
This lets the component start automatically on boot and restart after failures.


## Key Functions and Modules


### Application startup

The application entrypoint is implemented in `app/entrypoints/main.py`.  
This is where settings are loaded, dependencies are wired together, and the runtime services are started.


### Runtime settings

Configuration loading and typed runtime settings are implemented in `app/config/settings.py`, with shared fallback values in `app/config/constants.py`.  
The local configuration file `conf.yaml` provides environment-specific values such as backend URL, BLE device settings, local database path, and logging configuration.


### Logging

Logging setup is implemented in `app/config/logging_config.py`.  
Application logs are written to `logs/rpi.log`, which makes local debugging and deployment troubleshooting easier.


### Domain models

Shared runtime and data models are defined in `app/domain/models.py`.  
These include the domain objects used for measurements, threshold configuration, room occupancy, sensor station assignments, registration results, alerts, and hint messages.


### Measurement handling

Measurement processing is implemented in `app/services/measurement_service.py`.  
This service is responsible for handling incoming sensor measurements, buffering or aggregating them, and preparing them for synchronization with the backend.


### Backend synchronization

Synchronization logic is implemented in `app/services/sync_service.py`.  
This is the central orchestration layer for registration, heartbeat handling, config sync, threshold sync, occupancy sync, sensor station assignment sync, and measurement uploads.


### Arduino command handling

Command generation for Arduino BLE messages is implemented in `app/services/arduino_hint_service.py`.  
This module translates active alert states and control actions into compact command strings that the Arduino side understands.


### Database access

Local persistence is handled through the repository layer, for example in the threshold repository and other DB adapters.  
The local SQLite database is stored at `data/rpi.db` and is used for buffered or device-local state.


### HTTP communication

Backend communication is implemented in the HTTP client and DTO/mapping layer.  
The client handles registration, measurement upload, heartbeat calls, config fetches, threshold fetches, occupancy fetches, and alert reporting.


## Important Files


| File / Directory | Responsibility |
|---|---|
| `app/entrypoints/main.py` | Application startup and dependency wiring |
| `app/config/constants.py` | Fallback defaults for local runtime settings |
| `app/config/settings.py` | Typed settings loading from YAML, environment variables, and defaults |
| `app/config/logging_config.py` | Logging setup and log file handling |
| `app/domain/models.py` | Domain models used throughout the Edge Device runtime |
| `app/services/measurement_service.py` | Measurement buffering, aggregation, and preparation |
| `app/services/sync_service.py` | Backend synchronization and runtime orchestration |
| `app/services/arduino_hint_service.py` | Arduino command building for alerts and device actions |
| `app/adapters/http/backend_client.py` | HTTP communication with the backend |
| `app/adapters/http/dto/` | DTOs for backend requests and responses |
| `app/adapters/http/mappers/` | Mapping between DTOs and domain models |
| `app/adapters/db/` | Local SQLite access and repositories |
| `conf.yaml` | Local runtime configuration |
| `systemd/climatecanary-rpi.service` | systemd service for automatic startup |
| `requirements.txt` | Python dependencies |
| `rpi/tests` | Unit tests and shared pytest fixtures |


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
-**Factory pattern**: Alert objects are dynamicly derived from runtime state in a dedicatet factory.


## Data Handling & Runtime Behavior


- **Local buffering**: Measurements can be buffered before upload to the backend.
- **Backend-first configuration**: Runtime configuration is resolved from local config, environment variables, and backend sync state.
- **Privacy-aware sync**: Occupancy and privacy state influence how runtime data is handled.
- **Alert-driven Arduino commands**: Active alerts are translated into compact command messages for the Arduino side.
- **Retry-aware communication**: Backend and BLE operations are configured with timeouts and retry delays.


## Testing


- Unit tests are located in `rpi/tests`.
- Run the test suite with:
  - `pytest`
- If the project uses coverage tooling, run it alongside the normal unit tests.
- Recommended checks:
  - configuration loading,
  - DTO mapping,
  - command building,
  - backend client behavior,
  - sync service orchestration,
  - measurement handling.


## Troubleshooting


- **Backend connection errors**: verify `server.base_url`, network access, and backend availability.
- **BLE issues**: verify device permissions, Bluetooth availability, UUIDs, and device naming in `conf.yaml`.
- **Database errors**: confirm the SQLite path exists and the process can write to `data/`.
- **Logging issues**: verify the log directory exists and is writable.
- **Service startup issues**: inspect the `systemd` unit and journal logs.
- **Config sync problems**: check that backend responses match the DTO structure expected by the mapper layer.


## Further Documentation


Additional documentation is available in the project repository and in the backend documentation.  
The Edge Device component is designed to work as the edge layer of ClimateCanary and should be kept aligned with the backend API and Arduino protocol definitions.