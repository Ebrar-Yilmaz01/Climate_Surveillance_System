# tests/services/test_sync_service.py

from __future__ import annotations

import asyncio
from types import SimpleNamespace
from unittest.mock import AsyncMock, Mock, call, patch

import pytest

from app.services.sync_service import PendingUpdates, SyncService
from app.domain.models import RaspberryConfig, RoomOccupancy, SensorStationAssignment, ThresholdConfig


@pytest.fixture
def backend_client():
    return Mock()


@pytest.fixture
def measurement_repository():
    return Mock()


@pytest.fixture
def threshold_repository():
    return Mock()


@pytest.fixture
def occupancy_repository():
    return Mock()


@pytest.fixture
def config_repository():
    return Mock()


@pytest.fixture
def sensor_station_assignment_repository():
    return Mock()


@pytest.fixture
def arduino_hint_service():
    service = Mock()
    service.send_hint = AsyncMock()
    return service


@pytest.fixture
def sync_service(
    backend_client,
    measurement_repository,
    threshold_repository,
    occupancy_repository,
    config_repository,
    sensor_station_assignment_repository,
    arduino_hint_service,
):
    return SyncService(
        backend_client=backend_client,
        measurement_repository=measurement_repository,
        threshold_repository=threshold_repository,
        occupancy_repository=occupancy_repository,
        config_repository=config_repository,
        sensor_station_assignment_repository=sensor_station_assignment_repository,
        arduino_hint_service=arduino_hint_service,
    )


@pytest.mark.asyncio
async def test_upload_pending_measurements_returns_0_when_no_pending(
    sync_service,
    measurement_repository,
    backend_client,
):
    measurement_repository.get_pending_measurements.return_value = []
    measurement_repository.count_pending_measurements.return_value = 0

    result = await sync_service.upload_pending_measurements(raspberry_id=42)

    assert result == 0
    backend_client.upload_measurements.assert_not_called()
    measurement_repository.mark_measurements_uploaded.assert_not_called()


@pytest.mark.asyncio
async def test_upload_pending_measurements_returns_0_on_backend_exception(
    sync_service,
    measurement_repository,
    backend_client,
):
    m1 = SimpleNamespace(name="m1")
    pending = [(1, m1)]

    measurement_repository.get_pending_measurements.return_value = pending
    measurement_repository.count_pending_measurements.return_value = 1
    backend_client.upload_measurements = AsyncMock(side_effect=RuntimeError("boom"))

    with patch("app.services.sync_service.MeasurementMapper.to_dto", return_value={"id": 1}) as to_dto:
        result = await sync_service.upload_pending_measurements(raspberry_id=42)

    assert result == 0
    to_dto.assert_called_once_with(1, m1)
    measurement_repository.mark_measurements_uploaded.assert_not_called()


@pytest.mark.asyncio
async def test_upload_pending_measurements_returns_0_when_backend_returns_no_ids(
    sync_service,
    measurement_repository,
    backend_client,
):
    m1 = SimpleNamespace(name="m1")
    pending = [(1, m1)]

    measurement_repository.get_pending_measurements.return_value = pending
    measurement_repository.count_pending_measurements.return_value = 1
    backend_client.upload_measurements = AsyncMock(return_value=[])

    with patch("app.services.sync_service.MeasurementMapper.to_dto", return_value={"id": 1}) as to_dto:
        result = await sync_service.upload_pending_measurements(raspberry_id=42)

    assert result == 0
    to_dto.assert_called_once_with(1, m1)
    measurement_repository.mark_measurements_uploaded.assert_not_called()


@pytest.mark.asyncio
async def test_upload_pending_measurements_returns_0_when_backend_ids_do_not_match_local_ids(
    sync_service,
    measurement_repository,
    backend_client,
):
    m1 = SimpleNamespace(name="m1")
    m2 = SimpleNamespace(name="m2")
    pending = [(1, m1), (2, m2)]

    measurement_repository.get_pending_measurements.return_value = pending
    measurement_repository.count_pending_measurements.return_value = 2
    backend_client.upload_measurements = AsyncMock(return_value=[99, 100])

    with patch("app.services.sync_service.MeasurementMapper.to_dto", side_effect=[{"id": 1}, {"id": 2}]) as to_dto:
        result = await sync_service.upload_pending_measurements(raspberry_id=42)

    assert result == 0
    assert to_dto.call_args_list == [call(1, m1), call(2, m2)]
    measurement_repository.mark_measurements_uploaded.assert_not_called()


