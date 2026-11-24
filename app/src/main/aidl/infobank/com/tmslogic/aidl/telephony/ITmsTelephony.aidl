package infobank.com.tmslogic.aidl.telephony;

import infobank.com.tmslogic.aidl.telephony.ITmsStatusCallback;

interface ITmsTelephony {
    void notifyUserAction(int action, int extra);
    void registerCallback(ITmsStatusCallback callback);
    void unregisterCallback(ITmsStatusCallback callback);
}
