package com.auth.reglog.repository;

import com.auth.reglog.entity.Token;
import com.auth.reglog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TokenRepository extends JpaRepository<Token, Long> {

    @Query("SELECT t FROM Token t JOIN FETCH t.user WHERE t.token = :token")
    Optional<Token> findByToken(@Param("token") String token);

    boolean existsByToken(String token);

    void deleteByToken(String token);

    void deleteByUser(User user);
}
