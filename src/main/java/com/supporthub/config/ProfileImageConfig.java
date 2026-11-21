
package com.supporthub.config;

import java.nio.file.Paths;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ProfileImageConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        // Get the absolute path of the profile photo upload directory.
        String profileUploadPath = Paths.get("uploads/profiles")
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        // Serve uploaded profile photos through the browser.
        registry.addResourceHandler("/uploads/profiles/**")
                .addResourceLocations(profileUploadPath);


        // Get the absolute path of the background image upload directory.
        String backgroundUploadPath = Paths.get("uploads/backgrounds")
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        // Serve uploaded background images through the browser.
        registry.addResourceHandler("/uploads/backgrounds/**")
                .addResourceLocations(backgroundUploadPath);
    }
}
