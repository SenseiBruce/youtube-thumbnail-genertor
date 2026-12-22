package com.thumbnailgen.controller;

import com.thumbnailgen.service.BatchThumbnailService;
import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.ThumbnailFormat;
import com.thumbnailgen.service.ThumbnailOptions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BatchThumbnailController.class)
class BatchThumbnailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BatchThumbnailService batchThumbnailService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "photo.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});
    private final MockMultipartFile csv = new MockMultipartFile(
            "csv", "titles.csv", "text/csv", "title\nDay 1\nDay 2\n".getBytes(StandardCharsets.UTF_8));

    @Test
    void batch_returnsZipAndPassesTheRequest() throws Exception {
        when(batchThumbnailService.generateZip(any(), any(), any())).thenReturn(new byte[]{5, 6});

        mockMvc.perform(multipart("/api/thumbnail/batch").file(file).file(csv)
                        .param("style", "fun-cyan").param("color", "#FFD700").param("outline", "#000")
                        .param("placement", "left").param("format", "jpeg").param("cta", "")
                        .param("fit", "pad").param("pop", "true"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"thumbnail-batch.zip\""))
                .andExpect(content().bytes(new byte[]{5, 6}));

        ArgumentCaptor<BatchThumbnailService.BatchRequest> request =
                ArgumentCaptor.forClass(BatchThumbnailService.BatchRequest.class);
        ArgumentCaptor<ThumbnailOptions> options = ArgumentCaptor.forClass(ThumbnailOptions.class);
        verify(batchThumbnailService).generateZip(eq(new byte[]{1, 2, 3}), request.capture(), options.capture());
        assertEquals(new BatchThumbnailService.BatchRequest(
                "title\nDay 1\nDay 2\n", "fun-cyan", "#FFD700", "#000", "left"), request.getValue());
        assertEquals(ThumbnailFormat.JPEG, options.getValue().format());
        assertEquals(FitMode.PAD, options.getValue().fit());
        assertNull(options.getValue().cta());
        assertTrue(options.getValue().pop());
    }

    @Test
    void batch_defaultsToPngWithTheDefaultCta() throws Exception {
        when(batchThumbnailService.generateZip(any(), any(), any())).thenReturn(new byte[]{1});

        mockMvc.perform(multipart("/api/thumbnail/batch").file(file).file(csv))
                .andExpect(status().isOk());

        ArgumentCaptor<ThumbnailOptions> options = ArgumentCaptor.forClass(ThumbnailOptions.class);
        verify(batchThumbnailService).generateZip(any(), any(), options.capture());
        assertEquals(ThumbnailOptions.defaults(), options.getValue());
    }

    @Test
    void batch_serviceErrorsAreBadRequests() throws Exception {
        when(batchThumbnailService.generateZip(any(), any(), any()))
                .thenThrow(new IllegalArgumentException("line 3: title is empty"));

        mockMvc.perform(multipart("/api/thumbnail/batch").file(file).file(csv))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("line 3: title is empty"));
    }

    @Test
    void batch_missingCsvIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/batch").file(file))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(batchThumbnailService);
    }

    @Test
    void batch_emptyCsvIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("csv", "titles.csv", "text/csv", new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/batch").file(file).file(empty))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("csv must not be empty"));
        verifyNoInteractions(batchThumbnailService);
    }

    @Test
    void batch_hugeCsvIsBadRequest() throws Exception {
        MockMultipartFile huge = new MockMultipartFile("csv", "titles.csv", "text/csv", new byte[64 * 1024 + 1]);

        mockMvc.perform(multipart("/api/thumbnail/batch").file(file).file(huge))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(batchThumbnailService);
    }

    @Test
    void batch_emptyPhotoIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "photo.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/batch").file(empty).file(csv))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(batchThumbnailService);
    }

    @Test
    void batch_badFormatIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/batch").file(file).file(csv).param("format", "gif"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(batchThumbnailService);
    }
}
