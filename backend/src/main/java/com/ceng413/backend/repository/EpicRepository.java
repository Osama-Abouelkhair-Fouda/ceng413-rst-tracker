package com.ceng413.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ceng413.backend.domain.Epic;

public interface EpicRepository extends JpaRepository<Epic, Long> {

    java.util.List<Epic> findAllByProjectIdOrderByPriorityDescIdAsc(Long projectId);

    java.util.List<Epic> findAllByProjectIdAndArchivedFalseOrderByPriorityDescIdAsc(Long projectId);
}
