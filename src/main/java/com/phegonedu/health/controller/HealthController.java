package com.phegonedu.health.controller;

import com.phegonedu.response.Response;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @Autowired
    private DataSource dataSource;

    @GetMapping("/db/pool-stats")
    public Map<String, Object> getPoolStats() {
        HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
        HikariPoolMXBean pool = hikariDataSource.getHikariPoolMXBean();

        Map<String, Object> stats = new HashMap<>();
        stats.put("activeConnections", pool.getActiveConnections());
        stats.put("idleConnections", pool.getIdleConnections());
        stats.put("threadsAwaitingConnection", pool.getThreadsAwaitingConnection());
        stats.put("totalConnections", pool.getTotalConnections());

        return stats;
    }

    @GetMapping("/check")
    public ResponseEntity<Response<?>> isServiceWorking() {

        return ResponseEntity.ok(Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Api is working fine")
                .build());
    }
}