package com.wafermind.domain;

public final class DomainEnums {
    private DomainEnums() {
    }

    public enum Role {
        ADMIN,
        OPERATOR,
        PROCESS_ENGINEER,
        QUALITY_ENGINEER,
        MAINTENANCE_ENGINEER
    }

    public enum LotStatus {
        CREATED,
        IN_PROGRESS,
        ON_HOLD,
        COMPLETED,
        SCRAPPED
    }

    public enum WaferStatus {
        AVAILABLE,
        IN_PROCESS,
        INSPECTION,
        HOLD,
        SCRAPPED,
        SHIPPED
    }

    public enum WaferStage {
        RAW,
        LITHOGRAPHY,
        ETCH,
        DEPOSITION,
        CMP,
        INSPECTION,
        COMPLETED
    }

    public enum BatchStatus {
        PLANNED,
        RUNNING,
        COMPLETED,
        HOLD,
        CANCELLED
    }

    public enum ProcessRunStatus {
        SCHEDULED,
        RUNNING,
        COMPLETED,
        ABORTED
    }

    public enum EquipmentStatus {
        UP,
        IDLE,
        MAINTENANCE,
        DOWN
    }

    public enum InspectionStatus {
        PENDING_AI,
        AI_COMPLETE,
        NEEDS_REVIEW,
        REVIEWED,
        AI_UNAVAILABLE,
        FAILED
    }

    public enum DefectSeverity {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    public enum DefectStatus {
        OPEN,
        CONFIRMED,
        DISMISSED,
        REPAIRED
    }

    public enum IncidentStatus {
        OPEN,
        INVESTIGATING,
        CONTAINMENT,
        RESOLVED,
        CLOSED
    }

    public enum RecommendationStatus {
        DRAFT,
        PENDING_APPROVAL,
        APPROVED,
        REJECTED,
        IMPLEMENTED,
        REVERTED
    }

    public enum MaintenanceStatus {
        SCHEDULED,
        IN_PROGRESS,
        COMPLETED,
        CANCELLED
    }
}
