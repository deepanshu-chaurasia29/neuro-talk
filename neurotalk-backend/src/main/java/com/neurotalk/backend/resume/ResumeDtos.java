package com.neurotalk.backend.resume;

import java.time.Instant;

public final class ResumeDtos {
    private ResumeDtos() {}
    public record ResumeResponse(String id, String fileName, long sizeBytes, Instant uploadedAt,
                                 String extractionStatus, String extractedText) {}
    public record ResumeListItem(String id, String fileName, long sizeBytes, Instant uploadedAt,
                                 String extractionStatus) {}
}
