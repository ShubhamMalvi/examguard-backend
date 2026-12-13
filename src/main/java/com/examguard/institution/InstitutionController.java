
package com.examguard.institution;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.examguard.institution.dto.InstitutionRequest;
import com.examguard.institution.dto.InstitutionResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/institutions")
public class InstitutionController {

    private final InstitutionService institutionService;

    public InstitutionController(InstitutionService institutionService) {
        this.institutionService = institutionService;
    }

    // ADMIN only: create an institution
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InstitutionResponse> createInstitution(
            @Valid @RequestBody InstitutionRequest request) {

        InstitutionResponse response =
                institutionService.createInstitution(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ADMIN and TEACHER: view institutions
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<List<InstitutionResponse>> getAllInstitutions() {

        return ResponseEntity.ok(
                institutionService.getAllInstitutions()
        );
    }

    // ADMIN and TEACHER: view institution details
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<InstitutionResponse> getInstitutionById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                institutionService.getInstitutionById(id)
        );
    }

    // ADMIN only: update an institution
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InstitutionResponse> updateInstitution(
            @PathVariable Long id,
            @Valid @RequestBody InstitutionRequest request) {

        return ResponseEntity.ok(
                institutionService.updateInstitution(id, request)
        );
    }

    // ADMIN only: update institution status
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InstitutionResponse> updateInstitutionStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {

        return ResponseEntity.ok(
                institutionService.updateInstitutionStatus(id, active)
        );
    }
}
