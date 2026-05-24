# ClimateCanary

ClimateCanary is an IoT-backed room climate monitoring system for office environments. Arduino-based sensor stations collect environmental data, Raspberry Pi gateways aggregate it, and this Spring Boot backend stores, evaluates, and exposes climate data for real-time monitoring, long-term analysis, and privacy-aware reporting.

## Project Overview

ClimateCanary monitors office room climate (temperature, humidity, air quality) and provides dashboards, alerts, and analytics while enforcing privacy rules for office rooms.

## Tech Stack

- Java 21 (configured in `pom.xml` via `maven-compiler-plugin`)
- Spring Boot 3.5.x
- Spring Security with JWT authentication
- Spring Data JPA
- PostgreSQL (production profile) and H2 (default dev profile)
- Maven

## Setup & Installation

### Prerequisites

- Java 21 (update the `maven-compiler-plugin` release if you want to use a newer JDK)
- Maven 3.9+
- PostgreSQL 15+ (only required if you use the production profile)

### Step-by-step

1. **Clone and open the project** in your IDE.
2. **Decide which database profile to use**:
    - **Dev default**: H2 in-memory (no setup needed, see `src/main/resources/application.properties`).
    - **Production-like**: PostgreSQL (see `src/main/resources/application-prod.properties`).
3. **Create the database (PostgreSQL profile only)**:
    - Default prod settings use database `appdb`, user `appuser`, password `apppassword`.
    - Adjust via environment variables if you want `climatecanary` instead:
        - `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/climatecanary`
        - `SPRING_DATASOURCE_USERNAME=<user>`
        - `SPRING_DATASOURCE_PASSWORD=<password>`
4. **Configure application settings**:
    - Dev profile uses `application.properties` (H2).
    - Prod profile uses `application-prod.properties` and environment variables for secrets:
        - `APP_JWT_SECRET=<long-random-secret>`
5. **Run the backend**:
    - Default (dev): `mvn spring-boot:run`
    - PostgreSQL (prod profile): set `SPRING_PROFILES_ACTIVE=prod` first.

## Roles & Permissions

The system uses five roles defined in code (see controller `@PreAuthorize` annotations).

- **EMPLOYEE**: View own office climate (only if privacy is not active), see department common areas, manage own absences.
- **DEPARTMENT_HEAD**: View all rooms in own department, team absences, and aggregated room data with reduced granularity.
- **MANAGEMENT**: Company-wide dashboards and trends with anonymized/aggregated data (no room-level details).
- **BUILDING_ADMIN**: Configure thresholds and tips, view room climate data, access alerts (no user info).
- **SYSTEM_ADMIN**: Manage users, devices (Raspberry Pi and SensorStation), and building structure (no climate data access).

## Key API Endpoints (Grouped by Role)

### Authentication / Common

- `POST /api/auth/login` - Login and receive JWT
- `GET /api/auth/me` - Current user
- `POST /api/auth/logout` - Logout (server-side context cleanup)
- `GET /api/health` - Health check

### EMPLOYEE

- `GET /api/user/office/climate` - Current climate in own office
- `GET /api/user/office/history` - Office climate history (privacy aware)
- `GET /api/user/common-areas` - Department common areas climate
- `GET /api/user/alerts/active` - Active alerts in own office
- `GET /api/user/absences` - List own absences
- `POST /api/user/absences` - Create absence
- `PUT /api/user/absences/{id}` - Update absence
- `DELETE /api/user/absences/{id}` - Delete absence

### DEPARTMENT_HEAD

- `GET /api/department/overview` - Department overview and alert stats
- `GET /api/department/rooms` - Room summaries in own department
- `GET /api/department/rooms/{id}/history` - Room history (aggregated for offices)
- `GET /api/department/alerts` - Department alerts
- `GET /api/department/absences` - Department absences

### MANAGEMENT

- `GET /api/management/dashboard` - Company-wide dashboard
- `GET /api/management/violations/departments` - Alerts by department
- `GET /api/management/trends` - Company trends (weekly/monthly)

### BUILDING_ADMIN

- `GET /api/building/rooms` - All rooms with current climate
- `GET /api/building/rooms/{id}/data` - Room climate history
- `GET /api/building/alerts` - All alerts
- `GET /api/building/rooms/{id}/thresholds` - Threshold configuration
- `PUT /api/building/rooms/{id}/thresholds` - Set thresholds
- `GET /api/building/tips` - Recommendation tips
- `POST /api/building/tips` - Create tip
- `PUT /api/building/tips/{id}` - Update tip
- `DELETE /api/building/tips/{id}` - Delete tip

### SYSTEM_ADMIN

- `GET /api/admin/users` - List users
- `POST /api/admin/users` - Create user
- `PUT /api/admin/users/{id}` - Update user
- `PATCH /api/admin/users/{id}/roles` - Update roles
- `PUT /api/admin/users/{id}/room` - Assign office room
- `DELETE /api/admin/users/{id}` - Soft delete user