@pytest.mark.asyncio
async def test_upload_pending_measurements_marks_uploaded_and_returns_count_for_full_match(
    sync_service,
    measurement_repository,
    backend_client,
):
    m1 = SimpleNamespace(name="m1")
    m2 = SimpleNamespace(name="m2")
    pending = [(10, m1), (11, m2)]

    measurement_repository.get_pending_measurements.return_value = pending
    measurement_repository.count_pending_measurements.side_effect = [2, 0]
    backend_client.upload_measurements = AsyncMock(return_value=[10, 11])

    with patch(
        "app.services.sync_service.MeasurementMapper.to_dto",
        side_effect=[{"id": 10}, {"id": 11}],
    ) as to_dto:
        result = await sync_service.upload_pending_measurements(raspberry_id=42)

    assert result == 2
    assert to_dto.call_args_list == [call(10, m1), call(11, m2)]
    backend_client.upload_measurements.assert_awaited_once_with(
        raspberry_id=42,
        measurements=[{"id": 10}, {"id": 11}],
    )
    measurement_repository.mark_measurements_uploaded.assert_called_once_with([10, 11])


@pytest.mark.asyncio
async def test_upload_pending_measurements_marks_only_known_uploaded_ids_for_partial_match(
    sync_service,
    measurement_repository,
    backend_client,
):
    m1 = SimpleNamespace(name="m1")
    m2 = SimpleNamespace(name="m2")
    m3 = SimpleNamespace(name="m3")
    pending = [(10, m1), (11, m2), (12, m3)]

    measurement_repository.get_pending_measurements.return_value = pending
    measurement_repository.count_pending_measurements.side_effect = [3, 1]
    backend_client.upload_measurements = AsyncMock(return_value=[11, 12, 999])

    with patch(
        "app.services.sync_service.MeasurementMapper.to_dto",
        side_effect=[{"id": 10}, {"id": 11}, {"id": 12}],
    ) as to_dto:
        result = await sync_service.upload_pending_measurements(raspberry_id=42)

    assert result == 2
    assert to_dto.call_args_list == [call(10, m1), call(11, m2), call(12, m3)]
    measurement_repository.mark_measurements_uploaded.assert_called_once_with([11, 12])


@pytest.mark.asyncio
async def test_sync_thresholds_success_replaces_all_and_resets_flag(
    sync_service,
    backend_client,
    threshold_repository,
):
    sync_service.pending_updates.thresholds = True
    threshold_dtos = [{"id": 1}, {"id": 2}]
    mapped_thresholds = ["t1", "t2"]

    backend_client.fetch_thresholds = AsyncMock(return_value=threshold_dtos)

    with patch(
        "app.services.sync_service.ThresholdMapper.from_dto",
        side_effect=mapped_thresholds,
    ) as mapper:
        await sync_service.sync_thresholds(raspberry_id=7)

    assert mapper.call_args_list == [call({"id": 1}), call({"id": 2})]
    threshold_repository.replace_all.assert_called_once_with(mapped_thresholds)
    assert sync_service.pending_updates.thresholds is False


@pytest.mark.asyncio
async def test_sync_thresholds_failure_keeps_flag_true(
    sync_service,
    backend_client,
    threshold_repository,
):
    sync_service.pending_updates.thresholds = True
    backend_client.fetch_thresholds = AsyncMock(side_effect=RuntimeError("fail"))

    await sync_service.sync_thresholds(raspberry_id=7)

    threshold_repository.replace_all.assert_not_called()
    assert sync_service.pending_updates.thresholds is True


