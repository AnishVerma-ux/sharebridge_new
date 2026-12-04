
package com.foodbridge.repository;

import com.foodbridge.entity.FoodDonation;
import com.foodbridge.enums.DonationStatus;
import com.foodbridge.enums.DonationRequestStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface FoodDonationRepository extends JpaRepository<FoodDonation, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM FoodDonation d WHERE d.id = :id")
    Optional<FoodDonation> findByIdForUpdate(@Param("id") Long id);


    // Fetch available donations that have not expired
    @Query("""
        SELECT d
        FROM FoodDonation d
        LEFT JOIN d.donationRequest dr
        LEFT JOIN dr.ngo n
        WHERE d.status = :status
        AND (
            UPPER(d.category) <> 'FOOD'
            OR (
                d.expiryTime IS NOT NULL
                AND d.expiryTime > CURRENT_TIMESTAMP
            )
        )
        AND (
            dr IS NULL
            OR (
                n.id = :ngoId
                AND dr.status = :requestStatus
            )
        )
        """)
    Page<FoodDonation> findAvailableNotExpired(
            @Param("status") DonationStatus status,
            @Param("ngoId") Long ngoId,
            @Param("requestStatus") DonationRequestStatus requestStatus,
            Pageable pageable
    );


    // Fetch donations created by a donor
    List<FoodDonation> findByDonor_IdOrderByIdDesc(Long donorId);


    // Fetch donations accepted by an NGO
    List<FoodDonation> findByNgo_IdOrderByIdDesc(Long ngoId);


    // Fetch donations available for volunteers
    @Query("""
        SELECT d
        FROM FoodDonation d
        WHERE (
            (d.status = com.foodbridge.enums.DonationStatus.ACCEPTED
             AND d.volunteer IS NULL)
            OR
            (d.volunteer.id = :volunteerId
             AND d.status IN :assignedStatuses)
        )
        ORDER BY d.id DESC
        """)
    Page<FoodDonation> findVolunteerQueue(
            @Param("volunteerId") Long volunteerId,
            @Param("assignedStatuses") List<DonationStatus> assignedStatuses,
            Pageable pageable
    );
}
