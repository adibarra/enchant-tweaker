package com.adibarra.enchanttweaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Change;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Filter;

class ETConfigScreenModelTest {

    @Test
    void failedSaveRetainsDraftAndUndoForSuccessfulRetry() {
        ETConfigScreenModel model = defaults();
        model.setValue("nte_max_cost", "123");
        model.applyPatch(ETConfigPreset.RESTRICTED_TRADING.patch());
        Map<String, String> draft = model.changes();

        assertFalse(model.save(updates -> false));
        assertEquals(draft, model.changes());
        assertTrue(model.canUndo());
        assertEquals("123", model.value("nte_max_cost"));
        assertEquals(ETConfigSchema.defaultOf("nte_max_cost"), model.savedValue("nte_max_cost"));

        Map<String, String> disk = new LinkedHashMap<>(ETConfigSchema.defaults());
        assertTrue(model.save(updates -> {
            disk.putAll(updates);
            return true;
        }));
        assertEquals("123", disk.get("nte_max_cost"));
        assertEquals("4", disk.get("enchant_trade_max_uses"));
        assertEquals("false", disk.get("enchant_trade_restock"));
        assertFalse(model.isDirty());
        assertFalse(model.canUndo());
    }

    @Test
    void remoteEffectiveValuesAndDynamicKeysNeverBecomeLocalChanges() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("nte_max_cost", "120");
        local.put("trade_example:local", "3");
        Map<String, String> remote = Map.of("mod_enabled", "true", "nte_max_cost", "60", "cheap_names", "true",
            "trade_example:remote", "0", "shiny_name", "false");
        ETConfigScreenModel model = new ETConfigScreenModel(local, remote, true);

        assertEquals("60", model.displayedValue("nte_max_cost"));
        assertEquals("120", model.value("nte_max_cost"));
        assertEquals("0", model.displayedValue("trade_example:remote"));
        assertEquals("-1", model.savedValue("trade_example:remote"));
        assertFalse(model.isDirty());
        assertFalse(model.setValue("nte_max_cost", "80"));
        assertFalse(model.setValue("trade_example:remote", "2"));
        assertTrue(model.setValue("shiny_name", "true"));

        Map<String, String> disk = new LinkedHashMap<>(local);
        assertTrue(model.save(updates -> {
            disk.putAll(updates);
            return true;
        }));
        assertEquals("120", disk.get("nte_max_cost"));
        assertEquals("3", disk.get("trade_example:local"));
        assertFalse(disk.containsKey("trade_example:remote"));
        assertEquals("false", disk.get("cheap_names"));
        assertEquals("true", disk.get("shiny_name"));

