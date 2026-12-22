package com.brandimpact;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ScoringTest {
    @Test void weightedScore(){assertEquals(64.2, DemoReport.CURRENT.overall().orElseThrow(), .001);}
    @Test void missingIsNotZero(){assertTrue(Scoring.score(10,0,0,0,0,0,0,0,0).overall().isEmpty());}
    @Test void negativeGrowthClamps(){assertEquals(0, Scoring.score(10,100,1,0,100,100,90,100,90).growth().orElseThrow());}
    @Test void recommendationsNeedEnoughEvidence(){
        assertTrue(DemoReport.actions(.024,.031,2,3600,1200).isEmpty());
        assertEquals(2,DemoReport.actions(.024,.031,3,3600,1200).size());
        assertTrue(DemoReport.actions(.032,.031,3,1300,1200).isEmpty());
    }
}
