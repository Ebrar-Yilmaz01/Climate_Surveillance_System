package at.qe.skeleton.model;

/**
 * Enumeration of operational states for edge devices in the system.
 */
public enum DeviceStatus {

    /**
     * The device is reachable and operating normally.
     */
    ONLINE,

    /**
     * The device is currently unreachable or switched off.
     */
    OFFLINE,

    /**
     * The device is reachable but reports reduced functionality.
     */
    DEGRADED
}

