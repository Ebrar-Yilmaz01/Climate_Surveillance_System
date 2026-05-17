from __future__ import annotations

from fastapi import FastAPI, status

from app.services.sync_service import SyncService
from .dto.hint_dto import HintDTO
from .mappers.hint_mapper import HintMapper


def create_notify_app(sync_service: SyncService) -> FastAPI:
    app = FastAPI()

    @app.post("/notify/thresholds", status_code=status.HTTP_202_ACCEPTED)
    async def notify_thresholds() -> dict[str, str]:
        sync_service.request_threshold_sync()
        return {"status": "accepted"}

    @app.post("/notify/occupancy", status_code=status.HTTP_202_ACCEPTED)
    async def notify_occupancy() -> dict[str, str]:
        sync_service.request_occupancy_sync()
        return {"status": "accepted"}

    @app.post("/notify/sensor-stations", status_code=status.HTTP_202_ACCEPTED)
    async def notify_sensor_stations() -> dict[str, str]:
        sync_service.request_sensor_station_assignment_sync()
        return {"status": "accepted"}

    @app.post("/notify/config", status_code=status.HTTP_202_ACCEPTED)
    async def notify_config() -> dict[str, str]:
        sync_service.request_config_sync()
        return {"status": "accepted"}

    @app.post("/notify/full", status_code=status.HTTP_202_ACCEPTED)
    async def notify_full() -> dict[str, str]:
        sync_service.request_full_sync()
        return {"status": "accepted"}

    @app.get("/health", status_code=status.HTTP_200_OK)
    async def health() -> dict[str, str]:
        return {"status": "ok"}

    @app.post("/notify/hint", status_code=status.HTTP_202_ACCEPTED)
    async def notify_hint(hint_dto: HintDTO) -> dict[str, str]:
        hint = HintMapper.from_dto(hint_dto)
        await sync_service.enqueue_hint(hint)
        return {"status": "accepted"}
    return app