        model.refresh(disk, Map.of("mod_enabled", "true", "nte_max_cost", "45"));
        assertFalse(model.visibleKeys().contains("trade_example:remote"));
        ETConfigScreenModel outsideWorld = fromFile(disk);
        assertEquals("120", outsideWorld.displayedValue("nte_max_cost"));
        assertFalse(outsideWorld.isDirty());
    }

    @Test
    void savedRefreshReconcilesCleanLocalFieldsWithoutImportingRemoteGameplay() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("nte_max_cost", "120");
        local.put("trade_example:removed", "3");
        ETConfigScreenModel model = new ETConfigScreenModel(local, local, true);
        local.put("nte_max_cost", "90");
        local.put("roman_numerals", "false");
        local.remove("trade_example:removed");
        local.put("trade_example:added", "7");
        Map<String, String> effective = new LinkedHashMap<>(ETConfigSchema.defaults());
        effective.put("nte_max_cost", "60");
        effective.put("roman_numerals", "false");
        effective.put("trade_example:remote", "0");

        model.refresh(local, effective);
        assertEquals("90", model.savedValue("nte_max_cost"));
        assertEquals("90", model.value("nte_max_cost"));
        assertEquals("60", model.displayedValue("nte_max_cost"));
        assertEquals("false", model.savedValue("roman_numerals"));
        assertEquals("false", model.displayedValue("roman_numerals"));
        assertEquals("7", model.value("trade_example:added"));
        assertFalse(model.visibleKeys().contains("trade_example:removed"));
        assertEquals("0", model.displayedValue("trade_example:remote"));
        assertEquals("-1", model.value("trade_example:remote"));
        assertEquals("-1", model.savedValue("trade_example:remote"));
        assertFalse(model.isDirty());

        assertTrue(model.setValue("roman_numerals", "true"));
        assertEquals(Map.of("roman_numerals", "true"), model.changes());
        assertTrue(model.save(updates -> {
            local.putAll(updates);
            return true;
        }));
        assertEquals("true", local.get("roman_numerals"));
        assertEquals("90", local.get("nte_max_cost"));
        assertFalse(local.containsKey("trade_example:remote"));
    }

    @Test
    void savedRefreshPreservesDirtyDraftsAndUndoAcrossConflictingLocalChanges() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("nte_max_cost", "100");
        local.put("cheap_names", "true");
        ETConfigScreenModel model = fromFile(local);
        model.setValue("nte_max_cost", "140");
        assertTrue(model.applyPatch(model.resetPatch("anvil_tweaks")));
        model.setValue("shiny_name", "true");
        local.put("nte_max_cost", "120");
        local.put("cheap_names", "false");
        local.put("roman_numerals", "false");

        model.refresh(local, local);
        assertEquals("120", model.savedValue("nte_max_cost"));
        assertEquals(ETConfigSchema.defaultOf("nte_max_cost"), model.value("nte_max_cost"));
        assertTrue(model.isPending("nte_max_cost"));
        assertFalse(model.isPending("cheap_names"));
        assertEquals("false", model.value("roman_numerals"));
        Map<String, String> draft = model.changes();
        assertFalse(model.save(updates -> false));
        model.refresh(local, local);
        assertEquals(draft, model.changes());
        assertTrue(model.canUndo());

        assertTrue(model.undo());
        assertEquals("false", model.value("shiny_name"));
        assertTrue(model.undo());
        assertEquals("140", model.value("nte_max_cost"));
        assertEquals("true", model.value("cheap_names"));
        assertEquals("false", model.value("roman_numerals"));
        assertEquals(Map.of("nte_max_cost", "140", "cheap_names", "true"), model.changes());
        assertTrue(model.save(updates -> {
            local.putAll(updates);
            return true;
        }));
        assertEquals("140", local.get("nte_max_cost"));
        assertEquals("true", local.get("cheap_names"));
        assertEquals("false", local.get("shiny_name"));
        assertEquals("false", local.get("roman_numerals"));
        assertFalse(model.isDirty());
    }

    @Test
    void undoRestoresDynamicDraftAfterReloadRemovesItsSavedKey() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("trade_minecraft:mending", "8");
        ETConfigScreenModel model = fromFile(local);
        assertTrue(model.applyPatch(Map.of("trade_minecraft:mending", "0")));
        local.put("trade_minecraft:mending", "0");
        model.refresh(local, local);
        assertFalse(model.isDirty());
        local.remove("trade_minecraft:mending");
        model.refresh(local, local);
        assertFalse(model.visibleKeys().contains("trade_minecraft:mending"));

        assertTrue(model.undo());
        assertTrue(model.visibleKeys().contains("trade_minecraft:mending"));
        assertEquals("-1", model.savedValue("trade_minecraft:mending"));
        assertEquals(Map.of("trade_minecraft:mending", "8"), model.changes());
    }

    @Test
    void categorySearchAndFiltersComposeWithoutDiscardingDrafts() {
        ETConfigScreenModel model = defaults();
        model.setValue("cheap_names", "true");
        model.setValue("nte_max_cost", "100");
        model.setValue("shiny_name", "true");
        model.selectCategory("anvil_tweaks");
        model.setFilter(Filter.PENDING);
        assertEquals(List.of("cheap_names", "nte_max_cost"), model.visibleKeys());

        model.setSearchQuery("ANVIL nte max");
        assertEquals(List.of("nte_max_cost"), model.visibleKeys());
        model.selectCategory("other_tweaks");
        assertTrue(model.visibleKeys().isEmpty());
        model.selectCategory("");
        model.setSearchQuery("shiny");
        assertEquals(List.of("shiny_name"), model.visibleKeys());
        model.setSearchQuery("");
        assertEquals(3, model.count("", Filter.PENDING));
        assertEquals(2, model.count("anvil_tweaks", Filter.PENDING));

        model.setFilter(Filter.ENABLED);
        assertFalse(model.visibleKeys().contains("cheap_names"));
        assertFalse(model.visibleKeys().contains("nte_max_cost"));
        model.setValue("not_too_expensive", "true");
        assertFalse(model.visibleKeys().contains("nte_max_cost"));
        model.refresh(ETConfigSchema.defaults(),
            Map.of("mod_enabled", "true", "cheap_names", "true", "not_too_expensive", "true"));
        assertTrue(model.visibleKeys().contains("cheap_names"));
        assertTrue(model.visibleKeys().contains("nte_max_cost"));
        model.setFilter(Filter.NON_DEFAULT);
        assertTrue(model.visibleKeys().containsAll(List.of("cheap_names", "nte_max_cost", "shiny_name")));
        assertEquals("100", model.changes().get("nte_max_cost"));
    }

    @Test
    void enabledFilterUsesEffectiveOverridesWithoutBlanketIdRestrictions() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.putAll(Map.of("prior_work_cheaper", "true", "prior_work_free", "true", "capmod_enabled", "true",
            "disable_enchantments_enabled", "true", "disable_enchantments", "mending", "bow_infinity_fix", "true",
            "more_infinity", "true"));
        Map<String, String> effective = new LinkedHashMap<>(local);
        effective.put("bow_infinity_fix", "false");
        ETConfigScreenModel model = new ETConfigScreenModel(local, effective, false);
        assertTrue(model.isEnabled("pw_cost_multiplier"));
        assertTrue(model.isEnabled("sharpness"));
        assertFalse(model.isEnabled("bow_infinity_fix"));

        model.setValue("more_infinity", "false");
        assertFalse(model.isEnabled("bow_infinity_fix"));
        effective.put("more_infinity", "false");
        effective.put("bow_infinity_fix", "true");
        model.refresh(local, effective);
        assertTrue(model.isEnabled("bow_infinity_fix"));
        assertTrue(model.isPending("more_infinity"));
    }

    @Test
    void startupEnabledSavedDisabledKeepsEffectiveFeaturesActiveUntilRestart() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("mod_enabled", "false");
        local.put("cheap_names", "true");
        Map<String, String> effective = new LinkedHashMap<>(local);
        effective.put("mod_enabled", "true");
        ETConfigScreenModel model = new ETConfigScreenModel(local, effective, false);
        model.setFilter(Filter.ENABLED);

        assertTrue(model.visibleKeys().containsAll(List.of("cheap_names", "roman_numerals")));
        assertFalse(model.isDirty());
        assertTrue(model.isRestartRequired("mod_enabled", true));
        model.setValue("mod_enabled", "true");
        model.setValue("cheap_names", "false");
        model.setValue("roman_numerals", "false");
        assertFalse(model.isRestartRequired("mod_enabled", true));
        assertTrue(model.visibleKeys().containsAll(List.of("cheap_names", "roman_numerals")));
    }

    @Test
    void startupDisabledSavedEnabledDoesNotAdvertiseFeaturesBeforeRestart() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("mod_enabled", " TRUE ");
        local.put("cheap_names", "true");
        Map<String, String> effective = new LinkedHashMap<>(local);
        effective.putAll(Map.of("mod_enabled", "false", "cheap_names", "false", "roman_numerals", "false"));
        ETConfigScreenModel model = new ETConfigScreenModel(local, effective, false);
        model.setFilter(Filter.ENABLED);

        assertFalse(model.visibleKeys().contains("cheap_names"));
        assertFalse(model.visibleKeys().contains("roman_numerals"));
        assertFalse(model.isDirty());
        assertTrue(model.isRestartRequired("mod_enabled", false));
        model.setValue("mod_enabled", "false");
        assertFalse(model.isRestartRequired("mod_enabled", false));
        model.setValue("mod_enabled", "true");
        assertTrue(model.isRestartRequired("mod_enabled", false));
        assertFalse(model.isDirty());
        assertFalse(model.visibleKeys().contains("roman_numerals"));
    }

    @Test
    void compatibilityBlockedSwitchesAndParametersStayOutOfActiveFilter() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("cheap_names", "true");
        local.put("prior_work_cheaper", "true");
        Map<String, String> effective = new LinkedHashMap<>(local);
        effective.put("cheap_names", "false");
        effective.put("prior_work_cheaper", "false");
        ETConfigScreenModel model = new ETConfigScreenModel(local, effective, false);
        model.setFilter(Filter.ENABLED);

        assertEquals("true", model.displayedValue("cheap_names"));
        assertEquals("true", model.displayedValue("prior_work_cheaper"));
        assertFalse(model.visibleKeys().contains("cheap_names"));
        assertFalse(model.visibleKeys().contains("prior_work_cheaper"));
        assertFalse(model.visibleKeys().contains("pw_cost_multiplier"));
        assertTrue(model.visibleKeys().contains("roman_numerals"));
        assertFalse(model.isDirty());
    }

    @Test
    void remoteMasterDoesNotControlCosmeticsOrLocalRestartIndicators() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("mod_enabled", " TRUE ");
        local.put("shiny_name", "true");
        Map<String, String> effective = new LinkedHashMap<>(local);
        effective.put("mod_enabled", "false");
        ETConfigScreenModel model = new ETConfigScreenModel(local, effective, true);
        model.setFilter(Filter.ENABLED);

        assertTrue(model.visibleKeys().containsAll(List.of("roman_numerals", "shiny_name")));
        assertFalse(model.isRestartRequired("mod_enabled", true));
        assertFalse(model.canEdit("mod_enabled"));
        model.setValue("roman_numerals", "false");
        assertTrue(model.visibleKeys().contains("roman_numerals"));
        local.put("roman_numerals", "false");
        effective.put("roman_numerals", "false");
        model.refresh(local, effective);
        assertFalse(model.visibleKeys().contains("roman_numerals"));
        assertTrue(model.visibleKeys().contains("shiny_name"));
        assertFalse(model.isDirty());

        local.put("mod_enabled", "false");
        local.put("roman_numerals", "true");
        effective.putAll(Map.of("mod_enabled", "true", "roman_numerals", "false", "shiny_name", "false"));
        ETConfigScreenModel disabledClient = new ETConfigScreenModel(local, effective, true);
        assertFalse(disabledClient.isEnabled("roman_numerals"));
        assertFalse(disabledClient.isEnabled("shiny_name"));
        assertFalse(disabledClient.isRestartRequired("mod_enabled", false));
    }

    @Test
    void categoryResetIgnoresSearchAndUndoStepsBackOneEditAtATime() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("cheap_names", "true");
        local.put("nte_max_cost", "100");
        local.put("shiny_name", "true");
        ETConfigScreenModel model = fromFile(local);
        model.selectCategory("anvil_tweaks");
        model.setSearchQuery("cheap names");
        model.setFilter(Filter.NON_DEFAULT);
        Map<String, String> reset = model.resetPatch(model.currentCategory());

        assertEquals(
            List.of(new Change("cheap_names", "true", "false"),
                new Change("nte_max_cost", "100", ETConfigSchema.defaultOf("nte_max_cost"))),
            model.previewPatch(reset));
        assertFalse(model.isDirty());
        assertTrue(model.applyPatch(reset));
        assertEquals("false", model.value("cheap_names"));
        assertEquals(ETConfigSchema.defaultOf("nte_max_cost"), model.value("nte_max_cost"));
        assertEquals("true", model.value("shiny_name"));
        model.setValue("roman_numerals", "false");

        assertTrue(model.undo());
        assertEquals("true", model.value("roman_numerals"));
        assertTrue(model.undo());
        assertEquals("true", model.value("cheap_names"));
        assertEquals("100", model.value("nte_max_cost"));
        assertFalse(model.isDirty());
        assertFalse(model.undo());
    }

    @Test
    void undoMergesBackToBackEditsOfOneSetting() {
        ETConfigScreenModel model = defaults();
        model.setValue("cheap_names", "true");
        model.setValue("nte_max_cost", "1");
        model.setValue("nte_max_cost", "12");
        model.setValue("nte_max_cost", "123");

        assertTrue(model.undo());
        assertEquals(ETConfigSchema.defaultOf("nte_max_cost"), model.value("nte_max_cost"));
        assertEquals("true", model.value("cheap_names"));
        assertTrue(model.undo());
        assertFalse(model.isDirty());
        assertFalse(model.undo());
    }

    @Test
    void resetIsItsOwnUndoStepAfterTyping() {
        ETConfigScreenModel model = defaults();
        model.setValue("nte_max_cost", "70");
        model.setValue("nte_max_cost", "700");
        assertTrue(model.resetKey("nte_max_cost"));
        model.setValue("nte_max_cost", "5");

        assertTrue(model.undo());
        assertEquals(ETConfigSchema.defaultOf("nte_max_cost"), model.value("nte_max_cost"));
        assertTrue(model.undo());
        assertEquals("700", model.value("nte_max_cost"));
        assertTrue(model.undo());
        assertFalse(model.isDirty());
    }

    @Test
    void typedTextLastsUntilTheDraftChanges() {
        ETConfigScreenModel model = defaults();
        model.setValue("nte_max_cost", "500");
        model.setTyped("nte_max_cost", "500x");
        assertEquals("500x", model.typedText("nte_max_cost"));

        model.resetKey("nte_max_cost");
        assertEquals(ETConfigSchema.defaultOf("nte_max_cost"), model.typedText("nte_max_cost"));
        model.undo();
        assertEquals("500", model.typedText("nte_max_cost"));
    }

    @Test
    void worldResetAllOnlyChangesLocalCosmetics() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("shiny_name", "true");
        local.put("cheap_names", "true");
        ETConfigScreenModel model = new ETConfigScreenModel(local, Map.of("cheap_names", "false"), true);
        assertTrue(model.applyPatch(model.resetPatch("")));
        assertEquals(Map.of("shiny_name", "false"), model.changes());
        assertEquals("true", model.value("cheap_names"));
        assertEquals("false", model.displayedValue("cheap_names"));
        assertTrue(model.undo());
        assertFalse(model.isDirty());
    }

    @Test
    void restrictedTradingPreviewIsOptInAndUndoable() {
        Map<String, String> local = new LinkedHashMap<>(ETConfigSchema.defaults());
        local.put("trade_minecraft:mending", "8");
        local.put("trade_minecraft:sharpness", "12");
        ETConfigScreenModel model = fromFile(local);
        List<Change> preview = model.previewPatch(ETConfigPreset.RESTRICTED_TRADING.patch());
        assertTrue(preview.contains(new Change("enchant_trade_max_uses", "-1", "4")));
        assertTrue(preview.contains(new Change("trade_mending", "-1", "0")));
        assertTrue(preview.contains(new Change("trade_minecraft:mending", "8", "0")));
        assertEquals("8", model.value("trade_minecraft:mending"));
        assertFalse(model.isDirty());
        assertFalse(model.canUndo());

        assertTrue(model.applyPatch(ETConfigPreset.RESTRICTED_TRADING.patch()));
        assertEquals("true", model.value("villager_trade_limits"));
        assertEquals("false", model.value("enchant_trade_restock"));
        assertEquals("0", model.value("trade_mending"));
        assertEquals("0", model.value("trade_minecraft:mending"));
        assertEquals("12", model.value("trade_minecraft:sharpness"));
        assertEquals("-1", model.savedValue("trade_mending"));
        assertFalse(model.changes().containsKey("mod_enabled"));
        assertTrue(model.undo());
        assertEquals("8", model.value("trade_minecraft:mending"));
        assertFalse(model.isDirty());

        assertTrue(model.applyPatch(ETConfigPreset.RESTRICTED_TRADING.patch()));
        assertTrue(model.save(updates -> {
            local.putAll(updates);
            return true;
        }));
        assertEquals("0", local.get("trade_mending"));
        assertEquals("0", local.get("trade_minecraft:mending"));
        assertEquals("12", local.get("trade_minecraft:sharpness"));
    }

    @Test
    void progressionPresetEnablesMatchingScalingAndOverridesFreePriorWorkOnlyAfterConfirmation() {
        ETConfigScreenModel model = defaults();
        model.setValue("prior_work_free", "true");
        model.setValue("god_armor", "true");
        assertTrue(model.previewPatch(ETConfigPreset.EXPANDED_PROGRESSION.patch())
            .contains(new Change("prior_work_free", "true", "false")));
        assertEquals("true", model.value("prior_work_free"));

        assertTrue(model.applyPatch(ETConfigPreset.EXPANDED_PROGRESSION.patch()));
        assertEquals("100", model.value("nte_max_cost"));
        assertEquals("false", model.value("prior_work_free"));
        assertEquals("true", model.value("more_channeling"));
        assertEquals("2", model.value("channeling"));
        assertEquals("true", model.value("more_multishot"));
        assertEquals("3", model.value("multishot"));
        assertEquals("true", model.value("god_armor"));
        assertTrue(model.undo());
        assertEquals(Map.of("prior_work_free", "true", "god_armor", "true"), model.changes());
    }

    @Test
    void qolPresetLeavesCombatAndCapsUntouchedAndCannotPartiallyApplyOnRemoteServer() {
        ETConfigScreenModel model = defaults();
        model.setValue("sharpness", "7");
        assertTrue(model.applyPatch(ETConfigPreset.VANILLA_QOL.patch()));
        assertEquals("true", model.value("cheap_names"));
        assertEquals("true", model.value("loyal_void_tridents"));
        assertEquals("true", model.value("shiny_name"));
        assertEquals("7", model.value("sharpness"));
        assertEquals("false", model.value("god_weapons"));
        assertTrue(model.undo());
        assertEquals(Map.of("sharpness", "7"), model.changes());

        ETConfigScreenModel remote = new ETConfigScreenModel(ETConfigSchema.defaults(), ETConfigSchema.defaults(),
            true);
        assertFalse(remote.applyPatch(ETConfigPreset.VANILLA_QOL.patch()));
        assertEquals("false", remote.value("shiny_name"));
        assertThrows(IllegalArgumentException.class, () -> remote.previewPatch(ETConfigPreset.VANILLA_QOL.patch()));
    }

    @Test
    void invalidEditsAreAtomicAndUntouchedRawValuesAreNotRewritten() {
        Map<String, String> saved = new LinkedHashMap<>(ETConfigSchema.defaults());
        saved.put("mod_enabled", " TRUE ");
        saved.put("anvil_damage_chance", "2.5");
        saved.put("disable_enchantments", "minecraft:mending, sharpness");
        ETConfigScreenModel model = fromFile(saved);
        assertFalse(model.setValue("nte_max_cost", "not-a-number"));
        assertFalse(model.setValue("anvil_damage_chance", "2.5"));
        assertFalse(model.applyPatch(Map.of("shiny_name", "true", "nte_max_cost", "invalid")));
        assertFalse(model.isDirty());
        assertEquals("2.5", model.value("anvil_damage_chance"));
        assertEquals("minecraft:mending, sharpness", model.value("disable_enchantments"));

        model.toggle("mod_enabled");
        assertTrue(model.isRestartRequired("mod_enabled", true));
        model.toggle("mod_enabled");
        assertFalse(model.isRestartRequired("mod_enabled", true));
        assertFalse(model.isDirty());
        assertTrue(model.setValue("disable_enchantments", " minecraft:mending, sharpness "));
        assertEquals(" minecraft:mending, sharpness ", model.value("disable_enchantments"));
        assertTrue(model.resetKey("disable_enchantments"));
        assertEquals("", model.value("disable_enchantments"));
        assertFalse(model.toggle("nte_max_cost"));
    }

    private static ETConfigScreenModel defaults() {
        return fromFile(ETConfigSchema.defaults());
    }

    private static ETConfigScreenModel fromFile(Map<String, String> saved) {
        return new ETConfigScreenModel(saved, saved, false);
    }
}
