package fleet.vehicles;

import fleet.exceptions.FuelExhaustionException;
import fleet.exceptions.MaintenanceOverdueException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public abstract class Vehicle {
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final String registrationNumber;
    private Double fuelOrBatteryLevel;
    private final StringBuilder routeHistoryLog = new StringBuilder();
    private final int maintenanceIntervalKm;
    private int odometerKm;
    private int lastMaintenanceKm;
    private VehicleStatus status = VehicleStatus.IDLE;

    protected Vehicle(
            String registrationNumber,
            Double fuelOrBatteryLevel,
            int odometerKm,
            int lastMaintenanceKm,
            int maintenanceIntervalKm) {
        this.registrationNumber = Objects.requireNonNull(
                registrationNumber, "Registration number cannot be null").trim();
        if (this.registrationNumber.isEmpty()) {
            throw new IllegalArgumentException("Registration number cannot be blank.");
        }
        if (fuelOrBatteryLevel == null
                || !Double.isFinite(fuelOrBatteryLevel)
                || fuelOrBatteryLevel < 0.0
                || fuelOrBatteryLevel > 100.0) {
            throw new IllegalArgumentException("Energy level must be between 0 and 100 percent.");
        }
        if (odometerKm < 0 || lastMaintenanceKm < 0 || lastMaintenanceKm > odometerKm) {
            throw new IllegalArgumentException(
                    "Odometer must be non-negative and cannot be less than last maintenance.");
        }
        if (maintenanceIntervalKm <= 0) {
            throw new IllegalArgumentException("Maintenance interval must be greater than zero.");
        }

        this.fuelOrBatteryLevel = fuelOrBatteryLevel;
        this.odometerKm = odometerKm;
        this.lastMaintenanceKm = lastMaintenanceKm;
        this.maintenanceIntervalKm = maintenanceIntervalKm;
        appendRouteLog("Registered with " + fuelOrBatteryLevel + "% "
                + getEnergySourceName() + ".");
    }

    public final String getRegistrationNumber() {
        return registrationNumber;
    }

    public final synchronized Double getFuelOrBatteryLevel() {
        return fuelOrBatteryLevel;
    }

    public final synchronized VehicleStatus getStatus() {
        return status;
    }

    public final synchronized int getOdometerKm() {
        return odometerKm;
    }

    public final synchronized String getRouteHistoryLog() {
        return routeHistoryLog.toString();
    }

    /**
     * Parses either "latitude, longitude" or "LAT:latitude|LON:longitude".
     */
    public final synchronized GpsCoordinate parseGpsCoordinates(String input) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException("GPS coordinate input cannot be blank.");
        }

        String value = input.trim();
        double latitude;
        double longitude;
        try {
            if (value.toUpperCase(Locale.ROOT).startsWith("LAT:")) {
                String normalized = value.toUpperCase(Locale.ROOT);
                int latitudeStart = normalized.indexOf("LAT:") + "LAT:".length();
                int longitudeMarker = normalized.indexOf("|LON:");
                if (longitudeMarker < 0 || longitudeMarker <= latitudeStart) {
                    throw new IllegalArgumentException(
                            "Expected GPS format LAT:<latitude>|LON:<longitude>.");
                }

                int longitudeStart = longitudeMarker + "|LON:".length();
                latitude = Double.parseDouble(value.substring(latitudeStart, longitudeMarker).trim());
                longitude = Double.parseDouble(value.substring(longitudeStart).trim());
            } else {
                String[] parts = value.split(",", -1);
                if (parts.length != 2) {
                    throw new IllegalArgumentException(
                            "Expected GPS format '<latitude>, <longitude>'.");
                }
                latitude = Double.parseDouble(parts[0].trim());
                longitude = Double.parseDouble(parts[1].trim());
            }
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("GPS coordinates must be valid numbers: " + input,
                    exception);
        }

        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90.0 || latitude > 90.0
                || longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException(
                    "GPS coordinates are outside valid latitude/longitude ranges: " + input);
        }

        GpsCoordinate coordinate = new GpsCoordinate(latitude, longitude);
        appendRouteLog("GPS location: " + coordinate);
        return coordinate;
    }

    public synchronized void performMaintenanceCheck() throws MaintenanceOverdueException {
        int distanceSinceMaintenance = odometerKm - lastMaintenanceKm;
        if (distanceSinceMaintenance > maintenanceIntervalKm) {
            throw new MaintenanceOverdueException(
                    registrationNumber + " is overdue for maintenance: "
                            + distanceSinceMaintenance + " km since service; interval is "
                            + maintenanceIntervalKm + " km.");
        }
        appendRouteLog("Base maintenance check passed at " + odometerKm + " km.");
    }

    public synchronized void performMaintenanceService() {
        lastMaintenanceKm = odometerKm;
        status = VehicleStatus.IDLE;
        appendRouteLog("Base maintenance service completed at " + odometerKm + " km.");
    }

    public abstract void consumeEnergyForStep(double amount) throws FuelExhaustionException;

    public abstract String getEnergySourceName();

    /**
     * Performs one atomic telemetry update so concurrent callers cannot interleave vehicle state.
     */
    public final synchronized void simulateTelemetryStep(
            String gpsInput, int distanceKm, double energyAmount)
            throws FuelExhaustionException, MaintenanceOverdueException {
        if (distanceKm < 0 || distanceKm > Integer.MAX_VALUE - odometerKm
                || !Double.isFinite(energyAmount) || energyAmount < 0.0) {
            throw new IllegalArgumentException(
                    "Distance must be non-negative and energy use must be finite and non-negative.");
        }
        if (status == VehicleStatus.MAINTENANCE) {
            throw new MaintenanceOverdueException(
                    registrationNumber + " is marked for maintenance and cannot be dispatched.");
        }

        performMaintenanceCheck();
        parseGpsCoordinates(gpsInput);
        consumeEnergyForStep(energyAmount);
        odometerKm += distanceKm;
        status = VehicleStatus.EN_ROUTE;
        appendRouteLog("Telemetry step completed: +" + distanceKm + " km, "
                + fuelOrBatteryLevel + "% " + getEnergySourceName() + " remaining.");
    }

    public final synchronized void finishRoute() {
        if (status == VehicleStatus.EN_ROUTE) {
            status = VehicleStatus.IDLE;
            appendRouteLog("Route finished; vehicle is idle.");
        }
    }

    public final synchronized void markForMaintenance(String reason) {
        status = VehicleStatus.MAINTENANCE;
        appendRouteLog("Maintenance required: " + reason);
    }

    public final synchronized void recordIncident(String incident) {
        appendRouteLog("Incident: " + incident);
    }

    protected final synchronized void setEnergyLevel(double level) {
        fuelOrBatteryLevel = level;
    }

    protected final synchronized void appendRouteLog(String message) {
        routeHistoryLog.append('[')
                .append(LocalDateTime.now().format(TIMESTAMP_FORMAT))
                .append("] ")
                .append(message)
                .append(System.lineSeparator());
    }

    public static final class GpsCoordinate {
        private final double latitude;
        private final double longitude;

        private GpsCoordinate(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        @Override
        public String toString() {
            return latitude + ", " + longitude;
        }
    }
}
