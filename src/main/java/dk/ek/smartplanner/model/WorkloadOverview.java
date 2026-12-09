package dk.ek.smartplanner.model;

import java.math.BigDecimal;

public class WorkloadOverview {

    private final String employeeName;
    private final BigDecimal allocatedHours;
    private final BigDecimal capacityHours;
    private final BigDecimal workloadPercentage;

    public WorkloadOverview(String employeeName, BigDecimal allocatedHours, BigDecimal capacityHours, BigDecimal workloadPercentage) {
        this.employeeName = employeeName;
        this.allocatedHours = allocatedHours;
        this.capacityHours = capacityHours;
        this.workloadPercentage = workloadPercentage;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public BigDecimal getAllocatedHours() {
        return allocatedHours;
    }

    public BigDecimal getCapacityHours() {
        return capacityHours;
    }

    public BigDecimal getWorkloadPercentage() {
        return workloadPercentage;
    }
}
