package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.Invitation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InvitationRepository extends JpaRepository<Invitation,Long> {
    Optional<Invitation> findByEmailAndCode(String email, String code);

    Page<Invitation> findByInvitedBy_Id(Long invitedById, Pageable pageable);
}
