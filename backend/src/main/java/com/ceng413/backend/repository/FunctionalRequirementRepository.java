package com.ceng413.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ceng413.backend.domain.FunctionalRequirement;
import com.ceng413.backend.domain.RequirementStatus;

public interface FunctionalRequirementRepository extends JpaRepository<FunctionalRequirement, Long> {

    List<FunctionalRequirement> findAllByEpicIdOrderByIdAsc(Long epicId);

    List<FunctionalRequirement> findAllBySprintIdOrderByIdAsc(Long sprintId);

    List<FunctionalRequirement> findAllByEpicIdAndDerivedStatus(Long epicId, RequirementStatus status);

    @Query("""
            select r from FunctionalRequirement r
            where r.epic.project.id = :projectId
            order by r.id asc
            """)
    List<FunctionalRequirement> findAllByProjectId(@Param("projectId") Long projectId);

    @Query("""
            select distinct r from FunctionalRequirement r
            left join fetch r.testCases
            where r.sprint.id = :sprintId
            """)
    List<FunctionalRequirement> findBoardRowsBySprintId(@Param("sprintId") Long sprintId);
}
