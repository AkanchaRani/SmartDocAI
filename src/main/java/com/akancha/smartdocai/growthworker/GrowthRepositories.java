package com.akancha.smartdocai.growthworker;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import java.util.List;
import java.util.Optional;

interface BusinessRepository extends JpaRepository<Business, Long> {
    List<Business> findAllByOwnerIdOrderByIdAsc(Long ownerId);
    Optional<Business> findByIdAndOwnerId(Long id, Long ownerId);
    Optional<Business> findByOwnerIdAndSampleOwner(Long ownerId, Long sampleOwner);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Business b where b.id = :id and b.ownerId = :ownerId")
    Optional<Business> lockOwned(Long id, Long ownerId);
}

@NoRepositoryBean
interface BusinessRecords<T extends BusinessRecord> extends JpaRepository<T, Long> {
    List<T> findAllByBusinessIdOrderByIdAsc(Long businessId);
    Optional<T> findByIdAndBusinessId(Long id, Long businessId);
}

interface GrowthProductRepository extends BusinessRecords<ProductRecord> {}
interface GrowthCustomerRepository extends BusinessRecords<CustomerRecord> {}
interface GrowthPurchaseRepository extends BusinessRecords<PurchaseRecord> {
    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "lines")
    List<PurchaseRecord> findAllByBusinessIdOrderByIdAsc(Long businessId);
}
interface GrowthEnquiryRepository extends BusinessRecords<EnquiryRecord> {}
interface GrowthInteractionRepository extends BusinessRecords<InteractionRecord> {}
interface GrowthPolicyRepository extends BusinessRecords<PolicyRecord> {}
interface GrowthGoalRepository extends BusinessRecords<GoalRecord> {
    Optional<GoalRecord> findByBusinessId(Long businessId);
}
