package com.lugo.teams_fc.infrastructure.controller.thymeleaf.auth;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@RequestMapping ("/web/login")
@Controller
public class LoginWebController {

    @GetMapping
    public String loginPage() {
        return "auth/login";
    }
}