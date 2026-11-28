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

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.Filter;
import manga.app.comics.entity.ChapterEntity;
import manga.app.comics.entity.MangaEntity;
import manga.app.comics.entity.MangaStatus;
import manga.app.comics.entity.UserEntity;
import manga.app.comics.repository.ChapterRepository;
import manga.app.comics.repository.CreatorPayoutRequestRepository;
import manga.app.comics.repository.MangaRepository;
import manga.app.comics.repository.ManualPaymentRequestRepository;
import manga.app.comics.repository.UserMangaUnlockRepository;
import manga.app.comics.repository.UserRepository;
import manga.app.comics.service.JwtService;

@SpringBootTest
class RevenueAndPayoutFlowTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTestProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:revenue_payout_test;MODE=MySQL;DB_CLOSE_DELAY=-1");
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
    private CreatorPayoutRequestRepository payoutRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private UserEntity reader1;
    private UserEntity reader2;
    private UserEntity creator;
    private UserEntity otherCreator;
    private UserEntity admin;
    private MangaEntity creatorManga;
    private MangaEntity adminManga;
    private ChapterEntity ch16;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        payoutRepository.deleteAll();
        unlockRepository.deleteAll();
        paymentRequestRepository.deleteAll();
        chapterRepository.deleteAll();
        mangaRepository.deleteAll();
        userRepository.deleteAll();

        reader1 = createUser("reader1", "r1@example.com", "ROLE_USER");
        reader2 = createUser("reader2", "r2@example.com", "ROLE_USER");
        creator = createUser("creator_main", "creator@example.com", "ROLE_CREATOR");
        otherCreator = createUser("creator_other", "other@example.com", "ROLE_CREATOR");
        admin = createUser("admin_main", "arpitpandey8317@gmail.com", "ROLE_ADMIN");

        creatorManga = createManga("Dragon Dawn", creator.getEmail());
        adminManga = createManga("Platform Original", admin.getEmail());

        Path pdfFile = tempDir.resolve("sample.pdf");
        Files.write(pdfFile, "%PDF-1.4\n%sample\n".getBytes(StandardCharsets.US_ASCII));
        ChapterEntity chapter = new ChapterEntity();
        chapter.setManga(creatorManga);
        chapter.setChapterNumber(16);
        chapter.setTitle("Chapter 16");
        chapter.setPdfPath(pdfFile.toString());
        ch16 = chapterRepository.save(chapter);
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

    private MangaEntity createManga(String title, String creatorEmail) {
        MangaEntity manga = new MangaEntity();
        manga.setTitle(title);
        manga.setAuthor("Author");
        manga.setCreatorUsername(creatorEmail);
        manga.setStatus(MangaStatus.ONGOING);
        return mangaRepository.save(manga);
    }

    @Test
    void activeUserTrackingCreatorSelfPricingSplitLedgerPayoutAndAdminOverview() throws Exception {
        String reader1Jwt = jwtService.generateAccessToken(reader1);
        String reader2Jwt = jwtService.generateAccessToken(reader2);
        String creatorJwt = jwtService.generateAccessToken(creator);
        String otherCreatorJwt = jwtService.generateAccessToken(otherCreator);
        String adminJwt = jwtService.generateAccessToken(admin);

        // 1. Creator self-pricing guardrails & ownership check
        mockMvc.perform(patch("/api/creator/manga/" + creatorManga.getId() + "/pricing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCreatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customUnlockPriceInr\":25,\"customFreeChapterLimit\":15}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/creator/manga/" + creatorManga.getId() + "/pricing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customUnlockPriceInr\":5,\"customFreeChapterLimit\":15}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/creator/manga/" + creatorManga.getId() + "/pricing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customUnlockPriceInr\":500,\"customFreeChapterLimit\":15}"))
                .andExpect(status().isBadRequest());

        // Set price to 0 (free) -> logged-in reader can read Chapter 16 without 402
        mockMvc.perform(patch("/api/creator/manga/" + creatorManga.getId() + "/pricing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customUnlockPriceInr\":0,\"customFreeChapterLimit\":15}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effectivePriceInr").value(0))
                .andExpect(jsonPath("$.hasCustomPrice").value(true));

        mockMvc.perform(get("/api/v1/manga/" + creatorManga.getId() + "/chapters/" + ch16.getId() + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + reader1Jwt))
                .andExpect(status().isOk());

        // Verify lastActiveAt was updated for reader1
        UserEntity reloadedReader1 = userRepository.findById(reader1.getId()).orElseThrow();
        assertThat(reloadedReader1.getLastActiveAt()).isNotNull();

        // Set creatorManga custom price to ₹150 (within 10..199) so a single unlock exceeds ₹100 min payout
        mockMvc.perform(patch("/api/creator/manga/" + creatorManga.getId() + "/pricing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customUnlockPriceInr\":150,\"customFreeChapterLimit\":15}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effectivePriceInr").value(150));

        // 2. Reader1 requests unlock for creatorManga (₹150), Reader2 requests unlock for adminManga (default ₹15)
        MvcResult r1Req = mockMvc.perform(post("/api/v1/payments/request-unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + reader1Jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mangaId\":" + creatorManga.getId() + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long reqId1 = objectMapper.readTree(r1Req.getResponse().getContentAsString()).get("requestId").asLong();

        MvcResult r2Req = mockMvc.perform(post("/api/v1/payments/request-unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + reader2Jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mangaId\":" + adminManga.getId() + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long reqId2 = objectMapper.readTree(r2Req.getResponse().getContentAsString()).get("requestId").asLong();

        // Approve both requests
        mockMvc.perform(post("/api/admin/payments/requests/" + reqId1 + "/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/payments/requests/" + reqId2 + "/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk());

        // 3. Creator revenue dashboard: ₹150 = 15000 paise -> 70% = 10500 paise creator, 4500 paise platform
        mockMvc.perform(get("/api/creator/revenue")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creatorRevenuePercent").value(70))
                .andExpect(jsonPath("$.minPayoutInr").value(100))
                .andExpect(jsonPath("$.totalUnlocks").value(1))
                .andExpect(jsonPath("$.totalGrossPaise").value(15000))
                .andExpect(jsonPath("$.totalEarnedPaise").value(10500))
                .andExpect(jsonPath("$.availableBalancePaise").value(10500))
                .andExpect(jsonPath("$.mangaBreakdown[0].isCustomPrice").value(true))
                .andExpect(jsonPath("$.mangaBreakdown[0].earnedPaise").value(10500));

        // 4. Creator payout request & rejection -> restores availableBalancePaise
        MvcResult payoutRes1 = mockMvc.perform(post("/api/creator/payouts/request")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"upiId\":\"creator@okaxis\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountPaise").value(10500))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        long payoutId1 = objectMapper.readTree(payoutRes1.getResponse().getContentAsString()).get("payoutId").asLong();

        // Duplicate pending payout blocked
        mockMvc.perform(post("/api/creator/payouts/request")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt))
                .andExpect(status().isConflict());

        // Available balance is 0 while pending
        mockMvc.perform(get("/api/creator/revenue")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingPayoutPaise").value(10500))
                .andExpect(jsonPath("$.availableBalancePaise").value(0));

        // Admin rejects payout -> balance restored
        mockMvc.perform(post("/api/admin/payouts/" + payoutId1 + "/reject")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Invalid UPI handle\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/creator/revenue")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutUpiId").value("creator@okaxis"))
                .andExpect(jsonPath("$.availableBalancePaise").value(10500));

        // 5. Creator requests payout again (using saved payoutUpiId), Admin marks PAID
        MvcResult payoutRes2 = mockMvc.perform(post("/api/creator/payouts/request")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + creatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andReturn();
        long payoutId2 = objectMapper.readTree(payoutRes2.getResponse().getContentAsString()).get("payoutId").asLong();

        mockMvc.perform(get("/api/admin/payouts?status=PENDING")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Mark paid in 1 tap with empty JSON body (no payoutUtr required)
        mockMvc.perform(post("/api/admin/payouts/" + payoutId2 + "/mark-paid")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.payoutUtr").isEmpty());

        // 6. Admin overview analytics & creator pricing monitor & config patch
        // Gross = 15000 + 1500 = 16500; Platform = 4500 + 1500 = 6000; Creator liability = 10500 - 10500 = 0
        mockMvc.perform(get("/api/admin/dashboard/overview")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(5))
                .andExpect(jsonPath("$.totalCreators").value(2))
                .andExpect(jsonPath("$.totalManga").value(2))
                .andExpect(jsonPath("$.totalUnlocks").value(2))
                .andExpect(jsonPath("$.totalGrossRevenuePaise").value(16500))
                .andExpect(jsonPath("$.totalPlatformRevenuePaise").value(6000))
                .andExpect(jsonPath("$.totalCreatorLiabilityPaise").value(0))
                .andExpect(jsonPath("$.activeUsersLast24h").value(5));

        mockMvc.perform(get("/api/admin/creators/pricing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(patch("/api/admin/payments/config")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"creatorRevenuePercent\":75,\"minPayoutInr\":200,\"minMangaPriceInr\":15,\"maxMangaPriceInr\":299}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creatorRevenuePercent").value(75))
                .andExpect(jsonPath("$.minPayoutInr").value(200))
                .andExpect(jsonPath("$.minMangaPriceInr").value(15))
                .andExpect(jsonPath("$.maxMangaPriceInr").value(299));
    }
}
