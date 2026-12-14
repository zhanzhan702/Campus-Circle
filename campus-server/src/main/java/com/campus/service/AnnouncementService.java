package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.CurrentUser;
import com.campus.dto.Dtos;
import com.campus.dto.Requests;
import com.campus.entity.Announcement;
import com.campus.repository.AnnouncementRepository;
import com.campus.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 公告 / 首页轮播管理。
 */
@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository) {
        this.announcementRepository = announcementRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(int page, int pageSize, String status, String banner) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Order.desc("createTime")));
        boolean isAdmin = CurrentUser.isAdmin();
        String effectiveStatus = isAdmin
                ? (status == null || status.isBlank() ? null : status.trim())
                : "published";
        String type = "banner".equals(banner) || "1".equals(banner) ? "banner" : null;
        Page<Announcement> result;
        if (type != null && effectiveStatus != null) {
            result = announcementRepository.findByStatusAndTypeOrderByCreateTimeDesc(effectiveStatus, type, pageable);
        } else if (type != null) {
            result = announcementRepository.findByTypeOrderByCreateTimeDesc(type, pageable);
        } else if (effectiveStatus != null) {
            result = announcementRepository.findByStatusOrderByCreateTimeDesc(effectiveStatus, pageable);
        } else {
            result = announcementRepository.findAll(pageable);
        }
        List<Map<String, Object>> data = result.getContent().stream().map(Dtos::announcement).toList();
        return Dtos.page(data, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public Map<String, Object> create(Requests.AnnouncementCreate request) {
        LoginUser loginUser = CurrentUser.requireTeacherOrAdmin();
        Announcement announcement = new Announcement();
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content());
        announcement.setImage(request.image());
        String type = request.type() == null || request.type().isBlank() ? "notice" : request.type().trim();
        if (!List.of("notice", "banner").contains(type)) {
            type = "notice";
        }
        announcement.setType(type);
        announcement.setStatus("published");
        announcement.setCreateTime(LocalDateTime.now());
        announcementRepository.save(announcement);
        return Dtos.announcement(announcement);
    }

    @Transactional
    public Map<String, Object> update(Long id, Requests.AnnouncementCreate request) {
        CurrentUser.requireTeacherOrAdmin();
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "公告不存在"));
        if (request.title() != null && !request.title().isBlank()) {
            announcement.setTitle(request.title().trim());
        }
        if (request.content() != null) {
            announcement.setContent(request.content());
        }
        if (request.image() != null) {
            announcement.setImage(request.image());
        }
        if (request.type() != null && !request.type().isBlank()) {
            announcement.setType(request.type().trim());
        }
        announcementRepository.save(announcement);
        return Dtos.announcement(announcement);
    }

    @Transactional
    public Map<String, Object> delete(Long id) {
        CurrentUser.requireTeacherOrAdmin();
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "公告不存在"));
        announcementRepository.delete(announcement);
        return com.campus.common.Results.of("success", true, "id", id);
    }
}
