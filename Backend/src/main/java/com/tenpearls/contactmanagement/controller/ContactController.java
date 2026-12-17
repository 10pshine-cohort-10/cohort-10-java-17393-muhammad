package com.tenpearls.contactmanagement.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tenpearls.contactmanagement.dto.ContactRequest;
import com.tenpearls.contactmanagement.dto.ContactResponse;
import com.tenpearls.contactmanagement.dto.PageResponse;
import com.tenpearls.contactmanagement.service.ContactService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping
    public PageResponse<ContactResponse> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return contactService.list(userId(jwt), search, page, size);
    }

    @GetMapping("/{id}")
    public ContactResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return contactService.get(userId(jwt), id);
    }

    @PostMapping
    public ResponseEntity<ContactResponse> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ContactRequest request) {
        ContactResponse created = contactService.create(userId(jwt), request);
        return ResponseEntity.created(URI.create("/api/contacts/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ContactResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody ContactRequest request) {
        return contactService.update(userId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        contactService.delete(userId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}