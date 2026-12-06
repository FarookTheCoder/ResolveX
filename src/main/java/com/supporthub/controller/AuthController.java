
package com.supporthub.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    // Send the application root through the authenticated dashboard route.
    @GetMapping("/")
    public String showHomePage() {
        return "redirect:/dashboard";
    }

    // Display the login page
    @GetMapping("/login")
    public String showLoginPage() {
        return "login";
    }
}
