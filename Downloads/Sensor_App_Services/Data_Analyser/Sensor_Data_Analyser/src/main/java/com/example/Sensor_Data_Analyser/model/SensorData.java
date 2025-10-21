package com.example.Sensor_Data_Analyser.model; // Adjust to your package

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "sensor_data")
public class SensorData {
    @Id
    private String id;
    private long timestamp;
    private Double value; // For ECG or PPG
    private Integer heartRate; // For heart rate
    private String unit;
    private Boolean arrhythmiaFlag;
    private String status;
    private Acceleration acceleration;
    private String patientUuid; // New field for patient UUID

    @Data
    public static class Acceleration {
        private Double x;
        private Double y;
        private Double z;
    }
}