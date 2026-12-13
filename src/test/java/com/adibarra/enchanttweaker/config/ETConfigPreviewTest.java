package com.adibarra.enchanttweaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.adibarra.enchanttweaker.ETConfigSchema;

class ETConfigPreviewTest {

    @Test
    void xpPreviewClampsComputedRequirementRatherThanSignedCoefficients() {
        Map<String, String> values = new LinkedHashMap<>(ETConfigSchema.defaults());
        values.put("xp_scaling_base", "100");
        values.put("xp_scaling_step", "-2");
        assertEquals(List.of("40"), ETConfigPreview.effect("xp_scaling_step", values::get).arguments());
        values.put("xp_scaling_base", "-100");
        assertEquals(List.of("1"), ETConfigPreview.effect("xp_scaling", values::get).arguments());
        values.put("xp_scaling_step", Integer.toString(Integer.MAX_VALUE));
        assertEquals(List.of("2147483647"), ETConfigPreview.effect("xp_scaling", values::get).arguments());
    }

    @Test
    void largeProjectileAndLootingInputsShowRealSafetyLimits() {
        Map<String, String> values = new LinkedHashMap<>(ETConfigSchema.defaults());
        values.put("more_multishot_per_level", Integer.toString(Integer.MAX_VALUE));
        assertEquals(List.of("256"), ETConfigPreview.effect("more_multishot", values::get).arguments());
        values.put("more_looting_multiplier", Double.toString(Double.MAX_VALUE));
        assertEquals(List.of("2147483647"), ETConfigPreview.effect("more_looting", values::get).arguments());
        values.put("more_flame_per_level", Integer.toString(Integer.MAX_VALUE));
        assertEquals(List.of("107374182"), ETConfigPreview.effect("more_flame", values::get).arguments());
    }

    @Test
    void anvilExampleFollowsPriorWorkAndLimitAndMendingHonorsFloor() {
        Map<String, String> values = new LinkedHashMap<>(ETConfigSchema.defaults());
        assertEquals(new ETConfigPreview.Hint("anvil_example", List.of("33")),
            ETConfigPreview.effect("pw_cost_multiplier", values::get));
        values.put("prior_work_cheaper", "true");
        assertEquals(List.of("11"), ETConfigPreview.effect("pw_cost_multiplier", values::get).arguments());
        values.put("pw_cost_multiplier", "4");
        assertEquals("anvil_example_blocked", ETConfigPreview.effect("not_too_expensive", values::get).id());
        values.put("not_too_expensive", "true");
        values.put("nte_max_cost", "1000");
        assertEquals(List.of("343"), ETConfigPreview.effect("nte_max_cost", values::get).arguments());
        values.put("prior_work_free", "true");
        assertEquals(List.of("2"), ETConfigPreview.effect("prior_work_free", values::get).arguments());
        values.put("more_mending_step", "100");
        values.put("more_mending_floor", "0.2");
        assertEquals(List.of("0.2"), ETConfigPreview.effect("more_mending", values::get).arguments());
    }
}
