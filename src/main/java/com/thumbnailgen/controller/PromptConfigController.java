package com.thumbnailgen.controller;

import com.thumbnailgen.dto.CommonWordsResponse;
import com.thumbnailgen.dto.ContextWordsResponse;
import com.thumbnailgen.dto.FallbackTitleResponse;
import com.thumbnailgen.dto.FallbackVariantTailResponse;
import com.thumbnailgen.dto.HookWordsResponse;
import com.thumbnailgen.dto.MaxKeywordLengthResponse;
import com.thumbnailgen.dto.MaxTitleLengthResponse;
import com.thumbnailgen.dto.MaxVariantCountResponse;
import com.thumbnailgen.dto.MinVariantCountResponse;
import com.thumbnailgen.service.PromptEnhancerService;
import com.thumbnailgen.service.TitleValidator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only vocabulary and limits the prompt enhancer uses to build titles and variants.
 */
@RestController
@RequestMapping("/api")
public class PromptConfigController {

    private final PromptEnhancerService promptEnhancerService;

    public PromptConfigController(PromptEnhancerService promptEnhancerService) {
        this.promptEnhancerService = promptEnhancerService;
    }

    /** Hook words prefixed onto generated titles. */
    @GetMapping("/hook-words")
    public HookWordsResponse hookWords() {
        return new HookWordsResponse(promptEnhancerService.getHookWords());
    }

    /** Stop-words skipped when choosing a title keyword. */
    @GetMapping("/common-words")
    public CommonWordsResponse commonWords() {
        return new CommonWordsResponse(promptEnhancerService.getCommonWords());
    }

    /** Context words used when a title has no distinctive keyword. */
    @GetMapping("/context-words")
    public ContextWordsResponse contextWords() {
        return new ContextWordsResponse(promptEnhancerService.getContextWords());
    }

    /** Title used when a source title is blank. */
    @GetMapping("/fallback-title")
    public FallbackTitleResponse fallbackTitle() {
        return new FallbackTitleResponse(PromptEnhancerService.FALLBACK_TITLE);
    }

    /** Variant tail used when a source title is blank. */
    @GetMapping("/fallback-variant-tail")
    public FallbackVariantTailResponse fallbackVariantTail() {
        return new FallbackVariantTailResponse(PromptEnhancerService.FALLBACK_VARIANT_TAIL);
    }

    /** Characters kept from a title keyword when building overlay variants. */
    @GetMapping("/max-keyword-length")
    public MaxKeywordLengthResponse maxKeywordLength() {
        return new MaxKeywordLengthResponse(PromptEnhancerService.MAX_KEYWORD_LENGTH);
    }

    /** Hard title length cap used by title validation. */
    @GetMapping("/max-title-length")
    public MaxTitleLengthResponse maxTitleLength() {
        return new MaxTitleLengthResponse(TitleValidator.MAX_LENGTH);
    }

    /** Largest number of A/B title variants. */
    @GetMapping("/max-variant-count")
    public MaxVariantCountResponse maxVariantCount() {
        return new MaxVariantCountResponse(PromptEnhancerService.MAX_VARIANT_COUNT);
    }

    /** Smallest number of A/B title variants. */
    @GetMapping("/min-variant-count")
    public MinVariantCountResponse minVariantCount() {
        return new MinVariantCountResponse(PromptEnhancerService.MIN_VARIANT_COUNT);
    }
}
