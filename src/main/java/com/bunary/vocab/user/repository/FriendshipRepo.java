package com.bunary.vocab.user.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bunary.vocab.user.model.Friendship;

public interface FriendshipRepo extends JpaRepository<Friendship, Long> {
        Optional<Friendship> findByRequesterIdAndAddresseeId(UUID requesterId, UUID addresseeId);

        @EntityGraph(attributePaths = { "requester", "addressee" })
        @Query("""
                        SELECT f
                        FROM Friendship f
                        WHERE (f.addressee.id = :userId OR f.requester.id = :userId)
                        AND f.friendshipStatus = 'ACCEPTED'
                        """)
        Page<Friendship> findMyFriends(@Param("userId") UUID userId, Pageable pageable);

        @EntityGraph(attributePaths = { "requester", "addressee" })
        @Query("""
                        SELECT f
                        FROM Friendship f
                        WHERE ((f.addressee.id = :userId AND LOWER(f.requester.fullName) LIKE :pattern)
                            OR (f.requester.id = :userId AND LOWER(f.addressee.fullName) LIKE :pattern))
                        AND f.friendshipStatus = 'ACCEPTED'
                        """)
        Page<Friendship> findMyFriendsByKeyword(
                        @Param("userId") UUID userId,
                        @Param("pattern") String pattern,
                        Pageable pageable);

        @Query("""
                        SELECT f
                        FROM Friendship f
                        WHERE
                        (f.addressee.id = :addresseeId AND f.requester.id = :requesterId)
                        OR
                        (f.addressee.id = :requesterId AND f.requester.id = :addresseeId)
                        """)
        Optional<Friendship> findBetween(@Param("addresseeId") UUID addresseeId, @Param("requesterId") UUID requesterId);

        @Query("""
                        SELECT f
                        FROM Friendship f
                        JOIN FETCH f.requester
                        JOIN FETCH f.addressee
                        WHERE (f.requester.id = :userId OR f.addressee.id = :userId)
                        AND f.friendshipStatus = 'ACCEPTED'
                        """)
        List<Friendship> findAllAcceptedByUserId(@Param("userId") UUID userId);

        @Query("""
                        SELECT f
                        FROM Friendship f
                        JOIN FETCH f.requester
                        JOIN FETCH f.addressee
                        WHERE (f.requester.id = :userId AND f.addressee.id IN :otherIds)
                           OR (f.addressee.id = :userId AND f.requester.id IN :otherIds)
                        """)
        List<Friendship> findAllBetweenUserAndTargets(
                        @Param("userId") UUID userId,
                        @Param("otherIds") List<UUID> otherIds);
}
