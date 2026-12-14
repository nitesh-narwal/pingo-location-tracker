package me.niteshh.pingo;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EtaTest {

    @Test
    public void standingStillHasNoArrivalTime() {
        assertEquals("", Eta.words(1200, 0));
        assertEquals("", Eta.words(1200, 0.5));
    }

    @Test
    public void alreadyThereHasNoArrivalTime() {
        assertEquals("", Eta.words(0, 1.4));
        assertEquals("", Eta.words(-30, 1.4));
    }

    @Test
    public void walkingToAPlace() {
        assertEquals("about 14 min", Eta.words(1200, 1.4));
    }

    @Test
    public void nearlyThere() {
        assertEquals("under a minute", Eta.words(30, 1.5));
    }

    @Test
    public void overAnHour() {
        assertEquals("about 1 h", Eta.words(5040, 1.4));
        assertEquals("about 1 h 20 min", Eta.words(6720, 1.4));
    }

    @Test
    public void tooFarToSay() {
        assertEquals("", Eta.words(20_000, 1.4));
    }
}
