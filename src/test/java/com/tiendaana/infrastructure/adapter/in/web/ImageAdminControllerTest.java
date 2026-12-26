package com.tiendaana.infrastructure.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiendaana.application.command.UploadImageCommand;
import com.tiendaana.application.port.in.UploadImageUseCase;
import com.tiendaana.application.result.StoredImage;
import com.tiendaana.domain.exception.ImageStorageException;
import com.tiendaana.domain.exception.ImageStorageException.Reason;
import com.tiendaana.domain.exception.InvalidImageException;
import com.tiendaana.infrastructure.adapter.in.web.security.ProblemDetailSecurityHandler;
import com.tiendaana.infrastructure.config.JwtConfig;
import com.tiendaana.infrastructure.config.SecurityConfig;
import com.tiendaana.infrastructure.config.StorageConfig;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;

@WebMvcTest(ImageAdminController.class)
@Import({SecurityConfig.class, JwtConfig.class, StorageConfig.class, ProblemDetailSecurityHandler.class,
        GlobalExceptionHandler.class})
@ActiveProfiles("local")
class ImageAdminControllerTest {

    private static final String IMAGES = "/api/v1/admin/images";
    private static final UUID FILE_ID = UUID.fromString("6f0c6f0e-8a52-4c1b-9f0e-1a2b3c4d5e6f");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UploadImageUseCase uploadImage;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "foto.jpg", "image/jpeg", content);
    }

    @Test
    void requiresAuthenticationAndAnAdministrativeRole() throws Exception {
        mvc.perform(multipart(IMAGES).file(file(new byte[] {1}))).andExpect(status().isUnauthorized());
        mvc.perform(multipart(IMAGES).file(file(new byte[] {1})).with(role("CLIENTE")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(uploadImage);
    }

    @Test
    void editorsAndAdminsUploadAndGetThePublicUrl() throws Exception {
        when(uploadImage.upload(any())).thenReturn(new StoredImage(FILE_ID));

        for (String role : new String[] {"EDITOR", "ADMIN"}) {
            mvc.perform(multipart(IMAGES).file(file(new byte[] {1, 2, 3})).with(role(role)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.fileId").value(FILE_ID.toString()))
                    .andExpect(jsonPath("$.url").value("https://storage-app.orealy.xyz/f/" + FILE_ID));
        }
        ArgumentCaptor<UploadImageCommand> command = ArgumentCaptor.forClass(UploadImageCommand.class);
        verify(uploadImage, org.mockito.Mockito.times(2)).upload(command.capture());
        assertThat(command.getValue().content()).containsExactly(1, 2, 3);
    }

    @Test
    void aMissingFilePartIs400() throws Exception {
        mvc.perform(multipart(IMAGES).with(role("EDITOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("file: es obligatorio"));
    }

    @Test
    void invalidImagesAre400WithTheirReason() throws Exception {
        when(uploadImage.upload(any())).thenThrow(new InvalidImageException("Formato no admitido"));

        mvc.perform(multipart(IMAGES).file(file(new byte[] {1})).with(role("EDITOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Imagen inválida"))
                .andExpect(jsonPath("$.detail").value("Formato no admitido"));
    }

    @Test
    void storageProblemsAreMappedWithoutLeakingDetails() throws Exception {
        when(uploadImage.upload(any()))
                .thenThrow(new ImageStorageException(Reason.QUOTA_EXCEEDED, "El almacenamiento de imágenes está lleno"))
                .thenThrow(new ImageStorageException(Reason.NOT_CONFIGURED, "no configurado"))
                .thenThrow(new ImageStorageException(Reason.UNAUTHORIZED, "no disponible"))
                .thenThrow(new ImageStorageException(Reason.UNAVAILABLE, "no disponible"));

        mvc.perform(multipart(IMAGES).file(file(new byte[] {1})).with(role("EDITOR")))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(multipart(IMAGES).file(file(new byte[] {1})).with(role("EDITOR")))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(multipart(IMAGES).file(file(new byte[] {1})).with(role("EDITOR")))
                .andExpect(status().isBadGateway());
        mvc.perform(multipart(IMAGES).file(file(new byte[] {1})).with(role("EDITOR")))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Almacenamiento de imágenes no disponible"));
    }

    @Test
    void oversizedUploadsAre413() throws Exception {
        when(uploadImage.upload(any())).thenThrow(new MaxUploadSizeExceededException(10 * 1024 * 1024));

        mvc.perform(multipart(IMAGES).file(file(new byte[] {1})).with(role("EDITOR")))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.title").value("Archivo demasiado grande"));
    }
}
