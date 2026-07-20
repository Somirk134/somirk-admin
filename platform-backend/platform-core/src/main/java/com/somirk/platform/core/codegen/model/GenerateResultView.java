package com.somirk.platform.core.codegen.model;

import java.util.List;

public record GenerateResultView(List<String> files, List<ScaffoldChecklistItem> checklist, String message) {
}
