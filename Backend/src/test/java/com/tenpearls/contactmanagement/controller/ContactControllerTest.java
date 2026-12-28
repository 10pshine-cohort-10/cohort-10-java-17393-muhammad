package com.tenpearls.contactmanagement.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.tenpearls.contactmanagement.dto.ContactRequest;
import com.tenpearls.contactmanagement.dto.ContactResponse;
import com.tenpearls.contactmanagement.dto.EmailEntry;
import com.tenpearls.contactmanagement.dto.PageResponse;
import com.tenpearls.contactmanagement.dto.PhoneEntry;
import com.tenpearls.contactmanagement.entity.EmailLabel;
import com.tenpearls.contactmanagement.entity.PhoneLabel;
import com.tenpearls.contactmanagement.exception.GlobalExceptionHandler;
import com.tenpearls.contactmanagement.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.service.ContactService;

@ExtendWith(MockitoExtension.class)
class ContactControllerTest {

    private static final Long USER_ID = 7L;

    @Mock
    private ContactService contactService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ContactController(contactService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();

        // The logged-in user: a JWT whose subject is the user id
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("7").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ---------- list ----------

    @Test
    void list_withoutParameters_usesDefaultsAndReturnsThePage() throws Exception {
        when(contactService.list(USER_ID, null, 0, 10))
                .thenReturn(new PageResponse<>(List.of(sampleContact(5L)), 0, 10, 1, 1));

        mockMvc.perform(get("/api/contacts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("Ali"))
                .andExpect(jsonPath("$.content[0].emails[0].label").value("WORK"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void list_withSearchAndPaging_passesTheParametersToTheService() throws Exception {
        when(contactService.list(USER_ID, "khan", 2, 5))
                .thenReturn(new PageResponse<>(List.of(), 2, 5, 11, 3));

        mockMvc.perform(get("/api/contacts")
                        .param("search", "khan")
                        .param("page", "2")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    void list_nonNumericPage_returns400() throws Exception {
        mockMvc.perform(get("/api/contacts").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'page'"));

        verifyNoInteractions(contactService);
    }

    // ---------- get ----------

    @Test
    void get_existingContact_returns200() throws Exception {
        when(contactService.get(USER_ID, 5L)).thenReturn(sampleContact(5L));

        mockMvc.perform(get("/api/contacts/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.lastName").value("Khan"))
                .andExpect(jsonPath("$.phones[0].number").value("+923001234567"));
    }

    @Test
    void get_missingOrForeignContact_returns404() throws Exception {
        when(contactService.get(USER_ID, 99L)).thenThrow(new ResourceNotFoundException("Contact not found"));

        mockMvc.perform(get("/api/contacts/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Contact not found"));
    }

    // ---------- create ----------

    @Test
    void create_validRequest_returns201WithLocationAndNormalizedInput() throws Exception {
        when(contactService.create(eq(USER_ID), any(ContactRequest.class))).thenReturn(sampleContact(10L));

        mockMvc.perform(post("/api/contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"  Ali \",\"lastName\":\" Khan\",\"title\":\"  \","
                                + "\"emails\":[{\"address\":\"  ALI@Example.com \",\"label\":\"WORK\"}],"
                                + "\"phones\":[{\"number\":\" +923001234567 \",\"label\":\"PERSONAL\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/contacts/10"))
                .andExpect(jsonPath("$.id").value(10));

        ArgumentCaptor<ContactRequest> request = ArgumentCaptor.forClass(ContactRequest.class);
        verify(contactService).create(eq(USER_ID), request.capture());
        assertThat(request.getValue().firstName()).isEqualTo("Ali");
        assertThat(request.getValue().lastName()).isEqualTo("Khan");
        assertThat(request.getValue().title()).isNull();
        assertThat(request.getValue().emails()).hasSize(1);
        assertThat(request.getValue().emails().get(0).address()).isEqualTo("ali@example.com");
        assertThat(request.getValue().phones().get(0).number()).isEqualTo("+923001234567");
    }

    @Test
    void create_missingFirstName_returns400WithFieldError() throws Exception {
        mockMvc.perform(post("/api/contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Khan\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").value("First name is required"));

        verifyNoInteractions(contactService);
    }

    @Test
    void create_unknownEmailLabel_returns400() throws Exception {
        mockMvc.perform(post("/api/contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ali\",\"lastName\":\"Khan\","
                                + "\"emails\":[{\"address\":\"a@example.com\",\"label\":\"SECRET-VALUE-123\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or missing request body"));

        verifyNoInteractions(contactService);
    }

    @Test
    void create_moreThanTenEmails_returns400() throws Exception {
        String email = "{\"address\":\"a@example.com\",\"label\":\"WORK\"}";
        String emails = String.join(",", Collections.nCopies(11, email));

        mockMvc.perform(post("/api/contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ali\",\"lastName\":\"Khan\",\"emails\":[" + emails + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.emails").exists());

        verifyNoInteractions(contactService);
    }

    // ---------- update ----------

    @Test
    void update_validRequest_returns200() throws Exception {
        when(contactService.update(eq(USER_ID), eq(5L), any(ContactRequest.class))).thenReturn(sampleContact(5L));

        mockMvc.perform(put("/api/contacts/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ali\",\"lastName\":\"Khan\",\"title\":\"Engineer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void update_missingOrForeignContact_returns404() throws Exception {
        when(contactService.update(eq(USER_ID), eq(99L), any(ContactRequest.class)))
                .thenThrow(new ResourceNotFoundException("Contact not found"));

        mockMvc.perform(put("/api/contacts/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ali\",\"lastName\":\"Khan\"}"))
                .andExpect(status().isNotFound());
    }

    // ---------- delete ----------

    @Test
    void delete_existingContact_returns204() throws Exception {
        mockMvc.perform(delete("/api/contacts/5"))
                .andExpect(status().isNoContent());

        verify(contactService).delete(USER_ID, 5L);
    }

    @Test
    void delete_missingOrForeignContact_returns404() throws Exception {
        org.mockito.Mockito.doThrow(new ResourceNotFoundException("Contact not found"))
                .when(contactService).delete(USER_ID, 99L);

        mockMvc.perform(delete("/api/contacts/99"))
                .andExpect(status().isNotFound());
    }

    // ---------- helpers ----------

    private static ContactResponse sampleContact(Long id) {
        return new ContactResponse(id, "Ali", "Khan", "Engineer",
                List.of(new EmailEntry("ali@example.com", EmailLabel.WORK)),
                List.of(new PhoneEntry("+923001234567", PhoneLabel.PERSONAL)),
                null, null);
    }
}