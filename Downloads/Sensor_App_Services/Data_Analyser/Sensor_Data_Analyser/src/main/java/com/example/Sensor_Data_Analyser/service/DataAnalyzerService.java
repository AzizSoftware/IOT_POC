package com.example.Sensor_Data_Analyser.service;

import com.example.Sensor_Data_Analyser.model.AnomalyResult;
import com.example.Sensor_Data_Analyser.model.SensorData;
import com.example.Sensor_Data_Analyser.repository.SensorDataRepository;
import org.eclipse.paho.client.mqttv3.IMqttMessageListener;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DataAnalyzerService implements IMqttMessageListener, ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataAnalyzerService.class);

    @Autowired
    private SensorDataRepository repository;

    @Autowired
    private MqttClient mqttClient; // Injected via configuration (see below)

    private static final int HEART_RATE_MIN = 60;
    private static final int HEART_RATE_MAX = 100;
    private static final double VALUE_MIN = -0.1;
    private static final double VALUE_MAX = 1.0;
    private static final double ACCEL_MIN = -10.0;
    private static final double ACCEL_MAX = 10.0;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        mqttClient.subscribe("/health/data", 1, this);
        logger.info("Subscribed to /health/data for analysis");
    }

    @Override
    public void messageArrived(String topic, org.eclipse.paho.client.mqttv3.MqttMessage message) throws Exception {
        String payload = new String(message.getPayload());
        logger.info("Received message on {}: {}", topic, payload);

        // Parse JSON
        JSONObject json = new JSONObject(payload);
        SensorData data = new SensorData();
        data.setTimestamp(json.getLong("timestamp"));

        // Handle new format (ecg, ppg, accel, patient_uuid)
        if (json.has("ppg")) {
            data.setHeartRate(json.getInt("ppg"));
            data.setUnit("bpm");
        }
        if (json.has("ecg") && json.getJSONArray("ecg").length() > 0) {
            JSONArray ecgArray = json.getJSONArray("ecg");
            data.setValue(ecgArray.getDouble(0));
            data.setUnit("mV");
        }
        if (json.has("accel") && json.getJSONArray("accel").length() >= 3) {
            JSONArray accelArray = json.getJSONArray("accel");
            SensorData.Acceleration acceleration = new SensorData.Acceleration();
            acceleration.setX(accelArray.getDouble(0));
            acceleration.setY(accelArray.getDouble(1));
            acceleration.setZ(accelArray.getDouble(2));
            data.setAcceleration(acceleration);
            data.setUnit("m/s²");
        }
        if (json.has("patient_uuid")) {
            data.setPatientUuid(json.getString("patient_uuid"));
        }

        // Handle original format (heart_rate, value, acceleration with x/y/z)
        if (json.has("heart_rate")) {
            data.setHeartRate(json.getInt("heart_rate"));
            data.setStatus(json.optString("status", "unknown"));
            data.setUnit(json.optString("unit", "bpm"));
        } else if (json.has("value") && json.has("arrhythmia_flag")) {
            data.setValue(json.getDouble("value"));
            data.setArrhythmiaFlag(json.getBoolean("arrhythmia_flag"));
            data.setUnit(json.optString("unit", "mV"));
        } else if (json.has("value") && !json.has("arrhythmia_flag")) {
            data.setValue(json.getDouble("value"));
            data.setUnit(json.optString("unit", "au"));
        } else if (json.has("acceleration")) {
            JSONObject accel = json.getJSONObject("acceleration");
            SensorData.Acceleration acceleration = new SensorData.Acceleration();
            acceleration.setX(accel.getDouble("x"));
            acceleration.setY(accel.getDouble("y"));
            acceleration.setZ(accel.getDouble("z"));
            data.setAcceleration(acceleration);
            data.setUnit(json.optString("unit", "m/s²"));
        }

        // Save to MongoDB
        data.setId(UUID.randomUUID().toString()); // Generate a unique ID if not present
        repository.save(data);
        logger.info("Saved data to MongoDB: {}", data);

        // Perform and log anomaly analysis immediately
        AnomalyResult result = analyzeSingleData(data);
        logger.info("Anomaly analysis result for ID {}: isAnomaly={}, reason={}", data.getId(), result.isAnomaly(), result.getAnomalyReason());
    }

    public List<AnomalyResult> analyzeAllData() {
        List<SensorData> data = repository.findAll();
        return data.stream().map(this::analyzeSingleData).collect(Collectors.toList());
    }

    public AnomalyResult analyzeLatestData() {
        return repository.findAll().stream()
                .max((a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()))
                .map(this::analyzeSingleData)
                .orElse(null);
    }

    private AnomalyResult analyzeSingleData(SensorData data) {
        AnomalyResult result = new AnomalyResult();
        result.setSensorDataId(data.getId());

        if (data.getHeartRate() != null) {
            if (data.getHeartRate() < HEART_RATE_MIN || data.getHeartRate() > HEART_RATE_MAX) {
                result.setAnomaly(true);
                result.setAnomalyReason("Heart rate " + data.getHeartRate() + " bpm is outside " + HEART_RATE_MIN + "-" + HEART_RATE_MAX + " bpm");
                return result;
            }
        }

        if (data.getValue() != null) {
            if (data.getValue() < VALUE_MIN || data.getValue() > VALUE_MAX) {
                result.setAnomaly(true);
                result.setAnomalyReason("Value " + data.getValue() + " " + data.getUnit() + " is outside " + VALUE_MIN + "-" + VALUE_MAX);
                return result;
            }
        }

        if (data.getAcceleration() != null) {
            if (data.getAcceleration().getX() < ACCEL_MIN || data.getAcceleration().getX() > ACCEL_MAX ||
                data.getAcceleration().getY() < ACCEL_MIN || data.getAcceleration().getY() > ACCEL_MAX ||
                data.getAcceleration().getZ() < ACCEL_MIN || data.getAcceleration().getZ() > ACCEL_MAX) {
                result.setAnomaly(true);
                result.setAnomalyReason("Acceleration (" + data.getAcceleration().getX() + ", " + data.getAcceleration().getY() + ", " + data.getAcceleration().getZ() + ") m/s² is outside " + ACCEL_MIN + "-" + ACCEL_MAX);
                return result;
            }
        }

        result.setAnomaly(false);
        result.setAnomalyReason("No anomaly detected");
        return result;
    }
}