package com.wafermind.web;

import com.wafermind.domain.DomainEnums.InspectionStatus;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.service.InspectionService;
import com.wafermind.web.Dtos.InspectionDetail;
import com.wafermind.web.Dtos.InspectionView;
import com.wafermind.web.Dtos.PageResponse;
import com.wafermind.web.Dtos.ReviewRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/inspections")
public class InspectionController {
    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @GetMapping
    public PageResponse<InspectionView> list(@RequestParam(required = false) UUID waferId,
                                             @RequestParam(required = false) InspectionStatus status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return inspectionService.list(waferId, status, page, size);
    }

    @GetMapping("/compare")
    public List<InspectionDetail> compare(@RequestParam List<UUID> ids) {
        return inspectionService.compare(ids);
    }

    @GetMapping("/patterns")
    public Map<String, Object> patterns(@RequestParam UUID waferId) {
        return inspectionService.patterns(waferId);
    }

    @GetMapping("/images/{imageId}")
    public ResponseEntity<Resource> image(@PathVariable UUID imageId) {
        InspectionService.StoredResource stored = inspectionService.image(imageId);
        String filename = stored.filename().replaceAll("[\"\\r\\n]", "_");
        MediaType type;
        try {
            type = MediaType.parseMediaType(stored.contentType());
        } catch (Exception e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(stored.resource());
    }

    @GetMapping("/{id}")
    public InspectionDetail detail(@PathVariable UUID id) {
        return inspectionService.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OPERATOR','QUALITY_ENGINEER','PROCESS_ENGINEER','ADMIN')")
    public InspectionDetail create(@RequestParam UUID waferId,
                                   @RequestParam(required = false) UUID equipmentId,
                                   @RequestPart("file") MultipartFile file,
                                   @AuthenticationPrincipal AuthPrincipal principal,
                                   HttpServletRequest httpRequest) {
        return inspectionService.create(waferId, equipmentId, file, principal, httpRequest);
    }

    @PostMapping("/{id}/reanalyze")
    @PreAuthorize("hasAnyRole('QUALITY_ENGINEER','PROCESS_ENGINEER','ADMIN')")
    public InspectionDetail reanalyze(@PathVariable UUID id, HttpServletRequest httpRequest) {
        return inspectionService.reanalyze(id, httpRequest);
    }

    @PatchMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('QUALITY_ENGINEER','PROCESS_ENGINEER','ADMIN')")
    public InspectionDetail review(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request,
                                   @AuthenticationPrincipal AuthPrincipal principal,
                                   HttpServletRequest httpRequest) {
        return inspectionService.review(id, request, principal, httpRequest);
    }
}
