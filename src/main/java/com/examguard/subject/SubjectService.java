
package com.examguard.subject;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.institution.Institution;
import com.examguard.institution.InstitutionRepository;
import com.examguard.subject.dto.SubjectRequest;
import com.examguard.subject.dto.SubjectResponse;

@Service
@Transactional
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final InstitutionRepository institutionRepository;

    public SubjectService(
        SubjectRepository subjectRepository,
        InstitutionRepository institutionRepository
    ) {
        this.subjectRepository = subjectRepository;
        this.institutionRepository = institutionRepository;
    }

    public SubjectResponse createSubject(SubjectRequest request) {

        Institution institution = getInstitution(request.institutionId());

        String code = normalizeCode(request.code());

        if (subjectRepository.existsByInstitution_IdAndCode(
            institution.getId(),
            code
        )) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A subject with this code already exists in this institution."
            );
        }

        Subject subject = new Subject();

        subject.setInstitution(institution);
        subject.setName(request.name().trim());
        subject.setCode(code);
        subject.setDescription(normalizeDescription(request.description()));
        subject.setActive(true);

        Subject savedSubject = subjectRepository.saveAndFlush(subject);

        return mapToResponse(savedSubject);
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> getAllSubjects() {

        return subjectRepository.findAllByOrderByIdDesc()
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> getSubjectsByInstitution(Long institutionId) {

        getInstitution(institutionId);

        return subjectRepository
            .findByInstitution_IdOrderByIdDesc(institutionId)
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public SubjectResponse getSubjectById(Long id) {

        return mapToResponse(findSubject(id));
    }

    public SubjectResponse updateSubject(Long id, SubjectRequest request) {

        Subject subject = findSubject(id);

        Institution institution = getInstitution(request.institutionId());

        String code = normalizeCode(request.code());

        if (subjectRepository.existsByInstitution_IdAndCodeAndIdNot(
            institution.getId(),
            code,
            id
        )) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A subject with this code already exists in this institution."
            );
        }

        subject.setInstitution(institution);
        subject.setName(request.name().trim());
        subject.setCode(code);
        subject.setDescription(normalizeDescription(request.description()));

        Subject updatedSubject = subjectRepository.saveAndFlush(subject);

        return mapToResponse(updatedSubject);
    }

    public SubjectResponse updateSubjectStatus(Long id, boolean active) {

        Subject subject = findSubject(id);

        subject.setActive(active);

        Subject updatedSubject = subjectRepository.saveAndFlush(subject);

        return mapToResponse(updatedSubject);
    }

    private Subject findSubject(Long id) {

        return subjectRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Subject not found."
            ));
    }

    private Institution getInstitution(Long institutionId) {

        return institutionRepository.findById(institutionId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Institution not found."
            ));
    }

    private String normalizeCode(String code) {

        return code.trim().toUpperCase();
    }

    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    private SubjectResponse mapToResponse(Subject subject) {

        return new SubjectResponse(
            subject.getId(),
            subject.getInstitution().getId(),
            subject.getInstitution().getName(),
            subject.getName(),
            subject.getCode(),
            subject.getDescription(),
            subject.isActive(),
            subject.getCreatedAt(),
            subject.getUpdatedAt()
        );
    }
}
