package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginWebController {

    @GetMapping("/web/login")
    public String loginPage() {
        return "login";
    }


    @GetMapping("/web/home")
    public String home() {
        return "home";
    }
}
