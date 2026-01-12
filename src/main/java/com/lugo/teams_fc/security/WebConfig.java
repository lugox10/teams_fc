package com.lugo.teams_fc.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Obtener la ruta absoluta del directorio 'uploads' en el directorio actual
        String currentDir = System.getProperty("user.dir");
        Path uploadDir = Paths.get(currentDir, "uploads");
        String uploadPath = uploadDir.toFile().getAbsolutePath();

        System.out.println("📁 Configurando recursos estáticos desde: " + uploadPath);

        // Mapear /uploads/** a file:[ruta_absoluta]/uploads/
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath + "/")
                .addResourceLocations("/uploads/qr/**");


        // También servir recursos desde classpath por si acaso
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/");
    }
}