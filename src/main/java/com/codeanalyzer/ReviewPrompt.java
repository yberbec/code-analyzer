package com.codeanalyzer;

import java.util.List;

/** The prompt sent to Claude, plus the files that did not fit in the budget. */
public record ReviewPrompt(String text, List<String> omitted) {
}
