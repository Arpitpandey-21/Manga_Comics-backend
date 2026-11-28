package manga.app.comics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.Filter;
import manga.app.comics.entity.ChapterEntity;
import manga.app.comics.entity.MangaEntity;
import manga.app.comics.entity.MangaStatus;
import manga.app.comics.entity.UserEntity;
import manga.app.comics.repository.ChapterRepository;
import manga.app.comics.repository.MangaRepository;
import manga.app.comics.repository.ManualPaymentRequestRepository;
import manga.app.comics.repository.UserMangaUnlockRepository;
import manga.app.comics.repository.UserRepository;
import manga.app.comics.service.JwtService;

@SpringBootTest
class ManualPaymentFlowTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTestProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:manual_payment_test;MODE=MySQL;DB_CLOSE_DELAY=-1");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("app.upload.dir", () -> tempDir.resolve("chapters").toString());
        registry.add("app.cover.upload.dir", () -> tempDir.resolve("covers").toString());
    }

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
    private ManualPaymentRequestRepository paymentRequestRepository;

    @Autowired
    private UserMangaUnlockRepository unlockRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private UserEntity reader;
    private UserEntity otherReader;
    private UserEntity creator;
    private UserEntity admin;
    private MangaEntity manga;
    private MangaEntity secondManga;
    private ChapterEntity ch3;
    private ChapterEntity ch4;
    private ChapterEntity ch16;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        unlockRepository.deleteAll();
        paymentRequestRepository.deleteAll();
        chapterRepository.deleteAll();
        mangaRepository.deleteAll();
        userRepository.deleteAll();

        reader = createUser("reader1", "reader1@example.com", "ROLE_USER");
        otherReader = createUser("reader2", "reader2@example.com", "ROLE_USER");
        creator = createUser("creator1", "creator@example.com", "ROLE_CREATOR");
        admin = createUser("admin1", "arpitpandey8317@gmail.com", "ROLE_ADMIN");

        manga = new MangaEntity();
        manga.setTitle("Shadow Monarch");
        manga.setAuthor("Author A");
        manga.setCreatorUsername(creator.getEmail());
        manga.setStatus(MangaStatus.ONGOING);
        manga = mangaRepository.save(manga);

        secondManga = new MangaEntity();
        secondManga.setTitle("Sky Piercer");
        secondManga.setAuthor("Author B");
        secondManga.setCreatorUsername(creator.getEmail());
        secondManga.setStatus(MangaStatus.ONGOING);
        secondManga = mangaRepository.save(secondManga);

        Path pdfFile = tempDir.resolve("sample.pdf");
        Files.write(pdfFile, "%PDF-1.4\n%sample\n".getBytes(StandardCharsets.US_ASCII));

        ch3 = saveChapter(manga, 3, "Chapter 3", pdfFile);
        ch4 = saveChapter(manga, 4, "Chapter 4", pdfFile);
        ch16 = saveChapter(manga, 16, "Chapter 16", pdfFile);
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

    private ChapterEntity saveChapter(MangaEntity m, int number, String title, Path pdfFile) {
        ChapterEntity chapter = new ChapterEntity();
        chapter.setManga(m);
        chapter.setChapterNumber(number);
        chapter.setTitle(title);
        chapter.setPdfPath(pdfFile.toString());
        return chapterRepository.save(chapter);
    }

    @Test
    void chapterAccessTiersAndManualUpiApprovalLifecycle() throws Exception {
        String readerJwt = jwtService.generateAccessToken(reader);
        String otherReaderJwt = jwtService.generateAccessToken(otherReader);
        String creatorJwt = jwtService.generateAccessToken(creator);
        String adminJwt = jwtService.generateAccessToken(admin);

        // 1. Public status check
        mockMvc.perform(get("/api/v1/payments/status/" + manga.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlocked").value(false))
                .andExpect(jsonPath("$.freeChapterLimit").value(15))
                .andExpect(jsonPath("$.unlockPriceInr").value(15))
                .andExpect(jsonPath("$.upiId").value("yourmerchant@okaxis"));

        // 2. Guest access: Ch 3 allowed, Ch 4 -> 401 LOGIN_REQUIRED, Ch 16 -> 401 LOGIN_REQUIRED
        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch3.getId() + "/pdf"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch4.getId() + "/pdf"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"));

        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch16.getId() + "/pdf"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"));

        // 3. Logged-in reader: Ch 4 allowed, Ch 16 -> 402 PAYMENT_REQUIRED
        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch4.getId() + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch16.getId() + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.code").value("PAYMENT_REQUIRED"))
                .andExpect(jsonPath("$.freeChapterLimit").value(15))
                .andExpect(jsonPath("$.unlockPriceInr").value(15))
                .andExpect(jsonPath("$.pending").value(false));

        // 4. Creator & Admin always bypass paywall
        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch16.getId() + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch16.getId() + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk());

        // 5. Unlock request with ONLY mangaId via /request-unlock succeeds (201 Created, no UTR needed)
        MvcResult submitResult = mockMvc.perform(post("/api/v1/payments/request-unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mangaId\":" + manga.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("reader1"))
                .andExpect(jsonPath("$.userEmail").value("reader1@example.com"))
                .andExpect(jsonPath("$.amountInr").value(15))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long requestId = objectMapper.readTree(submitResult.getResponse().getContentAsString())
                .get("requestId").asLong();

        // 6. Duplicate pending request via /submit-utr -> 409
        mockMvc.perform(post("/api/v1/payments/submit-utr")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mangaId\":" + manga.getId() + "}"))
                .andExpect(status().isConflict());

        // 7. Another user can submit unlock request for secondManga without UTR
        mockMvc.perform(post("/api/v1/payments/request-unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherReaderJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mangaId\":" + secondManga.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("reader2"));

        // 8. Status shows pending=true
        mockMvc.perform(get("/api/v1/payments/status/" + manga.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(true));

        // 9. Non-admin cannot access admin endpoints
        mockMvc.perform(get("/api/admin/payments/requests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt))
                .andExpect(status().isForbidden());

        // 10. Admin sees pending requests with username + mangaTitle and approves reader1's request
        mockMvc.perform(get("/api/admin/payments/requests?status=PENDING")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].mangaTitle").value("Shadow Monarch"))
                .andExpect(jsonPath("$[1].username").value("reader1"));

        mockMvc.perform(post("/api/admin/payments/requests/" + requestId + "/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 12. Reader now has unlocked=true and direct Chapter 16 PDF access
        mockMvc.perform(get("/api/v1/payments/status/" + manga.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlocked").value(true))
                .andExpect(jsonPath("$.pending").value(false));

        mockMvc.perform(get("/api/v1/manga/" + manga.getId() + "/chapters/" + ch16.getId() + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt))
                .andExpect(status().isOk());

        // 12. Already unlocked -> request-unlock returns 409
        mockMvc.perform(post("/api/v1/payments/request-unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mangaId\":" + manga.getId() + "}"))
                .andExpect(status().isConflict());

        // 13. Admin rejection flow + lastRejectionReason
        MvcResult rejectSub = mockMvc.perform(post("/api/v1/payments/request-unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherReaderJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mangaId\":" + manga.getId() + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long rejectReqId = objectMapper.readTree(rejectSub.getResponse().getContentAsString())
                .get("requestId").asLong();

        mockMvc.perform(post("/api/admin/payments/requests/" + rejectReqId + "/reject")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"UTR not matched in bank statement\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/v1/payments/status/" + manga.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherReaderJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlocked").value(false))
                .andExpect(jsonPath("$.pending").value(false))
                .andExpect(jsonPath("$.lastRejectionReason").value("UTR not matched in bank statement"));

        // 15. Admin live config update via PATCH /api/admin/payments/config
        mockMvc.perform(patch("/api/admin/payments/config")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultFreeChapterLimit\":10,\"defaultUnlockPriceInr\":29,\"upiId\":\"flipleaf@icici\",\"payeeName\":\"FlipLeaf Studio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultFreeChapterLimit").value(10))
                .andExpect(jsonPath("$.defaultUnlockPriceInr").value(29))
                .andExpect(jsonPath("$.upiId").value("flipleaf@icici"))
                .andExpect(jsonPath("$.payeeName").value("FlipLeaf Studio"));

        JsonNode updatedStatus = objectMapper.readTree(
                mockMvc.perform(get("/api/v1/payments/status/" + secondManga.getId()))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());
        assertThat(updatedStatus.get("freeChapterLimit").asInt()).isEqualTo(10);
        assertThat(updatedStatus.get("unlockPriceInr").asInt()).isEqualTo(29);
        assertThat(updatedStatus.get("upiId").asText()).isEqualTo("flipleaf@icici");

        // Verify my-requests endpoint
        mockMvc.perform(get("/api/v1/payments/my-requests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + readerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].mangaTitle").value("Shadow Monarch"));
    }
}
