package com.mirageforge.manager.ipc;

import com.mirageforge.manager.ipc.IFlightLogCallback;

/**
 * Privileged AIDL bridge hosted inside libsu RootService.
 * Routes JSON-RPC frames to /data/adb/mirage_forge/.ipc.sock (4-byte LE framed UDS)
 * with transparent fallback to /data/adb/modules/mirage_forge/bin/mirageforge_cli.
 */
interface IMirageBridge {
    String pingDaemon();
    String getDaemonStatus();
    String rpcCall(String method, String paramsJson);
    String execCli(in String[] args, String stdinData);
    void registerLogCallback(IFlightLogCallback callback);
    void unregisterLogCallback(IFlightLogCallback callback);
    void setLogStreamActive(boolean active, String pkgFilter, boolean includeNoise);
    int getServicePid();
    String getTransportMode();
}
