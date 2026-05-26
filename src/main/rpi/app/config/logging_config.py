"""
Logging configuration for the Raspberry Pi runtime.

This module sets up file and console logging with a shared formatter
and rotating log files.
"""

import logging
from logging.handlers import RotatingFileHandler
from pathlib import Path


def configure_logging(log_level: str, log_file_path: Path) -> None:
    """
    Configures application-wide logging.

    The logger writes to both the console and a rotating log file. The log
    directory is created automatically if it does not yet exist.

    :param log_level: configured log level as a string, e.g. INFO or DEBUG
    :param log_file_path: destination path for the log file
    """
    # Ensure the target log directory exists before the file handler is created.
    log_file_path.parent.mkdir(parents=True, exist_ok=True)

    formatter = logging.Formatter(
        "%(asctime)s | %(levelname)s | %(name)s | %(message)s"
    )

    file_handler = RotatingFileHandler(
        log_file_path,
        maxBytes=2_000_000,
        backupCount=3,
        encoding="utf-8",
    )
    file_handler.setLevel(getattr(logging, log_level.upper(), logging.INFO))
    file_handler.setFormatter(formatter)

    console_handler = logging.StreamHandler()
    console_handler.setLevel(getattr(logging, log_level.upper(), logging.INFO))
    console_handler.setFormatter(formatter)

    root_logger = logging.getLogger()
    root_logger.setLevel(getattr(logging, log_level.upper(), logging.INFO))
    root_logger.handlers.clear()
    root_logger.addHandler(file_handler)
    root_logger.addHandler(console_handler)