package com.notifyhub.template.service;

import java.util.Map;

public interface TemplateRenderer {

    RenderResult render(String template, Map<String, Object> variables);
}

