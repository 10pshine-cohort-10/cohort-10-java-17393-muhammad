package com.tenpearls.contactmanagement.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tenpearls.contactmanagement.entity.Contact;

import jakarta.persistence.LockModeType;

public interface ContactRepository extends JpaRepository<Contact, Long> {

    Page<Contact> findByOwnerId(Long ownerId, Pageable pageable);

    Optional<Contact> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Loads a contact with a row lock held until the transaction ends. Concurrent updates or
     * deletes of the same contact wait here, so each one sees the previous one's committed data.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contact c where c.id = :id and c.owner.id = :ownerId")
    Optional<Contact> findByIdAndOwnerIdForUpdate(@Param("id") Long id, @Param("ownerId") Long ownerId);

    /**
     * Case-insensitive search on first name, last name, or "first last".
     * The pattern must already be lowercased and LIKE-escaped with '!' as the escape character.
     */
    @Query("""
            select c from Contact c
            where c.owner.id = :ownerId
              and (lower(c.firstName) like :pattern escape '!'
                or lower(c.lastName) like :pattern escape '!'
                or lower(concat(c.firstName, ' ', c.lastName)) like :pattern escape '!')
            """)
    Page<Contact> search(@Param("ownerId") Long ownerId,
            @Param("pattern") String pattern, Pageable pageable);
}