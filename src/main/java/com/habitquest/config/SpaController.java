package com.habitquest.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** React Router owns these URLs: the browser asks the server, the server answers with the React app. */
@Controller
public class SpaController {

    @GetMapping({"/", "/login", "/register", "/dashboard", "/library", "/library/**",
                 "/arena", "/arena/**", "/feed", "/profile", "/achievements", "/inventory", "/admin"})
    public String index() {
        return "forward:/index.html";
    }
}
