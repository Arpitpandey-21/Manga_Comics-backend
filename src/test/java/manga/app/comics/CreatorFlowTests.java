package manga.app.comics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.Filter;
import manga.app.comics.entity.UserEntity;
import manga.app.comics.repository.ChapterRepository;
import manga.app.comics.repository.MangaRepository;
import manga.app.comics.repository.UserRepository;
import manga.app.comics.service.CloudinaryStorageService;
import manga.app.comics.service.JwtService;

@SpringBootTest
class CreatorFlowTests {

    private static final String MOCK_COVER_URL =
            "https://res.cloudinary.com/demo/image/upload/v1/flipleaf/covers/test_cover.png";
    private static final String MOCK_CHAPTER_URL =
            "https://res.cloudinary.com/demo/image/upload/v1/flipleaf/chapters/test_ch1.pdf";

    @DynamicPropertySource
    static void registerTestProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:creator_flow_test;MODE=MySQL;DB_CLOSE_DELAY=-1");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @MockitoBean
    private CloudinaryStorageService cloudinaryStorageService;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MangaRepository mangaRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private UserEntity regularUser;
    private UserEntity otherCreator;
    private UserEntity adminUser;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        chapterRepository.deleteAll();
        mangaRepository.deleteAll();
        userRepository.deleteAll();

