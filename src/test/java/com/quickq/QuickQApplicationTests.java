package com.quickq;

import com.quickq.service.QueueService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class QuickQApplicationTests {
    @Test
    void riskLevelsFollowTheRules() {
        assertEquals("Low", QueueService.risk(10));
        assertEquals("Medium", QueueService.risk(11));
        assertEquals("Medium", QueueService.risk(25));
        assertEquals("High", QueueService.risk(26));
    }
}
