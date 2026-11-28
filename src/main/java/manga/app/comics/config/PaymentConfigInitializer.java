package manga.app.comics.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import manga.app.comics.entity.AppPaymentConfigEntity;
import manga.app.comics.repository.AppPaymentConfigRepository;

@Component
public class PaymentConfigInitializer implements CommandLineRunner {
    private final AppPaymentConfigRepository configRepository;
    public PaymentConfigInitializer(AppPaymentConfigRepository configRepository) {
        this.configRepository = configRepository;
    }
    @Override
    public void run(String... args) {
        AppPaymentConfigEntity config = configRepository.findById(AppPaymentConfigEntity.SINGLETON_ID)
                .orElseGet(() -> {
                    AppPaymentConfigEntity created = new AppPaymentConfigEntity();
                    created.setId(AppPaymentConfigEntity.SINGLETON_ID);
                    created.setDefaultFreeChapterLimit(15);
                    created.setDefaultUnlockPriceInr(15);
                    created.setUpiId("yourmerchant@okaxis");
                    created.setPayeeName("FlipLeaf");
                    return created;
                });
        boolean changed = config.getId() == null || !configRepository.existsById(AppPaymentConfigEntity.SINGLETON_ID);
        if (config.getDefaultFreeChapterLimit() == null) {
            config.setDefaultFreeChapterLimit(15);
            changed = true;
        }
        if (config.getDefaultUnlockPriceInr() == null) {
            config.setDefaultUnlockPriceInr(15);
            changed = true;
        }
        if (config.getUpiId() == null || config.getUpiId().isBlank()) {
            config.setUpiId("yourmerchant@okaxis");
            changed = true;
        }
        if (config.getPayeeName() == null || config.getPayeeName().isBlank()) {
            config.setPayeeName("FlipLeaf");
            changed = true;
        }
        if (config.getCreatorRevenuePercent() == null) {
            config.setCreatorRevenuePercent(70);
            changed = true;
        }
        if (config.getMinPayoutInr() == null) {
            config.setMinPayoutInr(100);
            changed = true;
        }
        if (config.getMinMangaPriceInr() == null) {
            config.setMinMangaPriceInr(10);
            changed = true;
        }
        if (config.getMaxMangaPriceInr() == null) {
            config.setMaxMangaPriceInr(199);
            changed = true;
        }
        if (changed) {
            configRepository.save(config);
        }
    }
}
