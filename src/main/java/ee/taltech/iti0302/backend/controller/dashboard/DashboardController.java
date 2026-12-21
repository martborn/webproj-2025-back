package ee.taltech.iti0302.backend.controller.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import ee.taltech.iti0302.backend.dto.dashboard.DashboardStatsDto;
import ee.taltech.iti0302.backend.service.dashboard.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("api/dashboard")
@Slf4j
public class DashboardController {
    private final DashboardService dashboardService;
    private final ObjectMapper objectMapper;

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    private String prevMessage;

    public DashboardController(DashboardService dashboardService, ObjectMapper objectMapper) {
        this.dashboardService = dashboardService;
        this.objectMapper = objectMapper;

        // start sending updates every 5 s
        startPeriodicUpdates();
    }

    @Operation(
            summary = "Stream dashboard stats by SSE",
            description = "Opens SSE connections and sends stats to the users."
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamDashboard() {
        // create emitter with 1-hour timeout
        SseEmitter emitter = new SseEmitter(3600000L);

        log.info("New SSE connection established. Active connections: {}", emitters.size() + 1);

        emitters.add(emitter);

        sendInitialData(emitter);

        // remove emitter when client disconnects
        emitter.onCompletion(() -> {
            log.info("SSE connection completed. Remaining: {}", emitters.size() - 1);
            prevMessage = "SSE connection completed";
            emitters.remove(emitter);
        });

        emitter.onTimeout(() -> {
            log.warn("SSE connection timeout. Remaining: {}", emitters.size() - 1);
            prevMessage = "SSE connection timeout. Remaining: " + emitters.size();
            emitters.remove(emitter);
        });

        emitter.onError(error -> {
            log.error("SSE connection error: {}", error.getMessage());
            prevMessage = "SSE connection error";
            emitters.remove(emitter);
        });

        return emitter;
    }

    private void sendInitialData(SseEmitter emitter) {
        try {
            DashboardStatsDto stats = dashboardService.getCurrentStats();
            String jsonData = objectMapper.writeValueAsString(stats);

            emitter.send(SseEmitter.event()
                    .name("dashboard-update")
                    .data(jsonData));

            log.debug("Sent initial data to new connection");
            prevMessage = "Sent initial data to new connection";
        } catch (IOException e) {
            log.error("Error sending initial data", e);
            prevMessage = "Error sending initial data";
            emitters.remove(emitter);
        }
    }

    private void startPeriodicUpdates() {
        final String message = "No active connections, skipping update";
        scheduler.scheduleAtFixedRate(() -> {
            if (emitters.isEmpty() && !Objects.equals(prevMessage, message)) {
                log.debug(message);
                prevMessage = message;
                return;
            }

            try {
                // get fresh data from service
                DashboardStatsDto stats = dashboardService.getCurrentStats();
                String jsonData = objectMapper.writeValueAsString(stats);

                log.debug("Broadcasting update to {} clients", emitters.size());
                prevMessage = "Broadcasting update to {} clients";

                // send to all connected clients
                emitters.forEach(emitter -> {
                    try {
                        emitter.send(SseEmitter.event()
                                .name("dashboard-update")
                                .data(jsonData));
                    } catch (IOException e) {
                        log.error("Error sending update to client, removing emitter", e);
                        prevMessage = "Error sending update to client, removing emitter";
                        emitters.remove(emitter);
                    }
                });
            } catch (Exception e) {
                log.error("Error generating dashboard update", e);
                prevMessage = "Error generating dashboard update";
            }
        }, 5, 5, TimeUnit.SECONDS); // initial delay 5 repeat every 5
    }

    @Operation(
            summary = "Get current dashboard stats",
            description = "Returns currents statistic for dashboard, only for testing was made."
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @GetMapping("/stats")
    public DashboardStatsDto getCurrentStats() {
        log.debug("REST request for current dashboard stats");
        return dashboardService.getCurrentStats();
    }

    @Operation(
            summary = "Check for SSE",
            description = "Just developing stuff, not for usage, whatever"
    )
    @ApiResponse(responseCode = "200", description = "SSE IS ALIVE")
    @GetMapping("/health")
    public String health() {
        return String.format("Dashboard SSE service running. Active connections: %d", emitters.size());
    }

    @PreDestroy
    public void cleanup() {
        log.info("Shutting down dashboard SSE service");
        scheduler.shutdown();
        emitters.forEach(emitter -> {
            try {
                emitter.complete();
            } catch (Exception e) {
                log.error("Error completing emitter", e);
            }
        });
        emitters.clear();
    }
}
