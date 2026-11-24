package com.baidu.mapauto;

import android.view.Surface;
import android.view.MotionEvent;
import com.baidu.mapauto.IRemoteRenderCallback;

interface IRemoteRenderInterface {
    boolean getNavitState(String tag);
    boolean isTagValid(String tag);
    void onSurfaceChanged(String tag1, String tag2, int w, int h, int format);
    void onSurfaceCreated(String tag1, in Surface surface);
    void onSurfaceDestroyed(String tag1, String tag2);
    void onTouchEvent(String tag, in MotionEvent event);
    void registerCallback(String tag, IRemoteRenderCallback callback);
    void unRegisterCallback(String tag, IRemoteRenderCallback callback);
}
