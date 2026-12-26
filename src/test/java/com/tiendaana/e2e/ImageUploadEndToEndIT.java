package com.tiendaana.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiendaana.application.port.out.ImageStoragePort;
import com.tiendaana.application.result.StoredImage;
import com.tiendaana.support.PostgresContainerSupport;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ImageUploadEndToEndIT extends PostgresContainerSupport {

    private static final String STORAGE_URL = "https://storage-app.orealy.xyz/f/";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private ImageStoragePort storage;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from product where slug like 'e2e-img-%'");
    }

    private String adminToken() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@tiendaana.local\",\"password\":\"AdminLocal-2026!\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("accessToken").asString();
    }

    private static byte[] bigJpeg() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3200, 2400, BufferedImage.TYPE_INT_RGB), "jpg", output);
        return output.toByteArray();
    }

    private String categoryId() throws Exception {
        String body = mvc.perform(get("/api/v1/categories")).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get(0).get("id").asString();
    }

    private String product(String slug, String categoryId, String images) {
        return """
                {"slug":"%s","name":"Imagen %s","description":"d","price":10.00,"categoryId":"%s",
                 "images":%s,"featured":false,"variants":[]}
                """.formatted(slug, slug, categoryId, images);
    }

    @Test
    void uploadedImagesTravelAsUrlsInTheUnchangedContractAndAreStoredAsFileIds() throws Exception {
        UUID fileId = UUID.randomUUID();
        when(storage.upload(any(), any(), any(), any())).thenReturn(new StoredImage(fileId));
        String token = adminToken();

        String uploaded = mvc.perform(multipart("/api/v1/admin/images")
                        .file(new MockMultipartFile("file", "foto.jpg", "image/jpeg", bigJpeg()))
                        .header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value(STORAGE_URL + fileId))
                .andReturn().getResponse().getContentAsString();

        ArgumentCaptor<byte[]> sent = ArgumentCaptor.forClass(byte[].class);
        verify(storage).upload(sent.capture(), any(), eq("image/jpeg"), eq("/product"));
        BufferedImage reduced = ImageIO.read(new ByteArrayInputStream(sent.getValue()));
        assertThat(reduced.getWidth()).isEqualTo(1600);
        assertThat(reduced.getHeight()).isEqualTo(1200);

        String url = json.readTree(uploaded).get("url").asString();
        String category = categoryId();
        String images = "[\"/images/products/legacy.svg\",\"" + url + "\"]";
        JsonNode created = json.readTree(mvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(product("e2e-img-uno", category, images)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.images", contains("/images/products/legacy.svg", url)))
                .andReturn().getResponse().getContentAsString());

        assertThat(jdbc.queryForObject("select count(*) from product_image where file_id = ?::uuid and url is null",
                Integer.class, fileId.toString())).isEqualTo(1);
        mvc.perform(get("/api/v1/products/e2e-img-uno"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.images", contains("/images/products/legacy.svg", url)));
        mvc.perform(get("/api/v1/products").param("search", "e2e-img-uno"))
                .andExpect(jsonPath("$.items[0].images[1]").value(url));

        String reordered = "[\"" + url + "\",\"/images/products/legacy.svg\"]";
        mvc.perform(put("/api/v1/admin/products/" + created.get("id").asString())
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(product("e2e-img-uno", category, reordered)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.images", contains(url, "/images/products/legacy.svg")));
    }

    @Test
    void rejectsNonImagesAndKeepsAcceptingTheOldImageFormats() throws Exception {
        String token = adminToken();

        mvc.perform(multipart("/api/v1/admin/images")
                        .file(new MockMultipartFile("file", "virus.jpg", "image/jpeg", new byte[] {'M', 'Z', 1, 2, 3}))
                        .header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Imagen inválida"));
        mvc.perform(post("/api/v1/admin/products").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(product("e2e-img-dos", categoryId(), "[\"https://cdn.example.com/a.png\"]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.images[0]").value("https://cdn.example.com/a.png"));
        mvc.perform(post("/api/v1/admin/images").contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/admin/images")).andExpect(status().isUnauthorized());
    }
}
