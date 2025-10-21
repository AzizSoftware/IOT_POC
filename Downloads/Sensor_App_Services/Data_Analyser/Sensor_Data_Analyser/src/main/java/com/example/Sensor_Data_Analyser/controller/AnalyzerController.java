package com.example.Sensor_Data_Analyser.controller;



import com.example.Sensor_Data_Analyser.model.AnomalyResult;
import com.example.Sensor_Data_Analyser.service.DataAnalyzerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analyze")
public class AnalyzerController {

    @Autowired
    private DataAnalyzerService analyzerService;

    @GetMapping("/all")
    public List<AnomalyResult> getAllAnalysis() {
        return analyzerService.analyzeAllData();
    }

    @GetMapping("/latest")
    public AnomalyResult getLatestAnalysis() {
        return analyzerService.analyzeLatestData();
    }
}