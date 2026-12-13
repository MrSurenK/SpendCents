package com.MrSurenK.SpendCentsBackend.repository;


import com.MrSurenK.SpendCentsBackend.model.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserAccountRepo extends JpaRepository<UserAccount,Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.id = :id")
    Optional<UserAccount> findForCategoryMutation(@Param("id") int id);

    boolean existsByEmail(String email);
    boolean existsByUsername(String userName);
    Optional<UserAccount> findByUsername(String username);
}