@pytest.mark.asyncio
async def test_sync_occupancy_success_replaces_all_and_resets_flag(
    sync_service,
    backend_client,
    occupancy_repository,
):
    sync_service.pending_updates.occupancy = True
    occupancy_dtos = [{"id": 1}, {"id": 2}]
    mapped = ["o1", "o2"]

    backend_client.fetch_occupancies = AsyncMock(return_value=occupancy_dtos)

    with patch(
        "app.services.sync_service.OccupancyMapper.from_dto",
        side_effect=mapped,
    ) as mapper:
        await sync_service.sync_occupancy(raspberry_id=7)

    assert mapper.call_args_list == [call({"id": 1}), call({"id": 2})]
    occupancy_repository.replace_all.assert_called_once_with(mapped)
    assert sync_service.pending_updates.occupancy is False


@pytest.mark.asyncio
async def test_sync_occupancy_failure_keeps_flag_true(
    sync_service,
    backend_client,
    occupancy_repository,
):
    sync_service.pending_updates.occupancy = True
    backend_client.fetch_occupancies = AsyncMock(side_effect=RuntimeError("fail"))

    await sync_service.sync_occupancy(raspberry_id=7)

    occupancy_repository.replace_all.assert_not_called()
    assert sync_service.pending_updates.occupancy is True


@pytest.mark.asyncio
async def test_sync_sensor_station_assignments_success_saves_all_and_resets_flag(
    sync_service,
    backend_client,
    sensor_station_assignment_repository,
):
    sync_service.pending_updates.sensor_station_assignments = True
    assignment_dtos = [{"id": 1}, {"id": 2}]
    mapped = ["a1", "a2"]

    backend_client.fetch_sensor_station_assignments = AsyncMock(return_value=assignment_dtos)

    with patch(
        "app.services.sync_service.SensorStationAssignmentMapper.from_dto",
        side_effect=mapped,
    ) as mapper:
        await sync_service.sync_sensor_station_assignments(raspberry_id=7)

    assert mapper.call_args_list == [call({"id": 1}), call({"id": 2})]
    sensor_station_assignment_repository.save_all.assert_called_once_with(mapped)
    assert sync_service.pending_updates.sensor_station_assignments is False


@pytest.mark.asyncio
async def test_sync_sensor_station_assignments_failure_keeps_flag_true(
    sync_service,
    backend_client,
    sensor_station_assignment_repository,
):
    sync_service.pending_updates.sensor_station_assignments = True
    backend_client.fetch_sensor_station_assignments = AsyncMock(side_effect=RuntimeError("fail"))

    await sync_service.sync_sensor_station_assignments(raspberry_id=7)

    sensor_station_assignment_repository.save_all.assert_not_called()
    assert sync_service.pending_updates.sensor_station_assignments is True


@pytest.mark.asyncio
async def test_sync_config_success_saves_full_config_and_resets_flag(
    sync_service,
    backend_client,
):
    sync_service.pending_updates.config = True
    config_dto = {"room_id": 5}
    config = SimpleNamespace(room_id=5)

    backend_client.fetch_config = AsyncMock(return_value=config_dto)

    with patch("app.services.sync_service.ConfigMapper.from_dto", return_value=config) as mapper, \
         patch.object(sync_service, "save_full_config", new=AsyncMock()) as save_full_config:
        await sync_service.sync_config(raspberry_id=7)

    mapper.assert_called_once_with(config_dto)
    save_full_config.assert_awaited_once_with(config)
    assert sync_service.pending_updates.config is False


@pytest.mark.asyncio
async def test_sync_config_failure_keeps_flag_true(
    sync_service,
    backend_client,
):
    sync_service.pending_updates.config = True
    backend_client.fetch_config = AsyncMock(side_effect=RuntimeError("fail"))

    await sync_service.sync_config(raspberry_id=7)

    assert sync_service.pending_updates.config is True


