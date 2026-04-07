package com.demo.runner;

import com.demo.service.DemoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DemoRunner implements ApplicationRunner {

    private final DemoService demoService;

    @Override
    public void run(ApplicationArguments args) {

        // ─── CASE 2 TRƯỚC: chạy đúng để thấy log sạch ───
        log.info("");
        log.info("████████████████████████████████████████████████████████");
        log.info("█                                                      █");
        log.info("█   DEMO: Hibernate Action Queue vs @Modifying         █");
        log.info("█                                                      █");
        log.info("████████████████████████████████████████████████████████");

        // --- CASE 2: CÓ @Modifying ---
        demoService.seedData();
        try {
            demoService.demoWithModifying(1L, "PRE001");
            log.info("✅ CASE 2 (@Modifying) hoàn thành KHÔNG có lỗi");
        } catch (Exception e) {
            log.error("❌ CASE 2 (@Modifying) lỗi: {}", e.getMessage());
        }

        // --- CASE 1: KHÔNG có @Modifying ---
        demoService.seedData();
        try {
            demoService.demoWithoutModifying(1L, "PRE001");
            log.info("✅ CASE 1 (không @Modifying) hoàn thành (không ngờ!)");
        } catch (Exception e) {
            log.error("");
            log.error("❌ CASE 1 (không @Modifying) CRASH như expected!");
            log.error("   Exception: {}", e.getClass().getSimpleName());
            log.error("   Message  : {}", e.getMessage());

            // In root cause
            Throwable cause = e;
            while (cause.getCause() != null) cause = cause.getCause();
            log.error("   Root cause: {} - {}", cause.getClass().getSimpleName(), cause.getMessage());
        }

        log.info("");
        log.info("████████████████████████████████████████████████████████");
        log.info("█   DEMO HOÀN THÀNH - Xem log phía trên để so sánh    █");
        log.info("████████████████████████████████████████████████████████");
    }
}
