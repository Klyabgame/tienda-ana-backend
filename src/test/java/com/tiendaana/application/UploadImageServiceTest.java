package com.tiendaana.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.tiendaana.application.command.UploadImageCommand;
import com.tiendaana.application.port.out.ImageOptimizerPort;
import com.tiendaana.application.port.out.ImageStoragePort;
import com.tiendaana.application.result.OptimizedImage;
import com.tiendaana.application.result.StoredImage;
import com.tiendaana.application.service.UploadImageService;
import com.tiendaana.domain.exception.ImageStorageException;
import com.tiendaana.domain.exception.ImageStorageException.Reason;
import com.tiendaana.domain.exception.InvalidImageException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UploadImageServiceTest {

    private static final byte[] ORIGINAL = {1, 2, 3};
    private static final OptimizedImage OPTIMIZED = new OptimizedImage(new byte[] {9, 9}, "image/jpeg", "jpg");

    @Mock
    private ImageOptimizerPort optimizer;

    @Mock
    private ImageStoragePort storage;

    private UploadImageService service() {
        return new UploadImageService(optimizer, storage);
    }

    @Test
    void optimizesThenUploadsTheResultWithAGeneratedName() {
        UUID fileId = UUID.randomUUID();
        when(optimizer.optimize(ORIGINAL)).thenReturn(OPTIMIZED);
        when(storage.upload(any(), anyString(), anyString(), anyString())).thenReturn(new StoredImage(fileId));

        StoredImage stored = service().upload(new UploadImageCommand(ORIGINAL));

        assertThat(stored.fileId()).isEqualTo(fileId);
        ArgumentCaptor<String> filename = ArgumentCaptor.forClass(String.class);
        verify(storage).upload(eq(OPTIMIZED.content()), filename.capture(), eq("image/jpeg"), eq("/product"));
        assertThat(filename.getValue()).matches("[0-9a-f-]{36}\\.jpg");
    }

    @Test
    void rejectsEmptyAndOversizedFilesWithoutTouchingThePorts() {
        assertThatThrownBy(() -> service().upload(new UploadImageCommand(new byte[0])))
                .isInstanceOf(InvalidImageException.class).hasMessageContaining("vacío");
        assertThatThrownBy(() -> service().upload(new UploadImageCommand(null)))
                .isInstanceOf(InvalidImageException.class);
        assertThatThrownBy(() -> service().upload(
                new UploadImageCommand(new byte[UploadImageService.MAX_UPLOAD_BYTES + 1])))
                .isInstanceOf(InvalidImageException.class).hasMessageContaining("10 MB");
        verifyNoInteractions(optimizer, storage);
    }

    @Test
    void anInvalidImageIsNeverUploaded() {
        when(optimizer.optimize(ORIGINAL)).thenThrow(new InvalidImageException("Formato no admitido"));

        assertThatThrownBy(() -> service().upload(new UploadImageCommand(ORIGINAL)))
                .isInstanceOf(InvalidImageException.class);
        verify(storage, never()).upload(any(), any(), any(), any());
    }

    @Test
    void storageFailuresPropagate() {
        when(optimizer.optimize(ORIGINAL)).thenReturn(OPTIMIZED);
        when(storage.upload(any(), anyString(), anyString(), anyString()))
                .thenThrow(new ImageStorageException(Reason.QUOTA_EXCEEDED, "lleno"));

        assertThatThrownBy(() -> service().upload(new UploadImageCommand(ORIGINAL)))
                .isInstanceOfSatisfying(ImageStorageException.class,
                        exception -> assertThat(exception.reason()).isEqualTo(Reason.QUOTA_EXCEEDED));
    }
}
