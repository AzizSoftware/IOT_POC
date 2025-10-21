package com.example.mqtt_consumer_api.controller;

import com.example.mqtt_consumer_api.model.SensorData;
import com.example.mqtt_consumer_api.repository.SensorDataRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sensor")
public class SensorController {

    @Autowired
    private SensorDataRepository repository;

    @GetMapping("/data")
    public List<SensorData> getAllData() {
        return repository.findAll();
    }

    @GetMapping("/latest")
    public SensorData getLatestData() {
        return repository.findAll().stream()
                .max((a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()))
                .orElse(null);
    }
}