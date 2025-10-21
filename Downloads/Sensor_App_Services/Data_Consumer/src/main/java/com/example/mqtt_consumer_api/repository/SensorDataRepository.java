package com.example.mqtt_consumer_api.repository;

import com.example.mqtt_consumer_api.model.SensorData;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SensorDataRepository extends MongoRepository<SensorData, String> {
}