package com.ceng413.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ceng413.backend.domain.Sprint;

public interface SprintRepository extends JpaRepository<Sprint, Long> {

    java.util.List<Sprint> findAllByProjectIdOrderByIdDesc(Long projectId);
}
