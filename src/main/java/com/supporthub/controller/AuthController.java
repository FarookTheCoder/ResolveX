
package com.supporthub.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    // Display the login page
    @GetMapping("/login")
    public String showLoginPage() {
        return "login";
    }
}
