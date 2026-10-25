package com.custommarket.backend.ai;

import com.custommarket.backend.dto.GenerateImageRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ImagePromptComposerTest {

    @Test
    void composesPrintArtworkPromptWithProductStyleAndPlacement() {
        GenerateImageRequest request = new GenerateImageRequest();
        request.setPrompt("a Goku-inspired anime hero");
        request.setProductName("Heavyweight cotton tee");
        request.setStyle("anime");
        request.setPlacement("front");
        request.setComposition("centered");
        request.setBackground("transparent");

        String prompt = ImagePromptComposer.compose(request);

        assertThat(prompt).contains("Standalone flat print artwork for a Heavyweight cotton tee front chest print");
        assertThat(prompt).contains("Subject: a Goku-inspired anime hero");
        assertThat(prompt).contains("anime-inspired graphic illustration");
        assertThat(prompt).contains("plain transparent background if the model supports alpha");
        assertThat(prompt).contains("no t-shirt, no clothing, no apparel mockup");
        assertThat(prompt).contains("no mannequin, no person and no camera");
    }

    @Test
    void fallsBackForUnknownOptionsWithoutFailing() {
        GenerateImageRequest request = new GenerateImageRequest();
        request.setPrompt("geometric fox");
        request.setStyle("not-a-style");
        request.setPlacement("elbow");
        request.setComposition("diagonal");
        request.setBackground("plaid");

        String prompt = ImagePromptComposer.compose(request);

        assertThat(prompt).contains("polished graphic-design illustration");
        assertThat(prompt).contains("front chest print");
        assertThat(prompt).contains("centered and balanced");
        assertThat(prompt).contains("flat pure-white background");
    }

    @Test
    void truncatesLongPromptWithoutLosingTheStandaloneRules() {
        GenerateImageRequest request = new GenerateImageRequest();
        request.setPrompt("word ".repeat(120));
        request.setStyle("streetwear");

        String prompt = ImagePromptComposer.compose(request);

        assertThat(prompt.length()).isLessThanOrEqualTo(ImagePromptComposer.MAX_COMPOSED_PROMPT_LENGTH);
        assertThat(prompt).contains("no product photograph, no paper, no frame");
        assertThat(prompt).endsWith("Crisp edges, strong contrast and print-ready detail.");
    }
}
