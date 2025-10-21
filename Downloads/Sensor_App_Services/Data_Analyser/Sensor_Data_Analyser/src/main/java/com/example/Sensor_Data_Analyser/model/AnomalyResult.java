package com.example.Sensor_Data_Analyser.model;

import lombok.Data;

@Data
public class AnomalyResult {
    private String sensorDataId;
    private boolean isAnomaly;
    private String anomalyReason;

        public void setAnomaly(boolean isAnomaly) {
        this.isAnomaly = isAnomaly;
    }

    public void setAnomalyReason(String anomalyReason) {
        this.anomalyReason = anomalyReason;
    }
}
