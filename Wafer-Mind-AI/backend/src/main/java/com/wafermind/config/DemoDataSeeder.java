package com.wafermind.config;

import com.wafermind.domain.AppUser;
import com.wafermind.domain.Defect;
import com.wafermind.domain.DefectImage;
import com.wafermind.domain.DomainEnums.BatchStatus;
import com.wafermind.domain.DomainEnums.DefectSeverity;
import com.wafermind.domain.DomainEnums.DefectStatus;
import com.wafermind.domain.DomainEnums.EquipmentStatus;
import com.wafermind.domain.DomainEnums.IncidentStatus;
import com.wafermind.domain.DomainEnums.InspectionStatus;
import com.wafermind.domain.DomainEnums.LotStatus;
import com.wafermind.domain.DomainEnums.MaintenanceStatus;
import com.wafermind.domain.DomainEnums.ProcessRunStatus;
import com.wafermind.domain.DomainEnums.RecommendationStatus;
import com.wafermind.domain.DomainEnums.Role;
import com.wafermind.domain.DomainEnums.WaferStage;
import com.wafermind.domain.DomainEnums.WaferStatus;
import com.wafermind.domain.Equipment;
import com.wafermind.domain.EquipmentTelemetry;
import com.wafermind.domain.Inspection;
import com.wafermind.domain.MaintenanceRecord;
import com.wafermind.domain.ManufacturingProcess;
import com.wafermind.domain.ProcessParameter;
import com.wafermind.domain.ProcessRecommendation;
import com.wafermind.domain.ProcessRun;
import com.wafermind.domain.ProductionBatch;
import com.wafermind.domain.QualityIncident;
import com.wafermind.domain.Wafer;
import com.wafermind.domain.WaferLot;
import com.wafermind.domain.YieldPrediction;
import com.wafermind.repo.DefectImageRepository;
import com.wafermind.repo.DefectRepository;
import com.wafermind.repo.EquipmentRepository;
import com.wafermind.repo.EquipmentTelemetryRepository;
import com.wafermind.repo.InspectionRepository;
import com.wafermind.repo.MaintenanceRecordRepository;
import com.wafermind.repo.ManufacturingProcessRepository;
import com.wafermind.repo.ProcessParameterRepository;
import com.wafermind.repo.ProcessRecommendationRepository;
import com.wafermind.repo.ProcessRunRepository;
import com.wafermind.repo.ProductionBatchRepository;
import com.wafermind.repo.QualityIncidentRepository;
import com.wafermind.repo.WaferLotRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.repo.YieldPredictionRepository;
import com.wafermind.service.AuditService;
import com.wafermind.service.AuthService;
import com.wafermind.service.ImageStorageService;
import com.wafermind.util.Json;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@Component
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final WaferMindProperties properties;
    private final AuthService authService;
    private final AuditService auditService;
    private final Json json;
    private final ImageStorageService storage;
    private final WaferLotRepository lotRepository;
    private final WaferRepository waferRepository;
    private final ProductionBatchRepository batchRepository;
    private final ManufacturingProcessRepository processRepository;
    private final ProcessRunRepository runRepository;
    private final ProcessParameterRepository parameterRepository;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentTelemetryRepository telemetryRepository;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final DefectImageRepository imageRepository;
    private final YieldPredictionRepository yieldRepository;
    private final MaintenanceRecordRepository maintenanceRepository;
    private final QualityIncidentRepository incidentRepository;
    private final ProcessRecommendationRepository recommendationRepository;

    private final Random random = new Random(20260112L);
    private final Map<String, ManufacturingProcess> processes = new LinkedHashMap<>();
    private final Map<String, Map<String, Target>> processTargets = new LinkedHashMap<>();
    private final Map<String, Equipment> equipmentByCode = new LinkedHashMap<>();
    private final Map<UUID, List<Wafer>> wafersByLot = new LinkedHashMap<>();

    public DemoDataSeeder(WaferMindProperties properties, AuthService authService, AuditService auditService,
                          Json json, ImageStorageService storage, WaferLotRepository lotRepository,
                          WaferRepository waferRepository, ProductionBatchRepository batchRepository,
                          ManufacturingProcessRepository processRepository, ProcessRunRepository runRepository,
                          ProcessParameterRepository parameterRepository, EquipmentRepository equipmentRepository,
                          EquipmentTelemetryRepository telemetryRepository, InspectionRepository inspectionRepository,
                          DefectRepository defectRepository, DefectImageRepository imageRepository,
                          YieldPredictionRepository yieldRepository,
                          MaintenanceRecordRepository maintenanceRepository,
                          QualityIncidentRepository incidentRepository,
                          ProcessRecommendationRepository recommendationRepository) {
        this.properties = properties;
        this.authService = authService;
        this.auditService = auditService;
        this.json = json;
        this.storage = storage;
        this.lotRepository = lotRepository;
        this.waferRepository = waferRepository;
        this.batchRepository = batchRepository;
        this.processRepository = processRepository;
        this.runRepository = runRepository;
        this.parameterRepository = parameterRepository;
        this.equipmentRepository = equipmentRepository;
        this.telemetryRepository = telemetryRepository;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.imageRepository = imageRepository;
        this.yieldRepository = yieldRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.incidentRepository = incidentRepository;
        this.recommendationRepository = recommendationRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean demo = properties.getDemo().isEnabled();
        AppUser admin = authService.createSeedUser("admin", properties.getDemo().getAdminPassword(),
                "System Administrator", Role.ADMIN, demo);
        AppUser operator = authService.createSeedUser("operator", properties.getDemo().getAdminPassword(),
                "Fab Operator", Role.OPERATOR, demo);
        AppUser processEngineer = authService.createSeedUser("process", properties.getDemo().getAdminPassword(),
                "Process Engineer", Role.PROCESS_ENGINEER, demo);
        AppUser qualityEngineer = authService.createSeedUser("quality", properties.getDemo().getAdminPassword(),
                "Quality Engineer", Role.QUALITY_ENGINEER, demo);
        AppUser maintenanceEngineer = authService.createSeedUser("maintenance", properties.getDemo().getAdminPassword(),
                "Maintenance Engineer", Role.MAINTENANCE_ENGINEER, demo);

        if (!demo) {
            log.info("Demo data disabled; bootstrap users ensured.");
            return;
        }
        if (lotRepository.count() > 0) {
            log.info("Wafer lots already exist; synthetic demo data seeding skipped.");
            return;
        }
        log.info("Seeding synthetic demonstration data. All records are labeled synthetic/demo.");

        seedEquipment();
        seedProcesses();
        Map<String, WaferLot> lots = seedLots();
        seedBatches(lots);
        Map<String, List<ProcessRun>> runs = seedRuns(lots);
        seedInspections(lots, qualityEngineer);
        seedYields(lots);
        seedMaintenance(lots);
        seedIncidents(lots, qualityEngineer);
        seedRecommendations(runs, processEngineer);
        seedAuditTrail(lots, qualityEngineer);
        auditService.recordSystem("DEMO_DATA_SEEDED", "System", "synthetic-demo", Map.of(
                "lots", lotRepository.count(), "wafers", waferRepository.count(),
                "equipment", equipmentRepository.count(), "note", "All operational records are synthetic demo data."));
    }

    private void seedEquipment() {
        createEquipment("LITHO-01", "Scanner LITHO-01", "LITHOGRAPHY", "Fab-1 Bay A", EquipmentStatus.UP, 82, 93, 18);
        createEquipment("ETCH-01", "Etcher ETCH-01", "ETCH", "Fab-1 Bay B", EquipmentStatus.UP, 74, 88, 29);
        createEquipment("CVD-01", "CVD Reactor CVD-01", "DEPOSITION", "Fab-1 Bay C", EquipmentStatus.MAINTENANCE,
                35, 61, 74);
        createEquipment("CMP-01", "Polisher CMP-01", "CMP", "Fab-1 Bay D", EquipmentStatus.UP, 69, 84, 32);
        createEquipment("METRO-01", "Inspector METRO-01", "INSPECTION", "Metrology Bay", EquipmentStatus.UP,
                57, 91, 15);

        Instant now = Instant.now();
        for (Equipment equipment : equipmentByCode.values()) {
            double baseTemp = switch (equipment.getEquipmentCode()) {
                case "CVD-01" -> 420;
                case "ETCH-01" -> 65;
                case "LITHO-01" -> 22.5;
                default -> 24;
            };
            double basePressure = switch (equipment.getEquipmentCode()) {
                case "CVD-01" -> 3.2;
                case "ETCH-01" -> 8.5;
                default -> 1.0;
            };
            for (int hour = 23; hour >= 0; hour--) {
                Instant at = now.minus(hour, ChronoUnit.HOURS);
                double wave = Math.sin(hour / 3.5);
                double temp = baseTemp + wave * 0.6 + gaussian() * 0.4;
                double pressure = basePressure + wave * 0.05 + gaussian() * 0.03;
                double vibration = 0.8 + Math.abs(gaussian()) * 0.2;
                String status = "NOMINAL";
                if ("CVD-01".equals(equipment.getEquipmentCode()) && hour < 6) {
                    temp += 9 + gaussian();
                    status = "ELEVATED";
                }
                if ("ETCH-01".equals(equipment.getEquipmentCode()) && hour < 4) {
                    vibration += 1.7 + Math.abs(gaussian());
                    status = "ELEVATED";
                }
                telemetry(equipment, at, "temperature", temp, "C", status);
                telemetry(equipment, at, "pressure", pressure, "Torr", "NOMINAL");
                telemetry(equipment, at, "vibration", vibration, "mm/s", status);
            }
        }
    }

    private void createEquipment(String code, String name, String type, String location, EquipmentStatus status,
                                 double utilization, double health, double risk) {
        Equipment equipment = new Equipment();
        equipment.setEquipmentCode(code);
        equipment.setName(name);
        equipment.setEquipmentType(type);
        equipment.setLocation(location);
        equipment.setStatus(status);
        equipment.setUtilizationPercent(utilization);
        equipment.setHealthScore(health);
        equipment.setRiskScore(risk);
        equipment.setRiskAssessedAt(Instant.now().minus(2, ChronoUnit.HOURS));
        equipment.setSynthetic(true);
        equipmentRepository.save(equipment);
        equipmentByCode.put(code, equipment);
    }

    private void telemetry(Equipment equipment, Instant at, String sensor, double value, String unit, String status) {
        EquipmentTelemetry telemetry = new EquipmentTelemetry();
        telemetry.setEquipment(equipment);
        telemetry.setRecordedAt(at);
        telemetry.setSensorName(sensor);
        telemetry.setValue(Math.round(value * 100.0) / 100.0);
        telemetry.setUnit(unit);
        telemetry.setStatus(status);
        telemetry.setSynthetic(true);
        telemetryRepository.save(telemetry);
    }

    private void seedProcesses() {
        registerProcess("LITHO-01", "Photolithography", "LITHOGRAPHY",
                "Deep-UV scanner exposure step for critical dimensions.",
                targets(new Target("exposureDose", 28, "mJ/cm2"), new Target("focusOffset", 0.02, "um"),
                        new Target("temperature", 22.5, "C")));
        registerProcess("ETCH-01", "Plasma Etch", "ETCH",
                "Reactive ion etch for gate and contact patterning.",
                targets(new Target("rfPower", 850, "W"), new Target("chamberPressure", 8.5, "mTorr"),
                        new Target("gasFlow", 120, "sccm"), new Target("temperature", 65, "C")));
        registerProcess("CVD-01", "Thin Film Deposition", "DEPOSITION",
                "Low-pressure chemical vapor deposition of dielectric films.",
                targets(new Target("temperature", 420, "C"), new Target("pressure", 3.2, "Torr"),
                        new Target("gasFlow", 250, "sccm")));
        registerProcess("CMP-01", "Chemical Mechanical Planarization", "CMP",
                "Planarization of interlayer dielectric and metal layers.",
                targets(new Target("downForce", 4.5, "psi"), new Target("platenSpeed", 65, "rpm"),
                        new Target("slurryFlow", 200, "ml/min")));
        registerProcess("METRO-01", "Optical Inspection", "INSPECTION",
                "Automated optical defect inspection and metrology.",
                targets(new Target("scanSpeed", 42, "mm/s"), new Target("illumination", 70, "%")));
    }

    private Map<String, Target> targets(Target... values) {
        Map<String, Target> map = new LinkedHashMap<>();
        for (Target value : values) {
            map.put(value.name(), value);
        }
        return map;
    }

    private void registerProcess(String code, String name, String type, String description,
                                 Map<String, Target> targets) {
        ManufacturingProcess process = new ManufacturingProcess();
        process.setCode(code);
        process.setName(name);
        process.setProcessType(type);
        process.setDescription(description);
        Map<String, Object> targetValues = new LinkedHashMap<>();
        targets.forEach((key, value) -> targetValues.put(key, value.value()));
        process.setTargetParametersJson(json.write(targetValues));
        process.setSynthetic(true);
        processRepository.save(process);
        processes.put(code, process);
        processTargets.put(code, targets);
    }

    private Map<String, WaferLot> seedLots() {
        Map<String, WaferLot> lots = new LinkedHashMap<>();
        lots.put("LOT-DEMO-2401", createLot("LOT-DEMO-2401", "AP28-5G", "5nm Application Processor", 25,
                LotStatus.IN_PROGRESS, WaferStage.ETCH, 10, 25));
        lots.put("LOT-DEMO-2402", createLot("LOT-DEMO-2402", "MC12-AUTO", "12nm Automotive MCU", 25,
                LotStatus.IN_PROGRESS, WaferStage.INSPECTION, 8, 25));
        lots.put("LOT-DEMO-2403", createLot("LOT-DEMO-2403", "AP28-5G", "5nm Application Processor", 25,
                LotStatus.COMPLETED, WaferStage.COMPLETED, 22, 25));
        lots.put("LOT-DEMO-2404", createLot("LOT-DEMO-2404", "PMIC-90", "90nm Power Management IC", 20,
                LotStatus.ON_HOLD, WaferStage.DEPOSITION, 6, 20));
        return lots;
    }

    private WaferLot createLot(String code, String productCode, String productName, int quantity, LotStatus status,
                               WaferStage stage, int daysAgo, int waferCount) {
        WaferLot lot = new WaferLot();
        lot.setLotCode(code);
        lot.setProductCode(productCode);
        lot.setProductName(productName);
        lot.setQuantity(quantity);
        lot.setStatus(status);
        lot.setCurrentStage(stage);
        lot.setSynthetic(true);
        lot.setNotes("SYNTHETIC DEMO LOT - not production data.");
        lotRepository.save(lot);
        List<Wafer> wafers = new ArrayList<>();
        for (int slot = 1; slot <= waferCount; slot++) {
            Wafer wafer = new Wafer();
            wafer.setWaferCode(code + "-W" + String.format("%02d", slot));
            wafer.setLot(lot);
            wafer.setSlotNumber(slot);
            wafer.setDiameterMm(300);
            wafer.setStatus(stage == WaferStage.COMPLETED ? WaferStatus.SHIPPED : WaferStatus.IN_PROCESS);
            wafer.setCurrentStage(stage);
            wafer.setDieGridSize(25);
            wafer.setSynthetic(true);
            wafer.setNotes("Synthetic demo wafer.");
            waferRepository.save(wafer);
            wafers.add(wafer);
        }
        wafersByLot.put(lot.getId(), wafers);
        return lot;
    }

    private void seedBatches(Map<String, WaferLot> lots) {
        createBatch("BATCH-2401-A", lots.get("LOT-DEMO-2401"), "Line-1", BatchStatus.RUNNING, 25, 18, 9, null);
        createBatch("BATCH-2401-B", lots.get("LOT-DEMO-2401"), "Line-1", BatchStatus.PLANNED, 25, 0, null, null);
        createBatch("BATCH-2402-A", lots.get("LOT-DEMO-2402"), "Line-2", BatchStatus.RUNNING, 25, 22, 7, null);
        createBatch("BATCH-2403-A", lots.get("LOT-DEMO-2403"), "Line-1", BatchStatus.COMPLETED, 25, 25, 21, 2);
        createBatch("BATCH-2404-A", lots.get("LOT-DEMO-2404"), "Line-2", BatchStatus.HOLD, 20, 11, 5, null);
    }

    private void createBatch(String code, WaferLot lot, String line, BatchStatus status, int planned, int completed,
                             Integer startedDaysAgo, Integer endedDaysAgo) {
        ProductionBatch batch = new ProductionBatch();
        batch.setBatchCode(code);
        batch.setLot(lot);
        batch.setLine(line);
        batch.setStatus(status);
        batch.setPlannedQuantity(planned);
        batch.setCompletedQuantity(completed);
        batch.setStartedAt(startedDaysAgo == null ? null : Instant.now().minus(startedDaysAgo, ChronoUnit.DAYS));
        batch.setEndedAt(endedDaysAgo == null ? null : Instant.now().minus(endedDaysAgo, ChronoUnit.DAYS));
        batch.setSynthetic(true);
        batchRepository.save(batch);
    }

    private Map<String, List<ProcessRun>> seedRuns(Map<String, WaferLot> lots) {
        Map<String, List<ProcessRun>> result = new LinkedHashMap<>();
        List<StageDef> flow = List.of(
                new StageDef(WaferStage.LITHOGRAPHY, "LITHO-01", "LITHO-01"),
                new StageDef(WaferStage.ETCH, "ETCH-01", "ETCH-01"),
                new StageDef(WaferStage.DEPOSITION, "CVD-01", "CVD-01"),
                new StageDef(WaferStage.CMP, "CMP-01", "CMP-01"),
                new StageDef(WaferStage.INSPECTION, "METRO-01", "METRO-01"));
        Map<String, Integer> stageCounts = Map.of(
                "LOT-DEMO-2401", 2, "LOT-DEMO-2402", 5, "LOT-DEMO-2403", 5, "LOT-DEMO-2404", 3);
        int global = 0;
        for (Map.Entry<String, WaferLot> entry : lots.entrySet()) {
            WaferLot lot = entry.getValue();
            List<ProcessRun> runs = new ArrayList<>();
            int count = stageCounts.get(entry.getKey());
            ProductionBatch batch = batchRepository.findByLotIdOrderByStartedAtDesc(lot.getId()).stream()
                    .findFirst().orElse(null);
            for (int i = 0; i < count; i++) {
                StageDef def = flow.get(i);
                ProcessRun run = new ProcessRun();
                run.setRunCode("RUN-DEMO-" + String.format("%03d", ++global));
                run.setProcess(processes.get(def.processCode()));
                run.setLot(lot);
                run.setBatch(batch);
                run.setEquipment(equipmentByCode.get(def.equipmentCode()));
                run.setStage(def.stage());
                boolean current = i == count - 1 && lot.getStatus() != LotStatus.COMPLETED;
                run.setStatus(current ? ProcessRunStatus.RUNNING : ProcessRunStatus.COMPLETED);
                run.setStartedAt(Instant.now().minus(8 - i, ChronoUnit.DAYS));
                run.setCompletedAt(current ? null : Instant.now().minus(8 - i, ChronoUnit.HOURS));
                run.setOperator(processes.get(def.processCode()) == null ? null : null);
                run.setNotes("Synthetic demo process run.");
                run.setSynthetic(true);
                runRepository.save(run);
                seedParameters(run, def.processCode(), lot, def.stage(), global);
                runs.add(run);
            }
            result.put(entry.getKey(), runs);
        }
        return result;
    }

    private void seedParameters(ProcessRun run, String processCode, WaferLot lot, WaferStage stage, int index) {
        Map<String, Target> targets = processTargets.get(processCode);
        boolean drift = ("LOT-DEMO-2404".equals(lot.getLotCode()) && stage == WaferStage.DEPOSITION)
                || ("LOT-DEMO-2402".equals(lot.getLotCode()) && stage == WaferStage.LITHOGRAPHY && index % 3 == 0);
        for (Map.Entry<String, Target> entry : targets.entrySet()) {
            Target target = entry.getValue();
            double noise = gaussian() * 0.01;
            double value = target.value() * (1 + noise);
            if (drift && "temperature".equals(entry.getKey())) {
                value = target.value() * 1.06;
            }
            if (drift && "chamberPressure".equals(entry.getKey())) {
                value = target.value() * 1.09;
            }
            ProcessParameter parameter = new ProcessParameter();
            parameter.setProcessRun(run);
            parameter.setParameterName(entry.getKey());
            parameter.setValue(Math.round(value * 1000.0) / 1000.0);
            parameter.setUnit(target.unit());
            parameter.setLowerLimit(round(target.value() * 0.95));
            parameter.setUpperLimit(round(target.value() * 1.05));
            parameter.setWithinSpec(value >= target.value() * 0.95 && value <= target.value() * 1.05);
            parameter.setRecordedAt(run.getStartedAt());
            parameterRepository.save(parameter);
        }
    }

    private void seedInspections(Map<String, WaferLot> lots, AppUser qualityEngineer) {
        String[] classes = {"PARTICLE", "SCRATCH", "NONE", "RESIDUE", "VOID", "PARTICLE", "SCRATCH", "NONE",
                "RESIDUE", "VOID"};
        List<Wafer> targets = new ArrayList<>();
        List<Wafer> lot2 = wafersByLot.get(lots.get("LOT-DEMO-2402").getId());
        List<Wafer> lot3 = wafersByLot.get(lots.get("LOT-DEMO-2403").getId());
        for (int slot : new int[]{1, 3, 5, 8, 13}) {
            targets.add(lot2.get(slot - 1));
        }
        for (int slot : new int[]{2, 4, 6, 9, 12}) {
            targets.add(lot3.get(slot - 1));
        }
        for (int i = 0; i < targets.size(); i++) {
            Wafer wafer = targets.get(i);
            String defectClass = classes[i];
            int defectCount = "NONE".equals(defectClass) ? 0 : 1 + (i % 4);
            double confidence = 0.62 + (i % 4) * 0.09;
            boolean reviewNeeded = confidence < 0.7 || i % 5 == 0;
            boolean reviewed = !reviewNeeded && i % 2 == 0;

            Inspection inspection = new Inspection();
            inspection.setInspectionCode("INS-DEMO-" + String.format("%03d", i + 1));
            inspection.setWafer(wafer);
            inspection.setEquipment(equipmentByCode.get("METRO-01"));
            inspection.setStatus(reviewed ? InspectionStatus.REVIEWED
                    : (reviewNeeded ? InspectionStatus.NEEDS_REVIEW : InspectionStatus.AI_COMPLETE));
            inspection.setSource("SYNTHETIC_DEMO");
            inspection.setModelVersion("wafer-defect-baseline-1.0");
            inspection.setAiConfidence(round4(confidence));
            inspection.setPredictedClass(defectClass);
            inspection.setDefectCount(defectCount);
            inspection.setSummary("SYNTHETIC DEMO IMAGE. Baseline heuristic classification used for interface "
                    + "demonstration; not a production inspection result.");
            inspection.setRequiresReview(reviewNeeded);
            inspection.setSynthetic(true);
            inspection.setCreatedAt(Instant.now().minus(i + 1, ChronoUnit.DAYS));
            if (reviewed) {
                inspection.setReviewedBy(qualityEngineer);
                inspection.setReviewedAt(Instant.now().minus(i, ChronoUnit.HOURS));
                inspection.setReviewNotes("Synthetic demo review acknowledged.");
            }
            inspectionRepository.save(inspection);

            byte[] png = syntheticWaferImage(defectClass, i);
            ImageStorageService.StoredImage stored = storage.storeSyntheticPng(png,
                    "synthetic-demo-wafer-" + (i + 1) + ".png");
            DefectImage image = new DefectImage();
            image.setInspection(inspection);
            image.setStorageKey(stored.storageKey());
            image.setOriginalFilename(stored.originalFilename());
            image.setContentType("image/png");
            image.setSizeBytes(stored.sizeBytes());
            image.setSha256(stored.sha256());
            image.setSynthetic(true);
            imageRepository.save(image);

            for (int d = 0; d < defectCount; d++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = Math.sqrt(random.nextDouble()) * 0.42;
                Defect defect = new Defect();
                defect.setInspection(inspection);
                defect.setWafer(wafer);
                defect.setDefectType(defectClass);
                defect.setCoordinateX(round4(0.5 + Math.cos(angle) * radius));
                defect.setCoordinateY(round4(0.5 + Math.sin(angle) * radius));
                defect.setSizeMicrons(round(0.4 + random.nextDouble() * 8));
                defect.setSeverity(severityFor(i + d));
                defect.setConfidence(round4(confidence - 0.03 * d));
                defect.setStatus(reviewed ? DefectStatus.CONFIRMED : DefectStatus.OPEN);
                defect.setSource("AI");
                defect.setNotes("Synthetic demo defect localization.");
                defect.setSynthetic(true);
                defectRepository.save(defect);
            }
        }
    }

    private byte[] syntheticWaferImage(String defectClass, int index) {
        try {
            BufferedImage image = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(8, 13, 28));
            g.fillRect(0, 0, 512, 512);
            g.setColor(new Color(22, 36, 64));
            g.fillOval(48, 48, 416, 416);
            g.setColor(new Color(78, 226, 255, 120));
            g.setStroke(new BasicStroke(3f));
            g.drawOval(48, 48, 416, 416);
            g.setColor(new Color(78, 226, 255, 24));
            for (int i = 80; i < 470; i += 26) {
                g.drawLine(i, 70, i, 442);
                g.drawLine(70, i, 442, i);
            }
            g.setColor(new Color(244, 114, 182, 200));
            g.setStroke(new BasicStroke(4f));
            Random art = new Random(1000L + index);
            if ("SCRATCH".equals(defectClass)) {
                for (int s = 0; s < 3; s++) {
                    int x1 = 140 + art.nextInt(220);
                    int y1 = 130 + art.nextInt(220);
                    g.drawLine(x1, y1, x1 + art.nextInt(90) - 45, y1 + art.nextInt(90) - 45);
                }
            } else {
                for (int s = 0; s < 7 + index; s++) {
                    int x = 120 + art.nextInt(270);
                    int y = 120 + art.nextInt(270);
                    g.fillOval(x, y, 5 + art.nextInt(10), 5 + art.nextInt(10));
                }
            }
            g.setColor(new Color(255, 255, 255, 210));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
            g.drawString("SYNTHETIC DEMO", 170, 486);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.drawString("NOT PRODUCTION DATA", 190, 502);
            g.dispose();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Could not create synthetic demo wafer image", e);
        }
    }

    private void seedYields(Map<String, WaferLot> lots) {
        double[] values = {91.4, 88.7, 94.2, 82.6};
        double[] confidences = {0.74, 0.68, 0.81, 0.61};
        int i = 0;
        for (WaferLot lot : lots.values()) {
            YieldPrediction prediction = new YieldPrediction();
            prediction.setLot(lot);
            prediction.setPredictedYield(values[i]);
            prediction.setLowerBound(Math.max(0, values[i] - 4.5));
            prediction.setUpperBound(Math.min(100, values[i] + 3.8));
            prediction.setConfidence(confidences[i]);
            prediction.setModelVersion("wafer-yield-baseline-1.0");
            prediction.setAdvisoryOnly(true);
            prediction.setFactorsJson(json.write(List.of(
                    factor("defect density", -3.4, "negative", "Synthetic defect density contribution."),
                    factor("process drift", -2.1, "negative", "Synthetic out-of-spec contribution."),
                    factor("equipment health", 1.6, "positive", "Synthetic equipment health contribution."))));
            prediction.setSummary("SYNTHETIC DEMO yield prediction for interface demonstration. Advisory only; "
                    + "not validated against a production dataset.");
            prediction.setSynthetic(true);
            prediction.setCreatedAt(Instant.now().minus(12 - i, ChronoUnit.HOURS));
            yieldRepository.save(prediction);
            i++;
        }
    }

    private void seedMaintenance(Map<String, WaferLot> lots) {
        createMaintenance("CVD-01", "Corrective", "Chamber temperature excursion investigation and heater "
                + "calibration.", MaintenanceStatus.IN_PROGRESS, 0, 90, null);
        createMaintenance("ETCH-01", "Preventive", "Quarterly electrode cleaning and RF calibration.",
                MaintenanceStatus.SCHEDULED, 2, 0, null);
        createMaintenance("LITHO-01", "Preventive", "Scanner focus calibration completed.",
                MaintenanceStatus.COMPLETED, -5, 45, 5);
        createMaintenance("CMP-01", "Inspection", "Pad conditioner wear inspection.",
                MaintenanceStatus.SCHEDULED, 4, 0, null);
    }

    private void createMaintenance(String equipmentCode, String type, String description, MaintenanceStatus status,
                                   int scheduledDaysFromNow, int downtime, Integer completedDaysAgo) {
        MaintenanceRecord record = new MaintenanceRecord();
        record.setEquipment(equipmentByCode.get(equipmentCode));
        record.setRecordType(type);
        record.setDescription(description);
        record.setStatus(status);
        record.setScheduledFor(Instant.now().plus(scheduledDaysFromNow, ChronoUnit.DAYS));
        if (status == MaintenanceStatus.IN_PROGRESS) {
            record.setStartedAt(Instant.now().minus(3, ChronoUnit.HOURS));
        }
        if (completedDaysAgo != null) {
            record.setCompletedAt(Instant.now().minus(completedDaysAgo, ChronoUnit.DAYS));
        }
        record.setDowntimeMinutes(downtime);
        record.setSynthetic(true);
        record.setNotes("Synthetic demo maintenance record.");
        maintenanceRepository.save(record);
    }

    private void seedIncidents(Map<String, WaferLot> lots, AppUser qualityEngineer) {
        createIncident("QI-DEMO-001", "Particle excursion on MC12-AUTO lot",
                "Synthetic demonstration of a particle excursion detected during optical inspection.",
                DefectSeverity.HIGH, IncidentStatus.INVESTIGATING, lots.get("LOT-DEMO-2402"),
                qualityEngineer, "Contain affected wafers pending review.", 3);
        createIncident("QI-DEMO-002", "CVD temperature drift",
                "Synthetic demonstration of chamber temperature drift beyond the control limit.",
                DefectSeverity.MEDIUM, IncidentStatus.CONTAINMENT, lots.get("LOT-DEMO-2404"),
                qualityEngineer, "Equipment placed in maintenance and lot put on hold.", 1);
        createIncident("QI-DEMO-003", "Scratch signature reviewed",
                "Synthetic demonstration of a resolved scratch signature on completed material.",
                DefectSeverity.LOW, IncidentStatus.CLOSED, lots.get("LOT-DEMO-2403"),
                qualityEngineer, "Reviewed and dispositioned as demo-only.", 12);
    }

    private void createIncident(String code, String title, String description, DefectSeverity severity,
                                IncidentStatus status, WaferLot lot, AppUser assignee, String containment,
                                int daysAgo) {
        QualityIncident incident = new QualityIncident();
        incident.setIncidentCode(code);
        incident.setTitle(title);
        incident.setDescription(description);
        incident.setSeverity(severity);
        incident.setStatus(status);
        incident.setLot(lot);
        incident.setAssignedTo(assignee);
        incident.setContainment(containment);
        incident.setOpenedAt(Instant.now().minus(daysAgo, ChronoUnit.DAYS));
        if (status == IncidentStatus.CLOSED) {
            incident.setClosedAt(Instant.now().minus(daysAgo - 2, ChronoUnit.DAYS));
            incident.setResolution("Synthetic demo resolution recorded.");
        }
        incident.setSynthetic(true);
        incidentRepository.save(incident);
    }

    private void seedRecommendations(Map<String, List<ProcessRun>> runs, AppUser processEngineer) {
        List<ProcessRun> lot4Runs = runs.get("LOT-DEMO-2404");
        List<ProcessRun> lot1Runs = runs.get("LOT-DEMO-2401");
        if (lot4Runs != null && !lot4Runs.isEmpty()) {
            ProcessRun run = lot4Runs.get(lot4Runs.size() - 1);
            ProcessRecommendation recommendation = new ProcessRecommendation();
            recommendation.setProcessRun(run);
            recommendation.setTitle("Review CVD chamber temperature setpoint");
            recommendation.setRationale("Synthetic drift was detected in the deposition temperature channel. "
                    + "The model suggests confirming the heater calibration before the next production run. "
                    + "This is advisory and must not be applied automatically.");
            recommendation.setEvidenceJson(json.write(Map.of(
                    "items", List.of("Measured temperature 6% above configured target",
                            "Equipment health declined to 61", "Follow-up inspection required"),
                    "disclaimer", "Synthetic demonstration evidence.")));
            recommendation.setConstraintsJson(json.write(Map.of("min", 380, "max", 455)));
            recommendation.setExpectedImpactJson(json.write(Map.of("expectedImpact",
                    "Reduce temperature-driven film variation.", "withinConstraints", true)));
            recommendation.setStatus(RecommendationStatus.PENDING_APPROVAL);
            recommendation.setModelVersion("process-reco-baseline-1.0");
            recommendation.setRequiresHumanApproval(true);
            recommendation.setCreatedBy(processEngineer);
            recommendation.setSynthetic(true);
            recommendation.setCreatedAt(Instant.now().minus(1, ChronoUnit.DAYS));
            recommendationRepository.save(recommendation);
        }
        if (lot1Runs != null && !lot1Runs.isEmpty()) {
            ProcessRun run = lot1Runs.get(lot1Runs.size() - 1);
            ProcessRecommendation recommendation = new ProcessRecommendation();
            recommendation.setProcessRun(run);
            recommendation.setTitle("Hold etch RF power within centered control band");
            recommendation.setRationale("Synthetic comparison suggests reducing RF power variation to improve "
                    + "critical dimension uniformity. This requires process engineering approval before any change.");
            recommendation.setEvidenceJson(json.write(Map.of(
                    "items", List.of("RF power spread above target tolerance in two recent runs",
                            "No safety constraint violations detected"),
                    "disclaimer", "Synthetic demonstration evidence.")));
            recommendation.setConstraintsJson(json.write(Map.of("min", 800, "max", 900)));
            recommendation.setExpectedImpactJson(json.write(Map.of("expectedImpact",
                    "Improve CD uniformity by an estimated 0.4% (advisory).", "withinConstraints", true)));
            recommendation.setStatus(RecommendationStatus.DRAFT);
            recommendation.setModelVersion("process-reco-baseline-1.0");
            recommendation.setRequiresHumanApproval(true);
            recommendation.setCreatedBy(processEngineer);
            recommendation.setSynthetic(true);
            recommendation.setCreatedAt(Instant.now().minus(2, ChronoUnit.DAYS));
            recommendationRepository.save(recommendation);
        }
    }

    private void seedAuditTrail(Map<String, WaferLot> lots, AppUser qualityEngineer) {
        auditService.recordSystem("LOT_STAGE_ADVANCED", "WaferLot", lots.get("LOT-DEMO-2401").getId().toString(),
                Map.of("stage", "ETCH", "synthetic", true));
        auditService.recordSystem("INSPECTION_REVIEWED", "Inspection", "INS-DEMO-001",
                Map.of("reviewer", qualityEngineer.getUsername(), "synthetic", true));
        auditService.recordSystem("EQUIPMENT_STATUS_CHANGED", "Equipment",
                equipmentByCode.get("CVD-01").getId().toString(),
                Map.of("status", "MAINTENANCE", "reason", "Synthetic temperature excursion"));
    }

    private Map<String, Object> factor(String name, double impact, String direction, String explanation) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("impact", impact);
        map.put("direction", direction);
        map.put("explanation", explanation);
        return map;
    }

    private DefectSeverity severityFor(int index) {
        return switch (index % 4) {
            case 0 -> DefectSeverity.LOW;
            case 1 -> DefectSeverity.MEDIUM;
            case 2 -> DefectSeverity.HIGH;
            default -> DefectSeverity.CRITICAL;
        };
    }

    private double gaussian() {
        return random.nextGaussian() * 0.5;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    private record Target(String name, double value, String unit) {
    }

    private record StageDef(WaferStage stage, String processCode, String equipmentCode) {
    }
}
