package infobank.com.hsae2info.aidl;

interface ITlcan2HSAEService {
    int getEngineStatus();
    int[] getSpeedDistribution();
    int[] getSpeedAccelDecelList();
    double getOdometerDuringRunningTime();
    long[] getRunningTimeDuringEngineOn();
}
