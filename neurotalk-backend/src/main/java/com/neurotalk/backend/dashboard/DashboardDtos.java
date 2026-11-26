package com.neurotalk.backend.dashboard;

import java.time.Instant;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}
    public record TrendPoint(String sessionId, Instant date, Double contentScore, Double pace) {}
    public record SummaryResponse(long totalSessions, long completedSessions, List<TrendPoint> trend) {}
}
