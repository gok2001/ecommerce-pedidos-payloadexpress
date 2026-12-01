package com.payloadexpress_ecommerce.api;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.*;
import com.payloadexpress_ecommerce.api.dto.*;
import com.payloadexpress_ecommerce.servico.AuthService;
import com.payloadexpress_ecommerce.security.Acesso;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service; private final AuthenticationManager manager;
    private final Acesso acesso; private final HttpSessionCsrfTokenRepository csrf;
    public AuthController(AuthService service,AuthenticationManager manager,Acesso acesso,HttpSessionCsrfTokenRepository csrf) {
        this.service=service; this.manager=manager; this.acesso=acesso; this.csrf=csrf;
    }
    @GetMapping("/csrf") public java.util.Map<String,String> csrf(CsrfToken token) { return java.util.Map.of("token",token.getToken(),"headerName",token.getHeaderName()); }
    @PostMapping("/login") public UsuarioResponse login(@Valid @RequestBody AuthRequest data,HttpServletRequest req,HttpServletResponse res) {
        autenticar(data.email(),data.senha(),req,res); return UsuarioResponse.de(acesso.usuario());
    }
    @PostMapping("/register") public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegisterRequest data,HttpServletRequest req,HttpServletResponse res) {
        UsuarioResponse user=service.registrar(data); autenticar(user.email(),data.senha(),req,res);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }
    @GetMapping("/me") public UsuarioResponse me() { return UsuarioResponse.de(acesso.usuario()); }
    @PostMapping("/logout") public ResponseEntity<Void> logout(HttpServletRequest req,HttpServletResponse res) {
        if(req.getSession(false)!=null) req.getSession(false).invalidate();
        SecurityContextHolder.clearContext();
        var cookie=new jakarta.servlet.http.Cookie("JSESSIONID",""); cookie.setHttpOnly(true); cookie.setPath("/"); cookie.setMaxAge(0); cookie.setSecure(req.isSecure()); res.addCookie(cookie);
        return ResponseEntity.noContent().build();
    }
    private void autenticar(String email,String senha,HttpServletRequest req,HttpServletResponse res) {
        var auth=manager.authenticate(new UsernamePasswordAuthenticationToken(email.trim().toLowerCase(java.util.Locale.ROOT),senha));
        if(req.getSession(false)!=null) req.changeSessionId();
        var context=SecurityContextHolder.createEmptyContext(); context.setAuthentication(auth); SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context,req,res);
        csrf.saveToken(null,req,res);
    }
}
