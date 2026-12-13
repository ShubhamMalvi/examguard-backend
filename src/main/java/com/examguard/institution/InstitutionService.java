
package com.examguard.institution;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.institution.dto.InstitutionRequest;
import com.examguard.institution.dto.InstitutionResponse;

@Service
@Transactional
public class InstitutionService {

    private final InstitutionRepository institutionRepository;

    public InstitutionService(InstitutionRepository institutionRepository) {
        this.institutionRepository = institutionRepository;
    }

    public InstitutionResponse createInstitution(InstitutionRequest request) {

        String code = normalizeCode(request.code());

        if (institutionRepository.existsByCode(code)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "An institution with this code already exists."
            );
        }

        Institution institution = new Institution();

        institution.setName(request.name().trim());
        institution.setCode(code);
        institution.setEmail(normalizeOptional(request.email()));
        institution.setPhone(normalizeOptional(request.phone()));
        institution.setAddress(normalizeOptional(request.address()));
        institution.setActive(true);

        Institution savedInstitution = institutionRepository.save(institution);

        return toResponse(savedInstitution);
    }

    @Transactional(readOnly = true)
    public List<InstitutionResponse> getAllInstitutions() {

        return institutionRepository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt")
            )
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public InstitutionResponse getInstitutionById(Long id) {

        Institution institution = findInstitution(id);

        return toResponse(institution);
    }

    public InstitutionResponse updateInstitution(
            Long id,
            InstitutionRequest request) {

        Institution institution = findInstitution(id);

        String newCode = normalizeCode(request.code());

        boolean codeBelongsToAnotherInstitution =
            institutionRepository.findByCode(newCode)
                .filter(existing -> !existing.getId().equals(id))
                .isPresent();

        if (codeBelongsToAnotherInstitution) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This institution code is already used by another institution."
            );
        }

        institution.setName(request.name().trim());
        institution.setCode(newCode);
        institution.setEmail(normalizeOptional(request.email()));
        institution.setPhone(normalizeOptional(request.phone()));
        institution.setAddress(normalizeOptional(request.address()));

        Institution updatedInstitution = institutionRepository.save(institution);

        return toResponse(updatedInstitution);
    }

    public InstitutionResponse updateInstitutionStatus(
            Long id,
            boolean active) {

        Institution institution = findInstitution(id);

        institution.setActive(active);

        Institution updatedInstitution = institutionRepository.save(institution);

        return toResponse(updatedInstitution);
    }

    private Institution findInstitution(Long id) {

        return institutionRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Institution not found with ID: " + id
            ));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }

    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private InstitutionResponse toResponse(Institution institution) {

        return new InstitutionResponse(
            institution.getId(),
            institution.getName(),
            institution.getCode(),
            institution.getEmail(),
            institution.getPhone(),
            institution.getAddress(),
            institution.isActive(),
            institution.getCreatedAt(),
            institution.getUpdatedAt()
        );
    }
}
