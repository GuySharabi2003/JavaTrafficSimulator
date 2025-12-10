package sim.manager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.sumo.libtraci.Edge;
import org.eclipse.sumo.libtraci.Lane;
import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;

import sim.model.SimVehicle;

/**
 * Aggregates high-level statistics over the current simulation state.
 * Uses {@link VehicleManager} and libtraci {@link Simulation} to compute values.
 */
public class StatisticsManager {

    private final VehicleManager vehicleManager;
    private final List<Double> averageSpeedHistory;
    private final int maxHistorySize;

    
    /**
     * @param vehicleManager source for per-vehicle data
     */
    public StatisticsManager(VehicleManager vehicleManager) {
        this.vehicleManager = vehicleManager;
        this.averageSpeedHistory = new ArrayList<>();
        this.maxHistorySize = 100;
    }

    /**
     * @return current simulation time from SUMO (in seconds)
     */
    public double getCurrentTime() {
        return Simulation.getTime();
    }

    /**
     * @return number of vehicles in the current simulation step
     */
    public int getVehicleCount() {
        return vehicleManager.getVehicles().size();
    }

    
    // ------ Speed Statistics --------

    /**
     * Computes the average speed over all vehicles in the current step.
     *
     * @return average speed [m/s], or 0.0 if there are no vehicles
     */
    public double getAverageSpeed() {
        List<SimVehicle> vehicles = vehicleManager.getVehicles();
        if (vehicles.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (SimVehicle v : vehicles) {
            sum += v.getSpeed();
        }
        return sum / vehicles.size();
    }

    /** 
     * Records the current average speed into the averageSpeedHistory List  
     * 
     * 
     */
    public void recordAverageSpeed(){
        double currentAverageSpeed = getAverageSpeed();
        averageSpeedHistory.add(currentAverageSpeed);
        if (averageSpeedHistory.size() > maxHistorySize) {
            averageSpeedHistory.remove(0);
        }
    }

    /**
     * Computes the average speed for the last simulation steps.
     * 
     * @param steps int number of steps to be considered
     * 
     * @return average speed in [m/s] over the last 'steps' simulation steps
     */
    public double getAverageSpeedOverTime(int steps) {
        if (averageSpeedHistory.isEmpty() || steps <= 0) {
            return 0.0;
        }
        
        int startIndex = Math.max(0, averageSpeedHistory.size() - steps);
        double time_sum = 0.0;

        for (int i = startIndex; i < averageSpeedHistory.size(); i++) {
            time_sum += averageSpeedHistory.get(i);
        }
        return time_sum / (averageSpeedHistory.size() - startIndex);
    }

    /**
     * Returns a list of vehicles that have a speed between minSpeed and maxSpeed.
     * 
     * @param minSpeed minimum speed
     * @param maxSpeed maximum speed
     * 
     * @return list of vehicles that have a speed between minSpeed and maxSpeed
     */
    public List<SimVehicle> getVehicleBetweenSpeed(double minSpeed, double maxSpeed) {
        List<SimVehicle> betweenVehicles = new ArrayList<>();
        List<SimVehicle> vehicles = vehicleManager.getVehicles();
        for (SimVehicle v : vehicles) {
            if (v.getSpeed() >= minSpeed && v.getSpeed() <= maxSpeed) {
                betweenVehicles.add(v);
            }
        }
        return betweenVehicles;
    }

    /**
     * Returns a list of vehicles that exceed the given speed.
     * 
     * @param speed speed threshold
     * 
     * @return list of vehicles that have a speed exceeding the given speed
     */
    public List<SimVehicle> getVehiclesExceedingSpeed(double speed) {
        return getVehicleBetweenSpeed(speed, Double.MAX_VALUE);
    }


    /**
     * Returns a list of vehicles that are below the given speed.
     * 
     * @param speed speed threshold
     * 
     * @return list of vehicles that have a speed below the given speed
     */
    public List<SimVehicle> getVehiclesBelowSpeed(double speed) {
        return getVehicleBetweenSpeed(0.0, speed);
    }

    /**
     * Returns a list of the n fastest vehicles.
     * 
     * @param n number of vehicles to return
     * 
     * @return list of n vehicles with the highest speed
     */
    public List<SimVehicle> getNVehiclesWithHighestSpeed(int n) {
        List<SimVehicle> vehicles = new ArrayList<>(vehicleManager.getVehicles());
        vehicles.sort((a, b) -> Double.compare(b.getSpeed(), a.getSpeed()));
        return vehicles.subList(0, Math.min(n, vehicles.size()));
    }


    // Total Statistics 

    /**
     * Computes the total distance traveled by all vehicles in the current step.
     *
     * @return total distance [m]
     */
    public double getTotalDistanceTraveled() {
        List<SimVehicle> vehicles = vehicleManager.getVehicles();
        double totalDistance = 0.0;
        for (SimVehicle v : vehicles) {
            totalDistance += v.getDistance();
        }
        return totalDistance;
    }





    // ------- Lane Statistics ----------

    public double travelTimePerLane(String lane_id) {
        return Lane.getTraveltime(lane_id);
    }




    public double getTotalTravelAllLanes() {
        double totalTravelTime = 0.0;
        
        StringVector laneIds = Lane.getIDList();
        for (int i = 0; i < laneIds.size(); i++) {
            totalTravelTime += Lane.getTraveltime(laneIds.get(i));
        }
        
        return totalTravelTime;
    }

    /**
     * Returns a map of lanes and their vehicle counts in the last simulation step.
     * 
     * @return map of lane IDs to vehicle counts
     */
    public Map<String, Integer> getVehicleCountsPerLane() {
        Map<String, Integer> vehicleCounts = new HashMap<>();
        
        StringVector laneIds = Lane.getIDList();
        for (int i = 0; i < laneIds.size(); i++) {
            String laneId = laneIds.get(i);
            int count = Lane.getLastStepVehicleNumber(laneId);
            if (count > 0) {
                vehicleCounts.put(laneId, count);
            }
        }
    
        return vehicleCounts;
    }


    /**
     * Returns a map of the top N lanes by vehicle count in the last simulation step.
     * 
     * @param N number of the n most crowded lanes to return
     * 
     * @return map of n most crowded lanes to vehicle counts
     */
    public Map<String, Integer> getTopNLanesByVehicleCount(int N) {
        Map<String, Integer> vehicleCounts = getVehicleCountsPerLane();
        
        List<Map.Entry<String, Integer>> list = new ArrayList<>(vehicleCounts.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        
        Map<String, Integer> result = new LinkedHashMap<>();
        for (int i = 0; i < N && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
    }




    // ------- Edge Statistics ----------

    public double getTravelTimePerEdge(String edge_id) {
        return Edge.getTraveltime(edge_id);
    }

    public Map<String, Integer> getVehicleCountsPerEdge() {
        Map<String, Integer> vehicleCounts = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            if (count > 0) {
                vehicleCounts.put(edgeId, count);
            }
        }
    
        return vehicleCounts;
    }



    public Map<String, Integer> getCongestionHotspots(int threshold) {
        Map<String, Integer> congestionSpots = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            if (count >= threshold) {
                congestionSpots.put(edgeId, count);
            }
        }
        
        return congestionSpots;
    }

    public Map<String, Integer> getAverageSpeedByEdge(){
        Map<String, Integer> vehicleCounts = new HashMap<>();
        Map<String, Integer> speedSums = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            double speedSum = Edge.getLastStepMeanSpeed(edgeId) * count;
            if (count > 0) {
                vehicleCounts.put(edgeId, count);
                speedSums.put(edgeId, (int)speedSum);
            }
        }
        
        Map<String, Integer> averageSpeeds = new HashMap<>();
        for (String edgeId : vehicleCounts.keySet()) {
            int count = vehicleCounts.get(edgeId);
            int speedSum = speedSums.get(edgeId);
            averageSpeeds.put(edgeId, speedSum / count);
        }
        
        return averageSpeeds;
    }

