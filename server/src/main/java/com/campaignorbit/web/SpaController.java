package com.campaignorbit.web;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {
    @GetMapping(value = {
            "/", "/home", "/login", "/auth/callback",
            "/campaigns", "/campaigns/{id}", "/leads", "/leads/{id}",
            "/notifications", "/settings", "/settings/{tab}", "/reset-password"
    })
    String index() {
        if (new ClassPathResource("static/index.html").exists()) {
            return "forward:/index.html";
        }
        return "forward:/api-only.html";
    }
}