- `GET /api/admin/raspberries` - List Raspberry Pi devices
- `POST /api/admin/raspberries` - Create Raspberry Pi
- `PUT /api/admin/raspberries/{id}` - Update Raspberry Pi
- `DELETE /api/admin/raspberries/{id}` - Delete Raspberry Pi
- `PUT /api/admin/raspberries/{id}/room` - Assign Raspberry Pi to room

- `GET /api/admin/sensorstations` - List sensor stations
- `POST /api/admin/sensorstations` - Create sensor station
- `PUT /api/admin/sensorstations/{id}` - Update sensor station
- `DELETE /api/admin/sensorstations/{id}` - Delete sensor station
- `POST /api/admin/sensorstations/{id}/assign` - Assign sensor station to Raspberry Pi
- `PUT /api/admin/sensorstations/{id}/room` - Assign sensor station to room

- `GET /api/admin/buildings` - List buildings
- `POST /api/admin/buildings` - Create building
- `PUT /api/admin/buildings/{id}` - Update building
- `GET /api/admin/departments` - List departments
- `POST /api/admin/departments` - Create department
- `GET /api/admin/rooms` - List rooms
- `POST /api/admin/rooms` - Create room
- `PUT /api/admin/rooms/{id}` - Update room
- `PATCH /api/admin/rooms/{id}/type` - Update room type

## Data Protection & Privacy

Privacy protection is enforced in the backend:

- **5-person rule**: Office climate data is stored only if the room is not in privacy mode (min occupancy defaults to 5; see `OccupancyService`).
- **Threshold checks still run** even when privacy is active; alerts are still evaluated and sent.
- **Common areas** have no privacy restrictions.
- **Management** sees only aggregated and anonymized views (no room-level endpoints).
- **Building admins** see room-level climate data but never user-to-room assignments or personal info.

## Delete Policies

- **Users**: soft delete only (`enabled=false`), see `UserxService.deleteUser`.
- **Building structure (Building / Department / Room)**: soft delete only (`enabled=false`) via admin endpoints.
- **Devices (Raspberry Pi / SensorStation)**: hard delete via repository removal in `DeviceAdminController`.
- **Climate data retention**: stored for analytics; no anonymization job is currently implemented in code. If a retention/anonymization policy is required, add a scheduled cleanup task.

## Design Patterns Used

- **Observer pattern (conceptual)**: Threshold evaluation triggers alert creation in `ThresholdService` -> `AlertService` on each batch ingestion. This is a direct call, not a Spring event bus, but it models the same notify-on-change workflow.
- **DTO pattern**: DTOs in `src/main/java/at/qe/skeleton/dtos` prevent exposing entities directly in controllers.
- **Repository pattern**: Spring Data JPA repositories in `src/main/java/at/qe/skeleton/repositories` encapsulate persistence.
- **Dependency Injection**: Services and controllers use constructor injection for loose coupling.

## Communication with Raspberry Pi

### Raspberry -> Backend (ingestion)

- `POST /api/raspberry/register` - Register device and fetch initial config
- `POST /api/raspberry/heartbeat` - Heartbeat updates
- `POST /api/raspberry/sensordata` - Upload sensor data batch
- `POST /api/raspberry/alerts` - Report threshold alerts
- `POST /api/raspberry/status` - Device status updates
- `POST /api/raspberry/logs` - Upload logs

### Backend -> Raspberry (configuration pull)

- `GET /raspberry/api/config` - Full configuration bundle
- `GET /raspberry/api/thresholds` - Thresholds
- `GET /raspberry/api/sensorstations` - Sensor station assignments
- `GET /raspberry/api/occupancy` - Current occupancy and privacy status
- `POST /raspberry/api/config/status` - Confirm config applied
- `POST /raspberry/api/notify/update` - Notify device that config changed

**Pull-based updates**: the backend can notify the Raspberry Pi, which then pulls the latest config from the `/raspberry/api/*` endpoints.

## Testing

- Run unit and integration tests:
    - `mvn test`
- Coverage reporting is enabled via JaCoCo; the team target is **80%** in SonarQube.

## Troubleshooting

- **Database connection errors**: confirm profile (`dev` vs `prod`) and database credentials. For PostgreSQL, ensure the DB exists and the URL in `SPRING_DATASOURCE_URL` is correct.
- **JWT errors**: in prod profile, `APP_JWT_SECRET` is required; login will fail if missing.
- **Port conflicts**: Spring Boot defaults to port 8080; change `server.port` if needed.
- **No climate data in office**: privacy mode may be active (occupancy below minimum threshold).

## Further Documentation

Additional documentation and project history are available in the project wiki linked in the original repository.
