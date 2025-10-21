package com.example.Sensor_Data_Analyser.repository;



import com.example.Sensor_Data_Analyser.model.SensorData;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SensorDataRepository extends MongoRepository<SensorData, String> {
}