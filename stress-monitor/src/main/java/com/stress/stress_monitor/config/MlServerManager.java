package com.stress.stress_monitor.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
public class MlServerManager {

    private static final Logger log = LoggerFactory.getLogger(MlServerManager.class);

    @Value("${ml.server.port:5000}")
    private int mlPort;

    @Value("${ml.server.script.path:MachineLearning/predict_api.py}")
    private String scriptPath;

    private Process mlProcess;

    @PostConstruct
    public void startMlServer() {
        try {
            // Obține directorul de lucru al aplicației (rădăcina proiectului)
            Path projectRoot = Paths.get(System.getProperty("user.dir"));
            Path scriptAbsolutePath = projectRoot.resolve(scriptPath).normalize();

            File scriptFile = scriptAbsolutePath.toFile();
            if (!scriptFile.exists()) {
                log.error("Scriptul ML nu a fost găsit la calea: {}", scriptAbsolutePath);
                return;
            }

            log.info("Pornire server ML din: {}", scriptAbsolutePath);

            // Construiește comanda: python <script> --port <port>
            ProcessBuilder pb = new ProcessBuilder(
                    "python", scriptAbsolutePath.toString(), "--port", String.valueOf(mlPort)
            );
            pb.directory(projectRoot.toFile());
            pb.redirectErrorStream(true); // unește output-ul de eroare cu cel normal

            mlProcess = pb.start();

            // Citește output-ul într-un thread separat pentru a nu bloca
            Thread outputReader = new Thread(() -> {
                try (InputStream is = mlProcess.getInputStream()) {
                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = is.read(buffer)) != -1) {
                        String output = new String(buffer, 0, len);
                        log.info("[ML] {}", output.trim());
                    }
                } catch (IOException e) {
                    log.warn("Eroare la citirea output-ului ML", e);
                }
            });
            outputReader.setDaemon(true);
            outputReader.start();

            // Așteaptă puțin pentru ca serverul să pornească (optional)
            Thread.sleep(3000);
            log.info("Server ML pornit pe portul {}", mlPort);
        } catch (Exception e) {
            log.error("Nu s-a putut porni serverul ML", e);
        }
    }

    @PreDestroy
    public void stopMlServer() {
        if (mlProcess != null && mlProcess.isAlive()) {
            log.info("Oprire server ML...");
            mlProcess.destroy();
            try {
                mlProcess.waitFor();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            log.info("Server ML oprit.");
        }
    }
}