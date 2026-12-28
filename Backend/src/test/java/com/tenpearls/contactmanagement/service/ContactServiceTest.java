package com.tenpearls.contactmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.tenpearls.contactmanagement.dto.ContactRequest;
import com.tenpearls.contactmanagement.dto.ContactResponse;
import com.tenpearls.contactmanagement.dto.EmailEntry;
import com.tenpearls.contactmanagement.dto.PageResponse;
import com.tenpearls.contactmanagement.dto.PhoneEntry;
import com.tenpearls.contactmanagement.entity.Contact;
import com.tenpearls.contactmanagement.entity.EmailLabel;
import com.tenpearls.contactmanagement.entity.PhoneLabel;
import com.tenpearls.contactmanagement.entity.User;
import com.tenpearls.contactmanagement.exception.InvalidCredentialsException;
import com.tenpearls.contactmanagement.exception.InvalidRequestException;
import com.tenpearls.contactmanagement.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.repository.ContactRepository;
import com.tenpearls.contactmanagement.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    private static final Long OWNER_ID = 1L;
    private static final Sort EXPECTED_SORT = Sort.by("lastName", "firstName", "id");

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    private final User owner = userWithId(OWNER_ID);

    // ---------- list: input limits ----------

    @Test
    void list_negativePage_throwsInvalidRequest() {
        assertThatThrownBy(() -> contactService.list(OWNER_ID, null, -1, 10))
                .isInstanceOf(InvalidRequestException.class);

        verifyNoInteractions(contactRepository);
    }

    @Test
    void list_sizeZero_throwsInvalidRequest() {
        assertThatThrownBy(() -> contactService.list(OWNER_ID, null, 0, 0))
                .isInstanceOf(InvalidRequestException.class);

        verifyNoInteractions(contactRepository);
    }

    @Test
    void list_sizeAboveMaximum_throwsInvalidRequest() {
        assertThatThrownBy(() -> contactService.list(OWNER_ID, null, 0, 101))
                .isInstanceOf(InvalidRequestException.class);

        verifyNoInteractions(contactRepository);
    }

    @Test
    void list_offsetBeyondIntegerRange_throwsInvalidRequest() {
        // 21474837 * 100 = 2147483700, above Integer.MAX_VALUE
        assertThatThrownBy(() -> contactService.list(OWNER_ID, null, 21474837, 100))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("out of range");

        verifyNoInteractions(contactRepository);
    }

    @Test
    void list_largestSupportedOffset_isAccepted() {
        // 21474836 * 100 = 2147483600, still within the integer range
        when(contactRepository.findByOwnerId(eq(OWNER_ID), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<Contact>(
                        List.of(), invocation.getArgument(1, Pageable.class), 0));

        PageResponse<ContactResponse> response = contactService.list(OWNER_ID, null, 21474836, 100);

        assertThat(response.content()).isEmpty();
    }

    @Test
    void list_search_isTooLong_throwsInvalidRequest() {
        String tooLong = "a".repeat(101);

        assertThatThrownBy(() -> contactService.list(OWNER_ID, tooLong, 0, 10))
                .isInstanceOf(InvalidRequestException.class);

        verify(contactRepository, never()).search(any(), any(), any());
    }

    // ---------- list: queries ----------

    @Test
    void list_blankSearch_usesOwnerQueryWithFixedSortAndMapsResults() {
        Contact contact = contactWith(5L);
        when(contactRepository.findByOwnerId(eq(OWNER_ID), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(
                        List.of(contact), invocation.getArgument(1, Pageable.class), 1));

        PageResponse<ContactResponse> response = contactService.list(OWNER_ID, "   ", 0, 10);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(contactRepository).findByOwnerId(eq(OWNER_ID), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(10);
        assertThat(pageable.getValue().getSort()).isEqualTo(EXPECTED_SORT);
        verify(contactRepository, never()).search(any(), any(), any());

        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).firstName()).isEqualTo("Ali");
    }

    @Test
    void list_search_isTrimmedAndLowercased() {
        when(contactRepository.search(eq(OWNER_ID), anyString(), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<Contact>(
                        List.of(), invocation.getArgument(2, Pageable.class), 0));

        contactService.list(OWNER_ID, "  Khan  ", 0, 10);

        verify(contactRepository).search(eq(OWNER_ID), eq("%khan%"), any(Pageable.class));
    }

    @Test
    void list_search_escapesLikeWildcards() {
        when(contactRepository.search(eq(OWNER_ID), anyString(), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<Contact>(
                        List.of(), invocation.getArgument(2, Pageable.class), 0));

        // '!' is the escape character, so it is escaped first, then '%', '_' and '['
        contactService.list(OWNER_ID, "A%_[!b", 0, 10);

        verify(contactRepository).search(eq(OWNER_ID), eq("%a!%!_![!!b%"), any(Pageable.class));
    }

    // ---------- get ----------

    @Test
    void get_ownedContact_returnsDetailsWithEmailsAndPhones() {
        Contact contact = contactWith(5L);
        contact.addEmail("ali@example.com", EmailLabel.WORK);
        contact.addPhone("+923001234567", PhoneLabel.PERSONAL);
        when(contactRepository.findByIdAndOwnerId(5L, OWNER_ID)).thenReturn(Optional.of(contact));

        ContactResponse response = contactService.get(OWNER_ID, 5L);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.lastName()).isEqualTo("Khan");
        assertThat(response.emails()).hasSize(1);
        assertThat(response.emails().get(0).address()).isEqualTo("ali@example.com");
        assertThat(response.emails().get(0).label()).isEqualTo(EmailLabel.WORK);
        assertThat(response.phones()).hasSize(1);
        assertThat(response.phones().get(0).number()).isEqualTo("+923001234567");
        assertThat(response.phones().get(0).label()).isEqualTo(PhoneLabel.PERSONAL);
    }

    @Test
    void get_contactOfAnotherUserOrMissing_throwsNotFound() {
        when(contactRepository.findByIdAndOwnerId(99L, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.get(OWNER_ID, 99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Contact not found");
    }

    // ---------- create ----------

    @Test
    void create_attachesOwnerAndSavesEmailsAndPhones() {
        ContactRequest request = new ContactRequest("Ali", "Khan", "Engineer",
                List.of(new EmailEntry("ali@example.com", EmailLabel.WORK)),
                List.of(new PhoneEntry("+923001234567", PhoneLabel.PERSONAL)));
        when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(contactRepository.save(any(Contact.class))).thenAnswer(invocation -> {
            Contact saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        ContactResponse response = contactService.create(OWNER_ID, request);

        ArgumentCaptor<Contact> saved = ArgumentCaptor.forClass(Contact.class);
        verify(contactRepository).save(saved.capture());
        assertThat(saved.getValue().getOwner()).isSameAs(owner);
        assertThat(saved.getValue().getEmails()).hasSize(1);
        assertThat(saved.getValue().getPhones()).hasSize(1);
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Engineer");
        assertThat(response.emails()).hasSize(1);
    }

    @Test
    void create_userNoLongerExists_throwsInvalidCredentialsAndSavesNothing() {
        ContactRequest request = new ContactRequest("Ali", "Khan", null, List.of(), List.of());
        when(userRepository.findById(OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.create(OWNER_ID, request))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(contactRepository);
    }

    // ---------- update ----------

    @Test
    void update_replacesDetailsEmailsAndPhones_usingTheLockedLookup() {
        Contact existing = contactWith(5L);
        existing.addEmail("old@example.com", EmailLabel.OTHER);
        existing.addPhone("+923009999999", PhoneLabel.HOME);
        when(contactRepository.findByIdAndOwnerIdForUpdate(5L, OWNER_ID)).thenReturn(Optional.of(existing));
        when(contactRepository.saveAndFlush(existing)).thenReturn(existing);

        ContactRequest request = new ContactRequest("Sara", "Ahmed", null,
                List.of(new EmailEntry("sara@example.com", EmailLabel.WORK)), List.of());

        ContactResponse response = contactService.update(OWNER_ID, 5L, request);

        assertThat(response.firstName()).isEqualTo("Sara");
        assertThat(response.lastName()).isEqualTo("Ahmed");
        assertThat(response.title()).isNull();
        assertThat(response.emails()).extracting(EmailEntry::address).containsExactly("sara@example.com");
        assertThat(response.phones()).isEmpty();
        verify(contactRepository, never()).findByIdAndOwnerId(any(), any());
    }

    @Test
    void update_contactOfAnotherUserOrMissing_throwsNotFoundAndSavesNothing() {
        when(contactRepository.findByIdAndOwnerIdForUpdate(99L, OWNER_ID)).thenReturn(Optional.empty());
        ContactRequest request = new ContactRequest("Sara", "Ahmed", null, List.of(), List.of());

        assertThatThrownBy(() -> contactService.update(OWNER_ID, 99L, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(contactRepository, never()).saveAndFlush(any());
    }

    // ---------- delete ----------

    @Test
    void delete_ownedContact_isDeletedUsingTheLockedLookup() {
        Contact contact = contactWith(5L);
        when(contactRepository.findByIdAndOwnerIdForUpdate(5L, OWNER_ID)).thenReturn(Optional.of(contact));

        contactService.delete(OWNER_ID, 5L);

        verify(contactRepository).delete(contact);
    }

    @Test
    void delete_contactOfAnotherUserOrMissing_throwsNotFoundAndDeletesNothing() {
        when(contactRepository.findByIdAndOwnerIdForUpdate(99L, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.delete(OWNER_ID, 99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(contactRepository, never()).delete(any());
    }

    // ---------- helpers ----------

    private static User userWithId(Long id) {
        User user = new User("owner@example.com", null, "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Contact contactWith(Long id) {
        Contact contact = new Contact(owner, "Ali", "Khan", "Engineer");
        ReflectionTestUtils.setField(contact, "id", id);
        ReflectionTestUtils.setField(contact, "createdAt", Instant.parse("2026-01-01T00:00:00Z"));
        ReflectionTestUtils.setField(contact, "updatedAt", Instant.parse("2026-01-01T00:00:00Z"));
        return contact;
    }
}