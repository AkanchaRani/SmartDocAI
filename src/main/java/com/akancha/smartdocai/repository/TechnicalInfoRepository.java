package com.akancha.smartdocai.repository;

import com.akancha.smartdocai.entity.TechnicalInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

@Repository
public interface TechnicalInfoRepository extends JpaRepository<TechnicalInfo, Long> {

    @Query("select item from TechnicalInfo item where item.projectId in (select p.id from Project p where p.userId = :userId)")
    List<TechnicalInfo> findAllByOwner(Long userId);

    @Query("select item from TechnicalInfo item where item.id = :id and item.projectId in (select p.id from Project p where p.userId = :userId)")
    Optional<TechnicalInfo> findByIdAndOwner(Long id, Long userId);

    List<TechnicalInfo> findByProjectId(Long projectId);
}
