package com.tenpearls.contactmanagement.service;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tenpearls.contactmanagement.dto.ContactRequest;
import com.tenpearls.contactmanagement.dto.ContactResponse;
import com.tenpearls.contactmanagement.dto.EmailEntry;
import com.tenpearls.contactmanagement.dto.PageResponse;
import com.tenpearls.contactmanagement.dto.PhoneEntry;
import com.tenpearls.contactmanagement.entity.Contact;
import com.tenpearls.contactmanagement.entity.User;
import com.tenpearls.contactmanagement.exception.InvalidCredentialsException;
import com.tenpearls.contactmanagement.exception.InvalidRequestException;
import com.tenpearls.contactmanagement.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.repository.ContactRepository;
import com.tenpearls.contactmanagement.repository.UserRepository;

@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_SEARCH_LENGTH = 100;

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;

    public ContactService(ContactRepository contactRepository, UserRepository userRepository) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ContactResponse> list(Long ownerId, String search, int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be 0 or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }
        // Spring Data cannot handle row offsets above Integer.MAX_VALUE
        if ((long) page * size > Integer.MAX_VALUE) {
            throw new InvalidRequestException("Page is out of range");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("lastName", "firstName", "id"));
        String term = search == null ? "" : search.trim();

        Page<Contact> result;
        if (term.isEmpty()) {
            result = contactRepository.findByOwnerId(ownerId, pageable);
        } else {
            if (term.length() > MAX_SEARCH_LENGTH) {
                throw new InvalidRequestException(
                        "Search text must be at most " + MAX_SEARCH_LENGTH + " characters");
            }
            result = contactRepository.search(ownerId, toLikePattern(term), pageable);
        }
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public ContactResponse get(Long ownerId, Long contactId) {
        return toResponse(findOwned(ownerId, contactId));
    }

    @Transactional
    public ContactResponse create(Long ownerId, ContactRequest request) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new InvalidCredentialsException("User no longer exists"));

        Contact contact = new Contact(owner, request.firstName(), request.lastName(), request.title());
        applyChildren(contact, request);

        Contact saved = contactRepository.save(contact);
        log.info("Contact created: id={}, ownerId={}", saved.getId(), ownerId);
        return toResponse(saved);
    }

    @Transactional
    public ContactResponse update(Long ownerId, Long contactId, ContactRequest request) {
        // The row lock is held until the transaction ends, so concurrent updates run one after another
        Contact contact = findOwnedForUpdate(ownerId, contactId);

        contact.updateDetails(request.firstName(), request.lastName(), request.title());
        contact.clearEmails();
        contact.clearPhones();
        applyChildren(contact, request);

        // Flush first so the lifecycle callbacks have run and the response shows the stored timestamps
        Contact saved = contactRepository.saveAndFlush(contact);
        log.info("Contact updated: id={}, ownerId={}", saved.getId(), ownerId);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long ownerId, Long contactId) {
        Contact contact = findOwnedForUpdate(ownerId, contactId);
        contactRepository.delete(contact);
        log.info("Contact deleted: id={}, ownerId={}", contactId, ownerId);
    }

    /**
     * Contacts are always looked up together with their owner. A contact that belongs to
     * someone else is reported as "not found", so its existence is not revealed.
     */
    private Contact findOwned(Long ownerId, Long contactId) {
        return contactRepository.findByIdAndOwnerId(contactId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
    }

    private Contact findOwnedForUpdate(Long ownerId, Long contactId) {
        return contactRepository.findByIdAndOwnerIdForUpdate(contactId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
    }

    private void applyChildren(Contact contact, ContactRequest request) {
        request.emails().forEach(email -> contact.addEmail(email.address(), email.label()));
        request.phones().forEach(phone -> contact.addPhone(phone.number(), phone.label()));
    }

    private ContactResponse toResponse(Contact contact) {
        return new ContactResponse(
                contact.getId(),
                contact.getFirstName(),
                contact.getLastName(),
                contact.getTitle(),
                contact.getEmails().stream()
                        .map(email -> new EmailEntry(email.getAddress(), email.getLabel()))
                        .toList(),
                contact.getPhones().stream()
                        .map(phone -> new PhoneEntry(phone.getNumber(), phone.getLabel()))
                        .toList(),
                contact.getCreatedAt(),
                contact.getUpdatedAt());
    }

    /** Builds a lowercase LIKE pattern, escaping wildcard characters with '!' as the escape character. */
    private String toLikePattern(String term) {
        String escaped = term.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_")
                .replace("[", "![");
        return "%" + escaped + "%";
    }
}