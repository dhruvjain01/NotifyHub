package com.notifyhub.template.service;

import com.notifyhub.common.exception.InvalidTemplateVarsException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PlaceholderTemplateRenderer implements TemplateRenderer {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{(\\w+)\\}\\}");

    @Override
    public RenderResult render(String template, Map<String, Object> variables) {
        if (template == null || template.isEmpty()) {
            return new RenderResult(template == null ? "" : template);
        }

        Map<String, Object> vars = variables != null ? variables : Map.of();

        // Step 1: Extract all placeholder names from the template
        Set<String> placeholderNames = new HashSet<>();
        Matcher extractor = PLACEHOLDER_PATTERN.matcher(template);
        while (extractor.find()) {
            placeholderNames.add(extractor.group(1));
        }

        // Step 2: Check that all placeholders have a corresponding key in the variables map
        List<String> missingVariables = new ArrayList<>();
        for (String placeholder : placeholderNames) {
            if (!vars.containsKey(placeholder)) {
                missingVariables.add(placeholder);
            }
        }

        // Step 3: If any placeholder key is missing → throw InvalidTemplateVarsException
        if (!missingVariables.isEmpty()) {
            missingVariables.sort(String::compareTo);
            String message = "Template contains placeholders without corresponding values: " + missingVariables;
            throw new InvalidTemplateVarsException(message, missingVariables);
        }

        // Step 4 & 5 & 6: Replace all {{variable}} with the toString() of the value
        // Null or empty string values render as empty string
        StringBuffer result = new StringBuffer();
        Matcher replacer = PLACEHOLDER_PATTERN.matcher(template);
        while (replacer.find()) {
            String varName = replacer.group(1);
            Object value = vars.get(varName);
            String replacement = (value == null || "".equals(value.toString())) ? "" : value.toString();
            replacer.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        replacer.appendTail(result);

        return new RenderResult(result.toString());
    }
}

