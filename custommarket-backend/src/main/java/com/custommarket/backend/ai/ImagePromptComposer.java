package com.custommarket.backend.ai;

import com.custommarket.backend.dto.GenerateImageRequest;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ImagePromptComposer {

    static final int MAX_COMPOSED_PROMPT_LENGTH = 900;
    private static final int MAX_PRODUCT_LENGTH = 70;

    private static final Set<String> STYLES = Set.of(
            "anime", "minimalist", "streetwear", "vintage", "cyberpunk", "typography", "abstract");
    private static final Map<String, String> STYLE_DESCRIPTIONS = Map.of(
            "anime", "anime-inspired graphic illustration with bold linework and cel shading",
            "minimalist", "minimalist vector graphic with clean geometry and a restrained palette",
            "streetwear", "bold streetwear graphic with urban screen-print energy",
            "vintage", "vintage screen-print illustration with retro palette and light texture",
            "cyberpunk", "cyberpunk graphic with neon accents and high-tech detailing",
            "typography", "expressive typographic design where lettering is the main subject",
            "abstract", "abstract graphic composition with layered organic shapes and color");
    private static final Map<String, String> PLACEMENTS = Map.of(
            "front", "front chest print",
            "back", "large back print",
            "full-front", "large full-front print",
            "sleeve", "sleeve print");
    private static final Map<String, String> COMPOSITIONS = Map.of(
            "centered", "centered and balanced with generous clean margins",
            "badge", "compact badge or emblem layout with a clear silhouette",
            "full", "large edge-to-edge composition that fills the print area");
    private static final Map<String, String> BACKGROUNDS = Map.of(
            "transparent", "plain transparent background if the model supports alpha; otherwise a flat pure-white background",
            "white", "flat pure-white background with no scenery",
            "dark", "flat deep-neutral background with no scenery");
    private static final String STANDALONE_RULE =
            "The image must be standalone flat print artwork only: no t-shirt, no clothing, no apparel mockup, "
                    + "no product photograph, no paper, no frame, no room, no mannequin, no person and no camera. "
                    + "Crisp edges, strong contrast and print-ready detail.";

    private ImagePromptComposer() {
    }

    public static String compose(GenerateImageRequest request) {
        String prompt = normalize(request.getPrompt(), 500);
        String style = normalizeKey(request.getStyle());
        String placement = normalizeKey(request.getPlacement());
        String composition = normalizeKey(request.getComposition());
        String background = normalizeKey(request.getBackground());
        String product = normalize(request.getProductName(), MAX_PRODUCT_LENGTH);

        String productLabel = product.isEmpty() ? "custom apparel" : product;
        String placementLabel = PLACEMENTS.getOrDefault(placement, PLACEMENTS.get("front"));
        String styleLabel = STYLES.contains(style)
                ? STYLE_DESCRIPTIONS.get(style)
                : "polished graphic-design illustration";
        String compositionLabel = COMPOSITIONS.getOrDefault(composition, COMPOSITIONS.get("centered"));
        String backgroundLabel = BACKGROUNDS.getOrDefault(background, BACKGROUNDS.get("white"));

        String prefix = "Standalone flat print artwork for a " + productLabel + " " + placementLabel
                + ". Subject: ";
        String details = ". Style: " + styleLabel + ". Composition: " + compositionLabel
                + ". Background: " + backgroundLabel + ". " + STANDALONE_RULE;

        int availableForPrompt = Math.max(40, MAX_COMPOSED_PROMPT_LENGTH - prefix.length() - details.length());
        String subject = prompt.length() > availableForPrompt
                ? trimToWordBoundary(prompt, availableForPrompt)
                : prompt;
        return prefix + subject + details;
    }

    private static String normalize(String value, int maxLength) {
        if (value == null) return "";
        String cleaned = value.trim().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength).trim() : cleaned;
    }

    private static String normalizeKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String trimToWordBoundary(String value, int maxLength) {
        String trimmed = value.substring(0, maxLength).trim();
        int lastSpace = trimmed.lastIndexOf(' ');
        if (lastSpace > maxLength / 2) {
            trimmed = trimmed.substring(0, lastSpace).trim();
        }
        return trimmed;
    }
}
