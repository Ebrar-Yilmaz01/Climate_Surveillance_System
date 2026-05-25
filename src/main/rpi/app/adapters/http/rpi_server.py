"""
FastAPI notification server for the Raspberry Pi runtime.

This module exposes lightweight endpoints that allow the backend or
other internal components to request sync operations and send hint
messages to the Raspberry Pi service.
"""

from __future__ import annotations

from fastapi import FastAPI, status

from app.services.sync_service import SyncService
from .dto.hint_dto import HintDTO
from .mappers.hint_mapper import HintMapper


def create_notify_app(sync_service: SyncService) -> FastAPI:
    """
    Creates the FastAPI application for Raspberry Pi notification endpoints.

    The app provides endpoints for triggering specific sync requests,
    checking service health, and enqueuing hint messages.

    :param sync_service: synchronization service used by the endpoints
    :return: configured FastAPI application
    """
    app = FastAPI()

    @app.post("/notify/thresholds", status_code=status.HTTP_202_ACCEPTED)
    async def notify_thresholds() -> dict[str, str]:
        """
        Requests a threshold synchronization.
        """
        sync_service.request_threshold_sync()
        return {"status": "accepted"}

    @app.post("/notify/occupancy", status_code=status.HTTP_202_ACCEPTED)
    async def notify_occupancy() -> dict[str, str]:
        """
        Requests an occupancy synchronization.
        """
        sync_service.request_occupancy_sync()
        return {"status": "accepted"}

    @app.post("/notify/sensor-stations", status_code=status.HTTP_202_ACCEPTED)
    async def notify_sensor_stations() -> dict[str, str]:
        """
        Requests a sensor station assignment synchronization.
        """
        sync_service.request_sensor_station_assignment_sync()
        return {"status": "accepted"}

    @app.post("/notify/config", status_code=status.HTTP_202_ACCEPTED)
    async def notify_config() -> dict[str, str]:
        """
        Requests a full configuration synchronization.
        """
        sync_service.request_config_sync()
        return {"status": "accepted"}

    @app.post("/notify/full", status_code=status.HTTP_202_ACCEPTED)
    async def notify_full() -> dict[str, str]:
        """
        Requests a full synchronization of all runtime state.
        """
        sync_service.request_full_sync()
        return {"status": "accepted"}

    @app.get("/health", status_code=status.HTTP_200_OK)
    async def health() -> dict[str, str]:
        """
        Returns a simple health status for the notification server.
        """
        return {"status": "ok"}

    @app.post("/notify/hint", status_code=status.HTTP_202_ACCEPTED)
    async def notify_hint(hint_dto: HintDTO) -> dict[str, str]:
        """
        Enqueues a hint message for processing by the sync layer.

        :param hint_dto: incoming hint payload
        """
        hint = HintMapper.from_dto(hint_dto)
        await sync_service.enqueue_hint(hint)
        return {"status": "accepted"}

    return app