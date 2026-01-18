package sim.manager;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import sim.filter.VehicleFilter.ColorFilter;

/**
 * Immutable snapshot of metrics needed by the dashboard.
 * Built on the simulation thread and read on the JavaFX UI thread.
 */
public final class StatsSnapshot {
        public final long tick;
        public final double simTime;
        public final double tickSpeed; // ticks per second

        public final double averageSpeed; // m/s
        public final double averageVehiclesPerEdge; // count

        public final int cars;
        public final int buses;
        public final int trucks;
        public final int taxis;
        public final int emergency;

        public final Map<ColorFilter, Integer> colorCounts;

        public final Map<String, Integer> congestionHotspots; // edgeId -> count
        public final Map<String, Double> topFastestVehicles; // vehId -> speed (m/s)

        public final double totalCO2Emission; // mg/s
        public final double totalNoiseEmission; // arbitrary units

        public final double lastCompletedRouteTravelTime; // seconds

        public final double avgTravelTime; // seconds
        public final double maxTravelTime; // seconds
        public final double minTravelTime; // seconds

        public StatsSnapshot(
                        long tick,
                        double simTime,
                        double tickSpeed,
                        double averageSpeed,
                        double averageVehiclesPerEdge,
                        int cars, int buses, int trucks, int taxis, int emergency,
                        Map<ColorFilter, Integer> colorCounts,
                        Map<String, Integer> congestionHotspots,
                        Map<String, Double> topFastestVehicles,
                        double totalCO2Emission,
                        double totalNoiseEmission,
                        double lastCompletedRouteTravelTime,
                        double avgTravelTime,
                        double maxTravelTime,
                        double minTravelTime) {
                this.tick = tick;
                this.simTime = simTime;
                this.tickSpeed = tickSpeed;
                this.averageSpeed = averageSpeed;
                this.averageVehiclesPerEdge = averageVehiclesPerEdge;
                this.cars = cars;
                this.buses = buses;
                this.trucks = trucks;
                this.taxis = taxis;
                this.emergency = emergency;
                this.colorCounts = (colorCounts != null)
                                ? Collections.unmodifiableMap(new LinkedHashMap<>(colorCounts))
                                : Collections.emptyMap();
                this.congestionHotspots = (congestionHotspots != null)
                                ? Collections.unmodifiableMap(new LinkedHashMap<>(congestionHotspots))
                                : Collections.emptyMap();
                this.topFastestVehicles = (topFastestVehicles != null)
                                ? Collections.unmodifiableMap(new LinkedHashMap<>(topFastestVehicles))
                                : Collections.emptyMap();
                this.totalCO2Emission = totalCO2Emission;
                this.totalNoiseEmission = totalNoiseEmission;
                this.lastCompletedRouteTravelTime = lastCompletedRouteTravelTime;
                this.avgTravelTime = avgTravelTime;
                this.maxTravelTime = maxTravelTime;
                this.minTravelTime = minTravelTime;
        }
}
