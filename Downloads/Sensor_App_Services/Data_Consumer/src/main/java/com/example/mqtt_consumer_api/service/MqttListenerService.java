package com.example.mqtt_consumer_api.service;

import com.example.mqtt_consumer_api.model.SensorData;
import com.example.mqtt_consumer_api.repository.SensorDataRepository;
import org.eclipse.paho.client.mqttv3.IMqttMessageListener;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.json.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

@Service
public class MqttListenerService implements IMqttMessageListener, ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(MqttListenerService.class);

    @Autowired
    private MqttClient mqttClient;

    @Autowired
    private SensorDataRepository repository;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        mqttClient.subscribe("/health/data", 1, this);
        logger.info("Subscribed to /health/data");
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
            data.setHeartRate(json.getInt("ppg")); // Assuming ppg is heart rate in bpm
            data.setUnit("bpm");
        }
        if (json.has("ecg") && json.getJSONArray("ecg").length() > 0) {
            double ecgValue = json.getJSONArray("ecg").getDouble(0); // Use first value
            data.setValue(ecgValue);
            data.setUnit("mV"); // Assuming ECG is in millivolts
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
            data.setPatientUuid(json.getString("patient_uuid")); // Add patient_uuid field
        }

        // Handle original format (heart_rate, value, acceleration with x/y/z) for backward compatibility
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
        repository.save(data);
        logger.info("Saved data to MongoDB: {}", data);
    }
}