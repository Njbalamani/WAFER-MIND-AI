export type Role = "ADMIN"|"OPERATOR"|"PROCESS_ENGINEER"|"QUALITY_ENGINEER"|"MAINTENANCE_ENGINEER"|"VIEWER";
export type LotStatus = "CREATED"|"IN_PROGRESS"|"COMPLETED"|"ON_HOLD"|"QUARANTINED";
export type WaferStage = "INGOT"|"SLICING"|"POLISHING"|"LITHOGRAPHY"|"ETCHING"|"DEPOSITION"|"DOPING"|"TESTING"|"PACKAGING"|"COMPLETED";
export type WaferStatus = "CREATED"|"IN_PROCESS"|"INSPECTED"|"HOLD"|"SCRAPPED"|"COMPLETED";
export type BatchStatus = "PLANNED"|"RUNNING"|"COMPLETED"|"HOLD";
export type InspectionStatus = "PENDING_AI"|"AI_COMPLETE"|"AI_UNAVAILABLE"|"NEEDS_REVIEW"|"REVIEWED";
export type EquipmentStatus = "ACTIVE"|"IDLE"|"MAINTENANCE"|"DOWN";
export type IncidentStatus = "OPEN"|"CONTAINED"|"INVESTIGATING"|"RESOLVED"|"CLOSED";
export type RecommendationStatus = "DRAFT"|"PENDING_APPROVAL"|"APPROVED"|"REJECTED"|"APPLIED";
export type ProcessRunStatus = "PLANNED"|"RUNNING"|"COMPLETED"|"FAILED"|"ON_HOLD";
export type Severity = "LOW"|"MEDIUM"|"HIGH"|"CRITICAL";

export interface UserView { id: string; username: string; displayName: string; email?: string; role: Role; enabled: boolean; synthetic: boolean; lastLoginAt?: string; createdAt: string; }
export interface LoginResponse { token: string; tokenType: string; expiresInSeconds: number; user: UserView; }
export interface PageResponse<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }

export interface LotView { id: string; lotCode: string; productCode: string; productName: string; quantity: number; status: LotStatus; currentStage: WaferStage; synthetic: boolean; notes?: string; createdAt: string; updatedAt: string; waferCount: number; latestYield?: number; latestYieldConfidence?: number; openIncidents: number; }
export interface WaferView { id: string; waferCode: string; lotId: string; lotCode: string; slotNumber: number; diameterMm: number; status: WaferStatus; currentStage: WaferStage; dieGridSize: number; synthetic: boolean; notes?: string; defectCount: number; openDefects: number; lastInspectionAt?: string; }
export interface BatchView { id: string; batchCode: string; lotId: string; lotCode: string; line: string; status: BatchStatus; plannedQuantity: number; completedQuantity: number; startedAt?: string; endedAt?: string; synthetic: boolean; createdAt: string; }

export interface DefectView { id: string; defectType: string; x: number; y: number; sizeMicrons: number; severity: Severity; confidence: number; status: string; source: string; notes?: string; synthetic: boolean; }
export interface ImageRef { id: string; url: string; originalFilename: string; contentType: string; sizeBytes: number; synthetic: boolean; }
export interface InspectionView { id: string; inspectionCode: string; waferId: string; waferCode: string; lotId: string; lotCode: string; equipmentId?: string; equipmentCode?: string; status: InspectionStatus; source: string; modelVersion?: string; aiConfidence?: number; predictedClass?: string; defectCount: number; summary?: string; requiresReview: boolean; synthetic: boolean; createdBy?: string; reviewedBy?: string; reviewedAt?: string; reviewNotes?: string; createdAt: string; image?: ImageRef; }
export interface InspectionDetail { inspection: InspectionView; defects: DefectView[]; }
export interface YieldPredictionView { id: string; lotId?: string; lotCode?: string; batchId?: string; batchCode?: string; waferId?: string; waferCode?: string; predictedYield: number; lowerBound: number; upperBound: number; confidence: number; modelVersion: string; advisoryOnly: boolean; factors?: any; summary?: string; createdBy?: string; synthetic: boolean; createdAt: string; }
export interface WaferDetail { wafer: WaferView; lot: LotView; inspections: InspectionView[]; defects: DefectView[]; yieldPredictions: YieldPredictionView[]; }
export interface ProcessView { id: string; code: string; name: string; processType: string; description?: string; targetParameters?: any; synthetic: boolean; }
export interface ParameterView { id: string; name: string; value: number; unit: string; lowerLimit?: number; upperLimit?: number; withinSpec?: boolean; recordedAt: string; }
export interface ProcessRunView { id: string; runCode: string; processId: string; processCode: string; processName: string; lotId: string; lotCode: string; batchId?: string; batchCode?: string; equipmentId?: string; equipmentCode?: string; stage: WaferStage; status: ProcessRunStatus; startedAt: string; completedAt?: string; operator?: string; notes?: string; synthetic: boolean; parameters: ParameterView[]; outOfSpecCount: number; }