    public Map<String, Integer> getTopNEdgesByVehicleCount(int N) {
        Map<String, Integer> vehicleCounts = getVehicleCountsPerEdge();
        
        List<Map.Entry<String, Integer>> list = new ArrayList<>(vehicleCounts.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        
        Map<String, Integer> result = new LinkedHashMap<>();
        for (int i = 0; i < N && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
        }

    public double averageAmounttOfCarsPerEdge() {
        Map<String, Integer> vehicleCounts = getVehicleCountsPerEdge();
        if (vehicleCounts.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (int count : vehicleCounts.values()) {
            sum += count;
        }
        return sum / vehicleCounts.size();
    }



    // ---- Emission Statistics ----
    public double getTotalCO2Emission() {
        double totalCO2 = 0.0;
        
        StringVector edgeIds = Edge.getIDList();     
        for (int i = 0; i < edgeIds.size(); i++) {
            totalCO2 += Edge.getCO2Emission(edgeIds.get(i));
        }
        
        return totalCO2;
    }

    public double getTotalNoiseEmission() {
        double totalNoise = 0.0;
        
        StringVector edgeIds = Edge.getIDList();     
        for (int i = 0; i < edgeIds.size(); i++) {
            totalNoise += Edge.getNoiseEmission(edgeIds.get(i));
        }
        
        return totalNoise;
    }

    public Map<String, Double> getCO2EmissionPerEdge() {
        Map<String, Double> co2Emissions = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();     
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            double co2 = Edge.getCO2Emission(edgeId);
            co2Emissions.put(edgeId, co2);
        }
        
        return co2Emissions;
    }

    public Map<String, Double> getNoiseEmissionPerEdge() {
        Map<String, Double> noiseEmissions = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();     
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            double noise = Edge.getNoiseEmission(edgeId);
            noiseEmissions.put(edgeId, noise);
        }
        
        return noiseEmissions;
    }

    public Map<String, Double> getTopNEdgesByCO2Emission(int N) {
        Map<String, Double> co2Emissions = getCO2EmissionPerEdge();
        
        List<Map.Entry<String, Double>> list = new ArrayList<>(co2Emissions.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        
        Map<String, Double> result = new LinkedHashMap<>();
        for (int i = 0; i < N && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
    }


    public Map<String, Double> getTopNEdgesByNoiseEmission(int N) {
        Map<String, Double> noiseEmissions = getNoiseEmissionPerEdge();
        
        List<Map.Entry<String, Double>> list = new ArrayList<>(noiseEmissions.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        
        Map<String, Double> result = new LinkedHashMap<>();
        for (int i = 0; i < N && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
    }




    // ----------Waiting Statistics ---------
    public double getTotalWaitingTime() {
        double totalWaitingTime = 0.0;
        
        StringVector laneIds = Lane.getIDList();
        for (int i = 0; i < laneIds.size(); i++) {
            totalWaitingTime += Lane.getWaitingTime(laneIds.get(i));
        }
        
        return totalWaitingTime;
    }

    public double getAverageWaitingTimePerVehicle() {
        double totalWaitingTime = getTotalWaitingTime();
        int vehicleCount = getVehicleCount();
        if (vehicleCount == 0) {
            return 0.0;
        }
        return totalWaitingTime / vehicleCount;
    }

    

  

}

