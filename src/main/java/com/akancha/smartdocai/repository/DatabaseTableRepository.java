package com.akancha.smartdocai.repository;

import com.akancha.smartdocai.entity.DatabaseTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

@Repository
public interface DatabaseTableRepository extends JpaRepository<DatabaseTable, Long> {

    @Query("select item from DatabaseTable item where item.projectId in (select p.id from Project p where p.userId = :userId)")
    List<DatabaseTable> findAllByOwner(Long userId);

    @Query("select item from DatabaseTable item where item.id = :id and item.projectId in (select p.id from Project p where p.userId = :userId)")
    Optional<DatabaseTable> findByIdAndOwner(Long id, Long userId);

    List<DatabaseTable> findByProjectId(Long projectId);
}
