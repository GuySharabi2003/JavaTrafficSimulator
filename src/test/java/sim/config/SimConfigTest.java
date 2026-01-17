package sim.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimConfigTest {

    @Test
    void clampUpdatePeriodsToMinimum() {
        SimConfig config = new SimConfig();

        config.setNextTlsInfoUpdatePeriod(0);
        assertEquals(1, config.getNextTlsInfoUpdatePeriod());

        config.setVehicleColorUpdatePeriod(-5);
        assertEquals(1, config.getVehicleColorUpdatePeriod());

        config.setEmissionUpdatePeriodTicks(0);
        assertEquals(1, config.getEmissionUpdatePeriodTicks());

        config.setDashboardRefreshPeriodTicks(0);
        assertEquals(1, config.getDashboardRefreshPeriodTicks());

        config.setDashboardTopRefreshPeriodTicks(-1);
        assertEquals(1, config.getDashboardTopRefreshPeriodTicks());

        config.setDashboardMidRefreshPeriodTicks(-2);
        assertEquals(1, config.getDashboardMidRefreshPeriodTicks());

        config.setDashboardBottomRefreshPeriodTicks(-3);
        assertEquals(1, config.getDashboardBottomRefreshPeriodTicks());
    }

    @Test
    void adjustTickSleepMillisClampsAtMinimum() {
        SimConfig config = new SimConfig();
        config.setTickSleepMillis(500);

        boolean ok = config.adjustTickSleepMillis(false, 300);
        assertFalse(ok);
        assertEquals(300, config.getTickSleepMillis());

        ok = config.adjustTickSleepMillis(true, 200);
        assertTrue(ok);
        assertEquals(500, config.getTickSleepMillis());
    }

    @Test
    void adjustTickSleepMillisFixedClampsAtMinimum() {
        SimConfig config = new SimConfig();

        boolean ok = config.adjustTickSleepMillisFixed(100);
        assertFalse(ok);
        assertEquals(300, config.getTickSleepMillis());

        ok = config.adjustTickSleepMillisFixed(800);
        assertTrue(ok);
        assertEquals(800, config.getTickSleepMillis());
    }
}
