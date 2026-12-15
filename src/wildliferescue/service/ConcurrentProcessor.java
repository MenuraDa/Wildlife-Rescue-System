// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.service;

import wildliferescue.exception.FileOperationException;
import wildliferescue.exception.RescueSystemException;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

// Runs tasks on a thread pool
public class ConcurrentProcessor {
    private static final int THREAD_COUNT = 4;
    private final IncidentManager manager;

    public ConcurrentProcessor(IncidentManager manager) {
        this.manager = manager;
    }

    // Runs all tasks and collects results
    private <T> List<T> runAll(List<Callable<T>> tasks) {
        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
        List<T> results = new ArrayList<>();
        try {
            List<Future<T>> futures = pool.invokeAll(tasks);
            for (Future<T> f : futures) {
                results.add(f.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            results.add(null);
        } finally {
            pool.shutdown();
            try {
                pool.awaitTermination(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return results;
    }

    // Load incidents concurrently
    public List<String> loadIncidentsConcurrently() throws FileOperationException {
        FileManager files = manager.getFileManager();
        List<String> lines = files.readDataLines(files.getIncidentFile());
        Map<String, RescueTeam> teamMap = manager.getTeamMap();
        List<Callable<String>> tasks = new ArrayList<>();
        for (String line : lines) {
            tasks.add(() -> {
                try {
                    RescueIncident incident = files.parseIncident(line, teamMap);
                    manager.addIncident(incident);
                    return null;  // null = ok
                } catch (RescueSystemException | RuntimeException e) {
                    return "Skipped line - " + e.getMessage();
                }
            });
        }
        List<String> problems = new ArrayList<>();
        for (String r : runAll(tasks)) {
            if (r != null) {
                problems.add(r);
            }
        }
        return problems;
    }

    // Process incoming reports concurrently
    public List<String> processIncomingReports() throws FileOperationException {
        FileManager files = manager.getFileManager();
        List<String> lines = files.readDataLines(files.getIncomingFile());
        List<Callable<String>> tasks = new ArrayList<>();
        for (int n = 0; n < lines.size(); n++) {
            final String line = lines.get(n);
            final int lineNo = n + 2;
            tasks.add(() -> {
                String thread = Thread.currentThread().getName();
                try {
                    RescueIncident i = manager.reportFromCsvLine(line);
                    return String.format("[%s] line %d -> %s created, %s (%d)", thread, lineNo,
                            i.getIncidentId(), i.getPriorityLevel(), i.getPriorityScore());
                } catch (RescueSystemException | RuntimeException e) {
                    return String.format("[%s] line %d REJECTED: %s", thread, lineNo, e.getMessage());
                }
            });
        }
        List<String> results = runAll(tasks);
        if (!lines.isEmpty()) {
            files.archiveIncomingFile();
        }
        return results;
    }

    // Recalculate priorities concurrently
    public List<String> recalculatePriorities(List<RescueIncident> incidents) throws FileOperationException {
        PriorityCalculator calculator = manager.getPriorityCalculator();
        List<Callable<String>> tasks = new ArrayList<>();
        for (RescueIncident incident : incidents) {
            tasks.add(() -> {
                try {
                    calculator.assess(incident);
                    return String.format("[%s] %s -> %s (%d)", Thread.currentThread().getName(),
                            incident.getIncidentId(), incident.getPriorityLevel(), incident.getPriorityScore());
                } catch (RescueSystemException e) {
                    return incident.getIncidentId() + " failed: " + e.getMessage();
                }
            });
        }
        List<String> results = runAll(tasks);
        manager.saveIncidents();
        return results;
    }

    // Find teams for pending incidents concurrently
    public List<String> findTeamsForPending() {
        List<RescueIncident> pending = new ArrayList<>(manager.getPendingQueue());
        Collections.sort(pending);
        List<Callable<String>> tasks = new ArrayList<>();
        for (RescueIncident incident : pending) {
            tasks.add(() -> {
                List<RescueTeam> found = manager.searchAvailableTeams(incident);
                List<String> ids = new ArrayList<>();
                for (RescueTeam t : found) {
                    ids.add(t.getTeamId());
                }
                return String.format("[%s] %s (%s) -> %s", Thread.currentThread().getName(),
                        incident.getIncidentId(), incident.getPriorityLevel(),
                        ids.isEmpty() ? "no suitable team - stays PENDING" : "suitable: " + ids);
            });
        }
        return runAll(tasks);
    }
}
