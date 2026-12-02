package com.baidu.mapauto;

interface IRemoteRenderCallback {
    void onFirstFrameReady(String tag);
    void onNavitStateChange(boolean state);
}