export interface EquipmentView { id: string; equipmentCode: string; name: string; equipmentType: string; location: string; status: EquipmentStatus; utilizationPercent: number; healthScore: number; riskScore: number; riskAssessedAt?: string; synthetic: boolean; latestTelemetryAt?: string; openMaintenance: number; }
export interface TelemetryView { id: string; recordedAt: string; sensorName: string; value: number; unit: string; status: string; synthetic: boolean; }
export interface MaintenanceView { id: string; equipmentId: string; equipmentCode: string; recordType: string; description: string; status: string; scheduledFor?: string; startedAt?: string; completedAt?: string; downtimeMinutes: number; performedBy?: string; notes?: string; synthetic: boolean; createdAt: string; }
export interface EquipmentDetail { equipment: EquipmentView; telemetry: TelemetryView[]; maintenance: MaintenanceView[]; }

export interface IncidentView { id: string; incidentCode: string; title: string; description: string; severity: Severity; status: IncidentStatus; lotId?: string; lotCode?: string; waferId?: string; waferCode?: string; assignedTo?: string; containment?: string; resolution?: string; openedAt: string; closedAt?: string; synthetic: boolean; createdAt: string; updatedAt: string; version: number; }
export interface RecommendationView { id: string; runId: string; runCode: string; lotId: string; lotCode: string; title: string; rationale?: string; evidence?: any; constraints?: any; expectedImpact?: any; status: RecommendationStatus; modelVersion?: string; requiresHumanApproval: boolean; createdBy?: string; reviewedBy?: string; reviewedAt?: string; decisionNotes?: string; synthetic: boolean; createdAt: string; }
export interface AuditView { id: string; actorUsername?: string; action: string; entityType: string; entityId?: string; beforeState?: string; afterState?: string; ipAddress?: string; userAgent?: string; createdAt: string; }

export interface YieldTrendPoint { label: string; predictedYield: number; lowerBound: number; upperBound: number; confidence: number; advisoryOnly: boolean; }
export interface EquipmentHealthPoint { id: string; equipmentCode: string; name: string; status: EquipmentStatus; healthScore: number; riskScore: number; utilizationPercent: number; }
export interface DashboardSummary { generatedAt: string; demoData: boolean; lotsInProgress: number; wafersTracked: number; openInspections: number; averagePredictedYield: number; openIncidents: number; equipmentAtRisk: number; defectsLast7Days: number; pendingRecommendations: number; yieldTrend: YieldTrendPoint[]; equipmentHealth: EquipmentHealthPoint[]; recentIncidents: IncidentView[]; recentRecommendations: RecommendationView[]; defectDistribution: Record<string, number>; stageDistribution: Record<string, number>; }

export interface TraceabilityView { wafer: WaferView; lot: LotView; batches: BatchView[]; processRuns: ProcessRunView[]; inspections: InspectionDetail[]; yieldPredictions: YieldPredictionView[]; incidents: IncidentView[]; auditTrail: AuditView[]; }
export interface YieldAnalytics { averagePredictedYield: number; predictionCount: number; trend: YieldTrendPoint[]; latestByLot: YieldPredictionView[]; }

