from __future__ import annotations

from unittest.mock import AsyncMock, Mock

import pytest

from app.entrypoints.main import _sync_initial_config_if_needed


@pytest.mark.asyncio
async def test_sync_initial_config_if_needed_returns_immediately_when_already_loaded() -> None:
    sync_service = Mock()
    sync_service.run_pending_syncs = AsyncMock()
    sync_service.has_any_config = Mock()

    runtime_state = {
        "ble_connected": False,
        "backend_ok": True,
        "initial_config_loaded": True,
    }

    await _sync_initial_config_if_needed(
        sync_service=sync_service,
        raspberry_id=1,
        runtime_state=runtime_state,
    )

    sync_service.run_pending_syncs.assert_not_awaited()
    sync_service.has_any_config.assert_not_called()
    assert runtime_state["initial_config_loaded"] is True


@pytest.mark.asyncio
async def test_sync_initial_config_if_needed_sets_flag_when_config_becomes_available() -> None:
    sync_service = Mock()
    sync_service.run_pending_syncs = AsyncMock()
    sync_service.has_any_config = Mock(return_value=True)

    runtime_state = {
        "ble_connected": False,
        "backend_ok": True,
        "initial_config_loaded": False,
    }

    await _sync_initial_config_if_needed(
        sync_service=sync_service,
        raspberry_id=1,
        runtime_state=runtime_state,
    )

    sync_service.run_pending_syncs.assert_awaited_once_with(1)
    sync_service.has_any_config.assert_called_once_with()
    assert runtime_state["initial_config_loaded"] is True


@pytest.mark.asyncio
async def test_sync_initial_config_if_needed_keeps_flag_false_when_config_is_still_missing() -> None:
    sync_service = Mock()
    sync_service.run_pending_syncs = AsyncMock()
    sync_service.has_any_config = Mock(return_value=False)

    runtime_state = {
        "ble_connected": False,
        "backend_ok": True,
        "initial_config_loaded": False,
    }

    await _sync_initial_config_if_needed(
        sync_service=sync_service,
        raspberry_id=1,
        runtime_state=runtime_state,
    )

    sync_service.run_pending_syncs.assert_awaited_once_with(1)
    sync_service.has_any_config.assert_called_once_with()
    assert runtime_state["initial_config_loaded"] is False


@pytest.mark.asyncio
async def test_sync_initial_config_if_needed_propagates_run_pending_syncs_exception() -> None:
    sync_service = Mock()
    sync_service.run_pending_syncs = AsyncMock(side_effect=RuntimeError("sync failed"))
    sync_service.has_any_config = Mock()

    runtime_state = {
        "ble_connected": False,
        "backend_ok": True,
        "initial_config_loaded": False,
    }

    with pytest.raises(RuntimeError, match="sync failed"):
        await _sync_initial_config_if_needed(
            sync_service=sync_service,
            raspberry_id=1,
            runtime_state=runtime_state,
        )

    sync_service.run_pending_syncs.assert_awaited_once_with(1)
    sync_service.has_any_config.assert_not_called()
    assert runtime_state["initial_config_loaded"] is False