package com.aurum.support.service;

import com.aurum.support.api.SupportDtos.CreateFaqRequest;
import com.aurum.support.api.SupportDtos.SupportFaqDto;
import com.aurum.support.domain.SupportFaq;
import com.aurum.support.repo.SupportFaqRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FaqService {

    private final SupportFaqRepository faqRepository;

    public List<SupportFaqDto> listActiveFaqs(UUID tenantId) {
        return faqRepository.findByTenantIdAndActiveTrueOrderByDisplayOrderAsc(tenantId).stream()
                .map(this::mapDto)
                .toList();
    }

    public List<SupportFaqDto> listAllFaqs(UUID tenantId) {
        return faqRepository.findByTenantIdOrderByDisplayOrderAsc(tenantId).stream()
                .map(this::mapDto)
                .toList();
    }

    @Transactional
    public SupportFaqDto createFaq(UUID tenantId, CreateFaqRequest req) {
        SupportFaq faq = SupportFaq.builder()
                .tenantId(tenantId)
                .category(req.category() != null ? req.category() : "GENERAL")
                .question(req.question())
                .answer(req.answer())
                .displayOrder(req.displayOrder())
                .active(true)
                .build();
        return mapDto(faqRepository.save(faq));
    }

    @Transactional
    public void deleteFaq(UUID tenantId, UUID faqId) {
        SupportFaq faq = faqRepository.findByTenantIdAndId(tenantId, faqId)
                .orElseThrow(() -> new IllegalArgumentException("FAQ not found: " + faqId));
        faqRepository.delete(faq);
    }

    private SupportFaqDto mapDto(SupportFaq f) {
        return SupportFaqDto.builder()
                .id(f.getId())
                .category(f.getCategory())
                .question(f.getQuestion())
                .answer(f.getAnswer())
                .displayOrder(f.getDisplayOrder())
                .active(f.isActive())
                .build();
    }
}
