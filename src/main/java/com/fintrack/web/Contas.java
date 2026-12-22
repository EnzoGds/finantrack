package com.fintrack.web;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class Contas {
    private final JdbcTemplate db;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

    public Contas(JdbcTemplate db) {
        this.db = db;
    }

    @Bean
    UserDetailsService usuarios() {
        return nome -> db.query("SELECT senha FROM contas WHERE usuario=?",
                (rs, i) -> User.withUsername(nome).password("{bcrypt}" + rs.getString(1))
                        .roles("USER").build(), nome)
                .stream().findFirst().orElseThrow(() -> new UsernameNotFoundException("Conta inválida"));
    }

    @Bean
    SecurityFilterChain acesso(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/entrar.html", "/style.css", "/csrf", "/cadastro", "/error").permitAll()
                .anyRequest().authenticated())
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        request -> request.getServletPath().startsWith("/api/")))
                .formLogin(login -> login.loginPage("/entrar.html").loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true).failureUrl("/entrar.html?erro").permitAll())
                .logout(l -> l.logoutSuccessUrl("/entrar.html")).build();
    }

    @GetMapping("/csrf")
    @ResponseBody
    public Map<String,String> token(CsrfToken token) {
        return Map.of("token", token.getToken());
    }

    @PostMapping("/cadastro")
    public String cadastrar(@RequestParam String username, @RequestParam String password) {
        if (!username.matches("[a-zA-Z0-9_.-]{3,40}") || password.isBlank() ||
                password.length() < 10 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return "redirect:/entrar.html?invalido";
        }
        try {
            db.update("INSERT INTO contas(usuario,senha) VALUES (?,?)", username, encoder.encode(password));
        } catch (DuplicateKeyException ex) {
            return "redirect:/entrar.html?ocupado";
        }
        return "redirect:/entrar.html?criada";
    }
}
