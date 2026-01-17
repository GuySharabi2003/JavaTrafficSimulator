package sim.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SimTrafficLightTest {

    @Test
    void exposesIdPhaseAndToString() {
        SimTrafficLight tls = new SimTrafficLight("tls-1", "GrGr");

        assertEquals("tls-1", tls.getId());
        assertEquals("GrGr", tls.getCurrentPhase());
        assertEquals("SimTrafficLight{id='tls-1', phase='GrGr'}", tls.toString());
    }
}
