package com.ceng413.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ceng413.backend.domain.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    java.util.List<Project> findAllByArchivedFalseOrderByNameAsc();

    boolean existsByKeyIgnoreCase(String key);
}
