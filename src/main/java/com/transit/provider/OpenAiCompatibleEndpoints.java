package com.transit.provider;

import java.net.URI;

public final class OpenAiCompatibleEndpoints {
    private OpenAiCompatibleEndpoints() {}

    public static String resolve(String base, String resource, boolean deepseek) {
        String root = base == null ? "" : base.replaceAll("/+$", "");
        for (String endpoint : new String[]{"/models", "/chat/completions"}) {
            if (root.endsWith(endpoint)) return root.substring(0, root.length() - endpoint.length()) + resource;
        }
        boolean versioned = root.matches("(?i).*/v\\d+(?:/openai)?$");
        boolean bareApi = deepseek || "api.deepseek.com".equalsIgnoreCase(URI.create(root).getHost());
        return root + (versioned || bareApi ? "" : "/v1") + resource;
    }
}
