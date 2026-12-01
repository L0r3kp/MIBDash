package org.dsi.ifc.carvehiclestates;
/* Compile-time stand-in. Never packaged. */
public interface DSICarVehicleStatesListener extends org.dsi.ifc.base.DSIListener {
    void updateOilLevelViewOption(org.dsi.ifc.global.CarViewOption a0, int a1);
    void updateOilLevelData(org.dsi.ifc.carvehiclestates.OilLevelData a0, int a1);
    void updateVINViewOption(org.dsi.ifc.global.CarViewOption a0, int a1);
    void updateVINData(java.lang.String a0, int a1);
    void updateKeyViewOption(org.dsi.ifc.global.CarViewOption a0, int a1);
    void updateKeyData(org.dsi.ifc.carvehiclestates.KeyData a0, int a1);
    void updateDrvSchoolSystem(boolean a0, int a1);
    void updateVehicleInfoViewOptions(org.dsi.ifc.carvehiclestates.VehicleInfoViewOptions a0, int a1);
    void updateDynamicVehicleInfoHighFrequentViewOptions(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoHighFrequentViewOptions a0, int a1);
    void updateDynamicVehicleInfoMidFrequentViewOptions(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoMidFrequentViewOptions a0, int a1);
    void updateDynamicVehicleInfoHighFrequent(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoHighFrequent a0, int a1);
    void updateDynamicVehicleInfoMidFrequent(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoMidFrequent a0, int a1);
    void updateSemiStaticVehicleDataViewOptions(org.dsi.ifc.carvehiclestates.SemiStaticDataViewOptions a0, int a1);
    void updateSemiStaticVehicleData(org.dsi.ifc.carvehiclestates.SemiStaticVehicleData a0, int a1);
    void updateDynamicVehicleInfoSCR(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoSCR a0, int a1);
}
