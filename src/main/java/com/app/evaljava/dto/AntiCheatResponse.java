package com.app.evaljava.dto;

import lombok.Data;
import java.time.Instant;

@Data
public class AntiCheatResponse {
    private int focusLostCount;
    private boolean locked;
    private String lockReason;
    private Instant lockedAt;
}