        regularUser = createUser("creator_one", "creator1@example.com", "ROLE_USER");
        otherCreator = createUser("creator_two", "creator2@example.com", "ROLE_CREATOR");
        adminUser = createUser("arpit_admin", "arpitpandey8317@gmail.com", "ROLE_ADMIN");
    }

    private UserEntity createUser(String username, String email, String role) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("Password@123"));
        user.setRole(role);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    @Test
    void becomeCreatorIssuesFreshJwtAndGuardsAdminRole() throws Exception {
        String staleUserJwt = jwtService.generateAccessToken(regularUser);

        // Stale ROLE_USER JWT cannot access Creator Studio yet
        mockMvc.perform(get("/api/creator/manga")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staleUserJwt))
                .andExpect(status().isForbidden());

        // Upgrade ROLE_USER -> ROLE_CREATOR and get fresh JWT
        MvcResult result = mockMvc.perform(post("/api/v1/users/become-creator")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staleUserJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_CREATOR"))
                .andExpect(jsonPath("$.email").value("creator1@example.com"))
                .andExpect(jsonPath("$.username").value("creator_one"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String freshJwt = json.get("accessToken").asText();
        assertThat(jwtService.extractRole(freshJwt)).isEqualTo("ROLE_CREATOR");

        // Fresh JWT works immediately on Creator Studio endpoint
        mockMvc.perform(get("/api/creator/manga")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + freshJwt))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        // Admin guard: ROLE_ADMIN must never be downgraded
        String adminJwt = jwtService.generateAccessToken(adminUser);
        mockMvc.perform(post("/api/v1/users/become-creator")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));

        UserEntity reloadedAdmin = userRepository.findByEmail("arpitpandey8317@gmail.com").orElseThrow();
        assertThat(reloadedAdmin.getRole()).isEqualTo("ROLE_ADMIN");
    }

    @Test
    void createMangaWithCoverUploadServeCoverAndEnforceIdorOnChaptersAndDelete() throws Exception {
        // Become creator first
        String creator1Jwt = jwtService.generateAccessToken(
                userRepository.findById(regularUser.getId()).map(u -> {
                    u.setRole("ROLE_CREATOR");
                    return userRepository.save(u);
                }).orElseThrow());
        String creator2Jwt = jwtService.generateAccessToken(otherCreator);
        String adminJwt = jwtService.generateAccessToken(adminUser);

        // Reject spoofed image bytes
        MockMultipartFile badCover = new MockMultipartFile(
                "cover", "fake.png", "image/png", "not-an-image".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/manga")
                        .file(badCover)
                        .param("title", "Fake Cover Manga")
                        .param("author", "Author One")
                        .param("status", "ONGOING")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator1Jwt))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        when(cloudinaryStorageService.uploadCoverImage(any())).thenReturn(MOCK_COVER_URL);
        when(cloudinaryStorageService.uploadChapterPdf(any())).thenReturn(MOCK_CHAPTER_URL);

        // Valid PNG magic bytes
        byte[] pngBytes = new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00 };
        MockMultipartFile validPng = new MockMultipartFile("cover", "cover.png", "image/png", pngBytes);

        MvcResult createResult = mockMvc.perform(multipart("/api/v1/manga")
                        .file(validPng)
                        .param("title", "Crimson Blade")
                        .param("author", "Arpit")
                        .param("description", "Action fantasy")
                        .param("status", "ONGOING")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator1Jwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Crimson Blade"))
                .andExpect(jsonPath("$.status").value("ONGOING"))
                .andExpect(jsonPath("$.creatorUsername").value("creator1@example.com"))
                .andReturn();

        JsonNode createdManga = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long mangaId = createdManga.get("id").asLong();
        String coverUrl = createdManga.get("coverImageUrl").asText();
        assertThat(coverUrl).isEqualTo(MOCK_COVER_URL);

        // Legacy cover endpoint redirects (302 Found) to Cloudinary CDN URL
        mockMvc.perform(get("/api/v1/manga/" + mangaId + "/cover"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, MOCK_COVER_URL));

        // Creator 2 sees 0 series in /api/creator/manga, Creator 1 sees 1
        mockMvc.perform(get("/api/creator/manga")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator2Jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/creator/manga")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator1Jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Creator 1 uploads a PDF chapter
        byte[] pdfBytes = "%PDF-1.4\n%test\n".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile pdfFile = new MockMultipartFile("file", "ch1.pdf", "application/pdf", pdfBytes);

        MvcResult chResult = mockMvc.perform(multipart("/api/v1/manga/" + mangaId + "/chapters")
                        .file(pdfFile)
                        .param("chapterNumber", "1")
                        .param("title", "The Awakening")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator1Jwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chapterNumber").value(1))
                .andExpect(jsonPath("$.pdfUrl").value(MOCK_CHAPTER_URL))
                .andReturn();

        long chapterId = objectMapper.readTree(chResult.getResponse().getContentAsString()).get("id").asLong();

        // Chapter list exposes direct Cloudinary URL for accessible preview chapter, and PDF endpoint 302-redirects
        mockMvc.perform(get("/api/v1/manga/" + mangaId + "/chapters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pdfUrl").value(MOCK_CHAPTER_URL));

        mockMvc.perform(get("/api/v1/manga/" + mangaId + "/chapters/" + chapterId + "/pdf"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, MOCK_CHAPTER_URL));

        // Creator hub reflects chapterCount == 1
        mockMvc.perform(get("/api/creator/manga")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator1Jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].chapterCount").value(1));

        // IDOR checks: Creator 2 cannot delete Creator 1's chapter or manga
        mockMvc.perform(delete("/api/v1/manga/" + mangaId + "/chapters/" + chapterId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator2Jwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/manga/" + mangaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator2Jwt))
                .andExpect(status().isForbidden());

        // Creator 1 can delete own chapter
        mockMvc.perform(delete("/api/v1/manga/" + mangaId + "/chapters/" + chapterId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creator1Jwt))
                .andExpect(status().isNoContent());
        verify(cloudinaryStorageService).deleteByUrl(MOCK_CHAPTER_URL);

        // Admin override can delete Creator 1's manga
        mockMvc.perform(delete("/api/v1/manga/" + mangaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
        verify(cloudinaryStorageService).deleteByUrl(MOCK_COVER_URL);

        mockMvc.perform(get("/api/v1/manga/" + mangaId))
                .andExpect(status().isNotFound());
    }
}
