package com.securechat.repository;

import com.securechat.entity.Conversation;
import com.securechat.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA Repository for managing Conversation entity persistence.
 */
@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @Query("SELECT c FROM Conversation c WHERE " +
           "(c.userOne = :userOne AND c.userTwo = :userTwo) OR " +
           "(c.userOne = :userTwo AND c.userTwo = :userOne)")
    Optional<Conversation> findBetweenUsers(@Param("userOne") User userOne, @Param("userTwo") User userTwo);

    @Query("SELECT c FROM Conversation c WHERE c.userOne = :user OR c.userTwo = :user")
    List<Conversation> findAllForUser(@Param("user") User user);
}