@pytest.mark.asyncio
async def test_save_full_config_saves_everything_when_all_optional_fields_exist(
    sync_service,
    config_repository,
    threshold_repository,
    occupancy_repository,
    sensor_station_assignment_repository,
):
    thresholds = ThresholdConfig(
        room_id="123",
        temperature_max=28.5,
        temperature_min=18.0,
        humidity_max=60.0,
        humidity_min=30.0,
        air_quality_min=300.0,
    )
    occupancy = RoomOccupancy(
        room_id="123",
        min_occupancy_required=2,
        current_occupancy=3,
        privacy_active=True,
    )
    assignments = [
        SensorStationAssignment(
            sensor_station_id="ClimateStation",
            room_id="123",
            raspberry_id=1,
            name="Station A",
            status="ACTIVE",
        ),
        SensorStationAssignment(
            sensor_station_id="ClimateStation-2",
            room_id="123",
            raspberry_id=1,
            name="Station B",
            status="ACTIVE",
        ),
    ]
    config = RaspberryConfig(
        room_id="123",
        thresholds=thresholds,
        occupancy=occupancy,
        sensor_stations=assignments,
    )

    await sync_service.save_full_config(config)

    config_repository.save.assert_called_once_with(config)
    threshold_repository.save.assert_called_once_with(thresholds)
    occupancy_repository.save.assert_called_once_with(occupancy)
    sensor_station_assignment_repository.replace_for_room.assert_called_once_with(
        "123",
        assignments,
    )


@pytest.mark.asyncio
async def test_save_full_config_saves_only_config_when_optional_fields_are_none(
    sync_service,
    config_repository,
    threshold_repository,
    occupancy_repository,
    sensor_station_assignment_repository,
):
    config = SimpleNamespace(
        room_id=123,
        thresholds=None,
        occupancy=None,
        sensor_station_assignments=None,
    )

    await sync_service.save_full_config(config)

    config_repository.save.assert_called_once_with(config)
    threshold_repository.replace_all.assert_not_called()
    occupancy_repository.replace_all.assert_not_called()
    sensor_station_assignment_repository.replace_for_room.assert_not_called()


@pytest.mark.asyncio
async def test_run_pending_syncs_returns_immediately_when_no_flags(sync_service):
    with patch.object(sync_service, "sync_config", new=AsyncMock()) as sync_config, \
         patch.object(sync_service, "sync_thresholds", new=AsyncMock()) as sync_thresholds, \
         patch.object(sync_service, "sync_occupancy", new=AsyncMock()) as sync_occupancy, \
         patch.object(sync_service, "sync_sensor_station_assignments", new=AsyncMock()) as sync_assignments:
        await sync_service.run_pending_syncs(raspberry_id=7)

    sync_config.assert_not_called()
    sync_thresholds.assert_not_called()
    sync_occupancy.assert_not_called()
    sync_assignments.assert_not_called()


@pytest.mark.asyncio
async def test_run_pending_syncs_runs_only_requested_individual_syncs_and_keeps_full_sync_false(sync_service):
    sync_service.pending_updates.thresholds = True
    sync_service.pending_updates.sensor_station_assignments = True

    with patch.object(sync_service, "sync_config", new=AsyncMock()) as sync_config, \
         patch.object(sync_service, "sync_thresholds", new=AsyncMock()) as sync_thresholds, \
         patch.object(sync_service, "sync_occupancy", new=AsyncMock()) as sync_occupancy, \
         patch.object(sync_service, "sync_sensor_station_assignments", new=AsyncMock()) as sync_assignments:
        await sync_service.run_pending_syncs(raspberry_id=7)

    sync_config.assert_not_called()
    sync_thresholds.assert_awaited_once_with(7)
    sync_occupancy.assert_not_called()
    sync_assignments.assert_awaited_once_with(7)
    assert sync_service.pending_updates.full_sync is False


