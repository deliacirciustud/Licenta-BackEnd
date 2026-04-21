package com.stress.stress_monitor.service;

import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.repository.SensorReadingRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SensorService {

    private final SensorReadingRepository repository;

    public SensorService(SensorReadingRepository repository) {
        this.repository = repository;
    }

    public SensorReading save(SensorReading reading) {
        reading.setTimestamp(LocalDateTime.now());
        return repository.save(reading);
    }

    public List<SensorReading> getAll() {
        return repository.findAll();
    }
}