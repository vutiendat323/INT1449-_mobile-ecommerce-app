package com.example.app.Domain.Model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Unit tests for {@link Status} — the client order-status enum must mirror the
 * backend OrderStatus exactly (Ordered/Confirmed/Shipped/Delivered/Cancelled).
 */
public class StatusTest {

    @Test
    public void mapsCanonicalBackendValues() {
        assertEquals(Status.Ordered, Status.fromString("Ordered"));
        assertEquals(Status.Confirmed, Status.fromString("Confirmed"));
        assertEquals(Status.Shipped, Status.fromString("Shipped"));
        assertEquals(Status.Delivered, Status.fromString("Delivered"));
        assertEquals(Status.Cancelled, Status.fromString("Cancelled"));
    }

    @Test
    public void toleratesLegacySingleLCanceled() {
        // Older data may carry the 1-L spelling; it must still resolve to Cancelled.
        assertEquals(Status.Cancelled, Status.fromString("Canceled"));
    }

    @Test
    public void nullAndUnknownFallBackToOrdered() {
        // Previously unknown statuses fell through to a bogus "Returned" value.
        assertEquals(Status.Ordered, Status.fromString(null));
        assertEquals(Status.Ordered, Status.fromString("Whatever"));
        assertEquals(Status.Ordered, Status.fromString(""));
    }

    @Test
    public void hasExactlyFiveCanonicalValues() {
        assertEquals(5, Status.values().length);
    }
}
