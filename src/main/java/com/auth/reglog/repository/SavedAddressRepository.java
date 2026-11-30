package com.auth.reglog.repository;

import com.auth.reglog.entity.SavedAddress;
import com.auth.reglog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SavedAddressRepository extends JpaRepository<SavedAddress, Long> {

    List<SavedAddress> findByUserOrderByIsDefaultDescUpdatedAtDesc(User user);

    Optional<SavedAddress> findByIdAndUser(Long id, User user);

    @Modifying
    @Query("UPDATE SavedAddress a SET a.isDefault = false WHERE a.user = :user")
    int clearDefaultForUser(@Param("user") User user);
}