@pytest.mark.asyncio
async def test_run_pending_syncs_runs_all_syncs_when_full_sync_is_requested(sync_service):
    sync_service.pending_updates.full_sync = True

    with patch.object(sync_service, "sync_config", new=AsyncMock()) as sync_config, \
         patch.object(sync_service, "sync_thresholds", new=AsyncMock()) as sync_thresholds, \
         patch.object(sync_service, "sync_occupancy", new=AsyncMock()) as sync_occupancy, \
         patch.object(sync_service, "sync_sensor_station_assignments", new=AsyncMock()) as sync_assignments:
        await sync_service.run_pending_syncs(raspberry_id=7)

    sync_config.assert_awaited_once_with(7)
    sync_thresholds.assert_awaited_once_with(7)
    sync_occupancy.assert_awaited_once_with(7)
    sync_assignments.assert_awaited_once_with(7)
    assert sync_service.pending_updates.full_sync is False


@pytest.mark.asyncio
async def test_run_pending_syncs_config_flag_alone_triggers_config(sync_service):
    sync_service.pending_updates.config = True

    with patch.object(sync_service, "sync_config", new=AsyncMock()) as sync_config, \
         patch.object(sync_service, "sync_thresholds", new=AsyncMock()) as sync_thresholds, \
         patch.object(sync_service, "sync_occupancy", new=AsyncMock()) as sync_occupancy, \
         patch.object(sync_service, "sync_sensor_station_assignments", new=AsyncMock()) as sync_assignments:
        await sync_service.run_pending_syncs(raspberry_id=7)

    sync_config.assert_awaited_once_with(7)
    sync_thresholds.assert_not_called()
    sync_occupancy.assert_not_called()
    sync_assignments.assert_not_called()


@pytest.mark.asyncio
async def test_enqueue_hint_puts_hint_into_queue(sync_service):
    hint = SimpleNamespace(room_id=99)

    await sync_service.enqueue_hint(hint)

    assert sync_service.hint_queue.qsize() == 1
    queued = await sync_service.hint_queue.get()
    assert queued is hint
    sync_service.hint_queue.task_done()


@pytest.mark.asyncio
async def test_hint_worker_forwards_hint_and_marks_task_done(sync_service, arduino_hint_service):
    hint = SimpleNamespace(room_id=12)
    await sync_service.hint_queue.put(hint)

    worker_task = asyncio.create_task(sync_service.hint_worker())
    await asyncio.wait_for(sync_service.hint_queue.join(), timeout=1)

    arduino_hint_service.send_hint.assert_awaited_once_with(hint)
    assert sync_service.hint_queue.qsize() == 0

    worker_task.cancel()
    with pytest.raises(asyncio.CancelledError):
        await worker_task


@pytest.mark.asyncio
async def test_hint_worker_handles_send_exception_and_still_marks_task_done(sync_service, arduino_hint_service):
    hint = SimpleNamespace(room_id=12)
    arduino_hint_service.send_hint = AsyncMock(side_effect=RuntimeError("boom"))
    await sync_service.hint_queue.put(hint)

    worker_task = asyncio.create_task(sync_service.hint_worker())
    await asyncio.wait_for(sync_service.hint_queue.join(), timeout=1)

    arduino_hint_service.send_hint.assert_awaited_once_with(hint)
    assert sync_service.hint_queue.qsize() == 0

    worker_task.cancel()
    with pytest.raises(asyncio.CancelledError):
        await worker_task


def test_request_threshold_sync_sets_flag(sync_service):
    sync_service.request_threshold_sync()
    assert sync_service.pending_updates.thresholds is True


def test_request_occupancy_sync_sets_flag(sync_service):
    sync_service.request_occupancy_sync()
    assert sync_service.pending_updates.occupancy is True


def test_request_config_sync_sets_flag(sync_service):
    sync_service.request_config_sync()
    assert sync_service.pending_updates.config is True


def test_request_sensor_station_assignment_sync_sets_flag(sync_service):
    sync_service.request_sensor_station_assignment_sync()
    assert sync_service.pending_updates.sensor_station_assignments is True


def test_request_full_sync_sets_flag(sync_service):
    sync_service.request_full_sync()
    assert sync_service.pending_updates.full_sync is True


def test_pending_updates_defaults_are_false():
    pending = PendingUpdates()

    assert pending.thresholds is False
    assert pending.occupancy is False
    assert pending.config is False
    assert pending.sensor_station_assignments is False
    assert pending.full_sync is False