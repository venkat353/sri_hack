package com.ecommerce.core.logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class AuditLogger {
    private static final AuditLogger INSTANCE = new AuditLogger();
    private final List<String> logs = new CopyOnWriteArrayList<>();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AuditLogger() {
    }

    public static AuditLogger getInstance() {
        return INSTANCE;
    }

    public void log(String message) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String formattedMessage = String.format("[%s] %s", timestamp, message);
        logs.add(formattedMessage);

        // Print to console to simulate append-only log output
        // System.out.println("AUDIT LOG: " + formattedMessage);
    }

    public List<String> getLogs() {
        return logs; // Returns immutable view of logs in a real scenario, CopyOnWriteArrayList gives
                     // safe iterators
    }

    public void printLogs() {
        System.out.println("====== AUDIT LOGS ======");
        for (String log : logs) {
            System.out.println(log);
        }
        System.out.println("========================");
    }
}
