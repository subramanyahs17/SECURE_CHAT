package com.securechat.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller routing root URL '/' to login page.
 */
@Controller
public class WebViewController {

    @GetMapping("/")
    public String index() {
        return "redirect:/login.html";
    }
}
