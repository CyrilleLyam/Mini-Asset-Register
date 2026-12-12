package com.seanglay.miniassetregister.seed;

import com.seanglay.miniassetregister.dto.request.AssetRequest;
import com.seanglay.miniassetregister.dto.request.CreateUserRequest;
import com.seanglay.miniassetregister.dto.request.InstitutionRequest;
import com.seanglay.miniassetregister.dto.response.AssetCategoryResponse;
import com.seanglay.miniassetregister.model.AssetCondition;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.model.Currency;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.model.InstitutionType;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.AssetRepository;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.service.AssetService;
import com.seanglay.miniassetregister.service.InstitutionService;
import com.seanglay.miniassetregister.service.UserService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Order(2)
@Component
@Profile("seed")
@EnableConfigurationProperties(SeedProperties.class)
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {

    private static final List<InstitutionRequest> INSTITUTIONS = List.of(
            institution("MEF", "ក្រសួងសេដ្ឋកិច្ច និងហិរញ្ញវត្ថុ", "Ministry of Economy and Finance",
                    InstitutionType.MINISTRY),
            institution("MOEYS", "ក្រសួងអប់រំ យុវជន និងកីឡា", "Ministry of Education, Youth and Sport",
                    InstitutionType.MINISTRY),
            institution("MOH", "ក្រសួងសុខាភិបាល", "Ministry of Health", InstitutionType.MINISTRY),
            institution("NPTI", "វិទ្យាស្ថានជាតិពហុបច្ចេកទេស", "National Polytechnic Institute",
                    InstitutionType.PUBLIC_INSTITUTION),
            institution("SRP", "រដ្ឋបាលខេត្តសៀមរាប", "Siem Reap Provincial Administration", InstitutionType.PROVINCE));
    private static final List<String> LOCATIONS = List.of("Phnom Penh", "Siem Reap", "Battambang",
            "Kampong Cham", "Preah Sihanouk", "Kampot");
    private static final List<AssetStatus> STATUSES = List.of(AssetStatus.IN_USE, AssetStatus.IN_USE,
            AssetStatus.IN_USE, AssetStatus.IDLE, AssetStatus.UNDER_REPAIR);

    private final SeedProperties properties;
    private final InstitutionService institutionService;
    private final UserService userService;
    private final AssetService assetService;
    private final InstitutionRepository institutions;
    private final UserRepository users;
    private final AssetRepository assets;

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(properties.getPassword()) || properties.getPassword().length() < 8) {
            throw new IllegalStateException("Set SEED_PASSWORD (at least 8 characters) to seed the demo users.");
        }
        List<UUID> institutionIds = seedInstitutions();
        seedUser("Approver", "approver@example.com", Role.APPROVER, null);
        seedUser("Viewer", "viewer@example.com", Role.VIEWER, null);
        UUID officerId = seedUser("Officer", "officer@example.com", Role.INSTITUTION_OFFICER,
                institutionIds.getFirst());
        seedAssets(institutionIds, officerId);
    }

    private List<UUID> seedInstitutions() {
        List<UUID> ids = new ArrayList<>();
        for (InstitutionRequest request : INSTITUTIONS) {
            ids.add(institutions.findByCode(request.getCode())
                    .map(Institution::getId)
                    .orElseGet(() -> institutionService.create(request).getId()));
        }
        return ids;
    }

    private UUID seedUser(String name, String email, Role role, UUID institutionId) {
        return users.findByEmail(email)
                .map(User::getId)
                .orElseGet(() -> userService.create(
                        new CreateUserRequest(name, email, properties.getPassword(), role, institutionId)).getId());
    }

    private void seedAssets(List<UUID> institutionIds, UUID officerId) {
        long missing = properties.getAssets() - assets.count();
        if (missing <= 0) {
            return;
        }
        log.info("Seeding {} assets", missing);
        List<AssetCategoryResponse> categories = assetService.categories();
        Random random = new Random(42);
        for (int index = 0; index < missing; index++) {
            AssetCategoryResponse category = categories.get(index % categories.size());
            UUID institutionId = institutionIds.get(random.nextInt(institutionIds.size()));
            assetService.create(asset(category, index, random), institutionId, officerId);
        }
        log.info("Seeded {} assets", missing);
    }

    private static AssetRequest asset(AssetCategoryResponse category, int index, Random random) {
        Currency currency = random.nextInt(4) == 0 ? Currency.KHR : Currency.USD;
        long amount = 100 + random.nextInt(100_000);
        return new AssetRequest(
                category.getName() + " " + (index + 1),
                category.getId(),
                LOCATIONS.get(random.nextInt(LOCATIONS.size())),
                null,
                null,
                LocalDate.of(2010, 1, 1).plusDays(random.nextInt(5800)),
                BigDecimal.valueOf(currency == Currency.KHR ? amount * 4000 : amount),
                currency,
                AssetCondition.values()[random.nextInt(AssetCondition.values().length)],
                STATUSES.get(random.nextInt(STATUSES.size())));
    }

    private static InstitutionRequest institution(String code, String nameKh, String nameEn, InstitutionType type) {
        return new InstitutionRequest(code, nameKh, nameEn, type, null);
    }
}
