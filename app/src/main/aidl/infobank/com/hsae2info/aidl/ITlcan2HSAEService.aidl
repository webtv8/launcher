package infobank.com.hsae2info.aidl;

interface ITlcan2HSAEService {
    int getEngineStatus();
    double getOdometerDuringRunningTime();
    long[] getRunningTimeDuringEngineOn();
    int[] getSpeedAccelDecelList();
    int[] getSpeedDistribution();
}
