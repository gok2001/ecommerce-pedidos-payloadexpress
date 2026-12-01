package com.payloadexpress_ecommerce.security;
import java.util.List;
import java.time.Instant;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payloadexpress_ecommerce.api.dto.ErroResponse;
import com.payloadexpress_ecommerce.repositorio.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.*;
import org.springframework.security.web.csrf.*;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService userDetailsService(UsuarioRepository usuarios) {
        return email -> usuarios.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))
            .map(u -> User.withUsername(u.getId()).password(u.getSenhaHash()).roles(u.getPerfil()).disabled(!u.isAtivo()).build())
            .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));
    }
    @Bean AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        var provider=new DaoAuthenticationProvider(users); provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
    @Bean HttpSessionCsrfTokenRepository csrfRepository() { return new HttpSessionCsrfTokenRepository(); }
    @Bean SecurityFilterChain security(HttpSecurity http, ObjectMapper mapper, UsuarioRepository usuarios,
            HttpSessionCsrfTokenRepository csrf, @Value("${app.frontend-origins}") String origins) throws Exception {
        var cors=new CorsConfiguration(); cors.setAllowedOrigins(java.util.Arrays.stream(origins.split(",")).map(String::trim).filter(o -> !o.isBlank()).toList());
        cors.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type","X-CSRF-TOKEN","Idempotency-Key")); cors.setAllowCredentials(true);
        var source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**",cors);
        http.cors(c -> c.configurationSource(source))
            .csrf(c -> c.csrfTokenRepository(csrf).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET,"/api/v1/produtos/**","/api/v1/categorias","/api/v1/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/v1/auth/login","/api/v1/auth/register").permitAll()
                .requestMatchers("/api/v1/auth/**").authenticated()
                .requestMatchers(HttpMethod.POST,"/api/v1/pedidos").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.GET,"/api/v1/pedidos/meus","/api/v1/pedidos/*","/api/v1/clientes/*").authenticated()
                .requestMatchers(HttpMethod.PUT,"/api/v1/clientes/*").authenticated()
                .requestMatchers("/api/v1/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req,res,ex) -> erro(mapper,req,res,401,"Unauthorized","Autenticação necessária."))
                .accessDeniedHandler((req,res,ex) -> {
                    var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                    boolean anonimo=auth==null || !auth.isAuthenticated() || new org.springframework.security.authentication.AuthenticationTrustResolverImpl().isAnonymous(auth);
                    boolean publico=req.getRequestURI().equals("/api/v1/auth/login") || req.getRequestURI().equals("/api/v1/auth/register");
                    if(anonimo && !publico) erro(mapper,req,res,401,"Unauthorized","Autenticação necessária.");
                    else erro(mapper,req,res,403,"Forbidden",ex instanceof org.springframework.security.web.csrf.CsrfException ? "Token CSRF inválido. Tente novamente." : "Acesso não permitido.");
                }))
            .logout(l -> l.disable()).requestCache(c -> c.disable());
        http.addFilterAfter(new OncePerRequestFilter() {
            @Override protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest req,
                    jakarta.servlet.http.HttpServletResponse res, jakarta.servlet.FilterChain chain)
                    throws java.io.IOException, jakarta.servlet.ServletException {
                var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                if(auth!=null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")) {
                    var usuario=usuarios.findById(auth.getName()).filter(u -> u.isAtivo());
                    if(usuario.isEmpty()) {
                        if(req.getSession(false)!=null) req.getSession(false).invalidate();
                        org.springframework.security.core.context.SecurityContextHolder.clearContext();
                        erro(mapper,req,res,401,"Unauthorized","Sessão inválida ou conta inativa."); return;
                    }
                    // Identity is immutable; permissions are read from the database on every request.
                    var context=org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(usuario.get().getId(),null,
                        List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_"+usuario.get().getPerfil()))));
                    org.springframework.security.core.context.SecurityContextHolder.setContext(context);
                }
                if(req.getContentLengthLong()>65536) { erro(mapper,req,res,413,"Payload Too Large","Corpo excede 64 KiB."); return; }
                String tipo=req.getContentType()==null ? "" : req.getContentType().split(";",2)[0].trim().toLowerCase(java.util.Locale.ROOT);
                if(tipo.equals("application/json") || (tipo.startsWith("application/") && tipo.endsWith("+json"))) {
                    byte[] body=req.getInputStream().readNBytes(65537);
                    if(body.length>65536) { erro(mapper,req,res,413,"Payload Too Large","Corpo excede 64 KiB."); return; }
                    var wrapped=new jakarta.servlet.http.HttpServletRequestWrapper(req) {
                        @Override public jakarta.servlet.ServletInputStream getInputStream() {
                            var input=new java.io.ByteArrayInputStream(body);
                            return new jakarta.servlet.ServletInputStream() {
                                public int read() { return input.read(); }
                                public boolean isFinished() { return input.available()==0; }
                                public boolean isReady() { return true; }
                                public void setReadListener(jakarta.servlet.ReadListener listener) { throw new UnsupportedOperationException(); }
                            };
                        }
                        @Override public java.io.BufferedReader getReader() {
                            return new java.io.BufferedReader(new java.io.InputStreamReader(getInputStream(),java.nio.charset.StandardCharsets.UTF_8));
                        }
                    };
                    chain.doFilter(wrapped,res); return;
                }
                chain.doFilter(req,res);
            }
        },SecurityContextHolderFilter.class);
        return http.build();
    }
    private static void erro(ObjectMapper mapper,jakarta.servlet.http.HttpServletRequest req,
            jakarta.servlet.http.HttpServletResponse res,int status,String error,String message) throws java.io.IOException {
        res.setStatus(status); res.setContentType("application/json"); res.setCharacterEncoding("UTF-8");
        mapper.writeValue(res.getWriter(),new ErroResponse(Instant.now(),status,error,message,req.getRequestURI()));
    }
}
