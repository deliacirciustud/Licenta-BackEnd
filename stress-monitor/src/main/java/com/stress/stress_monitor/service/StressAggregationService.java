package com.stress.stress_monitor.service;

import com.stress.stress_monitor.model.DailyStressSummary;
import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.repository.DailyStressSummaryRepository;
import com.stress.stress_monitor.repository.SensorReadingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

@Service
public class StressAggregationService {

    private final DailyStressSummaryRepository summaryRepository;
    private final SensorReadingRepository readingRepository;

    public StressAggregationService(DailyStressSummaryRepository summaryRepository,
                                    SensorReadingRepository readingRepository) {
        this.summaryRepository = summaryRepository;
        this.readingRepository = readingRepository;
    }

    /**
     * Calculează nivelul de stres dintr-o citire.
     * Formula exemplu: stres = (bpm - 60)/60 * 100 + (gsr - 2)/18 * 100, clampat între 0 și 100.
     */
    private int computeStressLevel(SensorReading reading) {
        double bpmFactor = Math.min(Math.max((reading.getBpm() - 60) / 60.0, 0), 1);
        double gsrFactor = Math.min(Math.max((reading.getGsr() - 2) / 18.0, 0), 1);
        int stress = (int) ((bpmFactor * 50) + (gsrFactor * 50));
        return Math.min(100, Math.max(0, stress));
    }

    /**
     * Actualizează rezumatul zilnic pentru o citire nouă.
     * Se apelează după salvarea fiecărui SensorReading.
     */
    @Transactional
    public void updateForReading(SensorReading reading) {
        User user = reading.getUser();
        LocalDate date = reading.getTimestamp().toLocalDate();
        DailyStressSummary summary = summaryRepository.findByUserAndDate(user, date)
                .orElseGet(() -> {
                    DailyStressSummary newSummary = new DailyStressSummary();
                    newSummary.setUser(user);
                    newSummary.setDate(date);
                    newSummary.setStressEventCount(0);
                    newSummary.setTotalRecoveryMinutes(0);
                    return newSummary;
                });

        int stress = computeStressLevel(reading);

        // Actualizează media (se poate stoca și suma totală și numărul de citiri, dar simplificat)
        // Pentru o soluție mai precisă, am putea stoca suma stresurilor și count-ul în DailyStressSummary.
        // Vom folosi o abordare incrementală: dacă avgStressLevel este null, îl setăm; altfel, media nouă.
        if (summary.getAvgStressLevel() == null) {
            summary.setAvgStressLevel(stress);
        } else {
            int currentSum = summary.getAvgStressLevel() * getApproximateCount(reading, summary); // Nu e perfect. Vom folosi o altă metodă.
            // Mai bine adăugăm câmpuri totalStress și readingCount în entitate.
            // Pentru simplitate acum, refacem media din toate citirile zilei.
            recalcDailyStats(summary, date);
            return;
        }

        // Peak stress
        if (summary.getPeakStressLevel() == null || stress > summary.getPeakStressLevel()) {
            summary.setPeakStressLevel(stress);
            summary.setPeakTime(reading.getTimestamp().toLocalTime());
        }

        // Detectare eveniment de stres și recuperare
        // Vom implementa separat o logică simplă: dacă stresul > 70 și evenimentul nu este deja activ, îl pornim.
        // Dar pentru simplitate, aici doar actualizăm câmpurile existente.
        // Cel mai bine este să avem o metodă separată care rulează noaptea pentru a agrega toate citirile zilei.

        summaryRepository.save(summary);
    }

    /**
     * Recalculează toate statisticile pentru o anumită zi pe baza tuturor citirilor.
     * Această metodă poate fi apelată periodic (de exemplu, noaptea) sau după fiecare citire.
     */
    @Transactional
    public void recalcDailyStats(DailyStressSummary summary, LocalDate date) {
        User user = summary.getUser();
        var readings = readingRepository.findByUserAndTimestampBetween(user, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        if (readings.isEmpty()) return;

        int totalStress = 0;
        int maxStress = 0;
        LocalTime peakTime = null;
        int stressEvents = 0;
        int totalRecoveryMinutes = 0;

        // Logica pentru detectare evenimente și recuperare
        boolean inEvent = false;
        LocalTime eventStart = null;

        for (SensorReading r : readings) {
            int s = computeStressLevel(r);
            totalStress += s;
            if (s > maxStress) {
                maxStress = s;
                peakTime = r.getTimestamp().toLocalTime();
            }
            // Detectare eveniment (stres > 70)
            if (s > 70 && !inEvent) {
                inEvent = true;
                eventStart = r.getTimestamp().toLocalTime();
                stressEvents++;
            } else if (s <= 45 && inEvent) {
                // Recuperare: evenimentul s-a terminat
                inEvent = false;
                int recoveryMinutes = (int) (java.time.Duration.between(eventStart, r.getTimestamp().toLocalTime()).toMinutes());
                totalRecoveryMinutes += recoveryMinutes;
            }
        }
        // Dacă evenimentul se termină după ultima citire (nu s-a înregistrat scăderea), ignorăm.

        int avgStress = totalStress / readings.size();

        summary.setAvgStressLevel(avgStress);
        summary.setPeakStressLevel(maxStress);
        summary.setPeakTime(peakTime);
        summary.setStressEventCount(stressEvents);
        summary.setTotalRecoveryMinutes(totalRecoveryMinutes);

        summaryRepository.save(summary);
    }

    private int getApproximateCount(SensorReading reading, DailyStressSummary summary) {
        // placeholder - în realitate ar trebui să avem un câmp count.
        return 1;
    }
}