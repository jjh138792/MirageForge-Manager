package com.mirageforge.manager.ipc;

/**
 * Asynchronous oneway AIDL callback for streaming Flight Recorder events
 * from the privileged RootService process back to the UI process.
 */
oneway interface IFlightLogCallback {
    void onFlightEvent(String eventJson);
    void onStreamStateChanged(boolean streaming, String detail);
}
