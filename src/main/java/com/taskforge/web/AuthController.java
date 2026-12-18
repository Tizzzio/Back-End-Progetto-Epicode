package com.taskforge.web;
import com.taskforge.domain.*;
import com.taskforge.repository.UserRepository;
import com.taskforge.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
    private final UserRepository users; private final PasswordEncoder encoder; private final AuthenticationManager auth; private final JwtService jwt;
    public record Register(@Email @NotBlank @Size(max=254) String email,
                           @NotBlank @Size(min=8,max=72) String password,
                           @NotBlank @Size(max=100) String firstName,
                           @NotBlank @Size(max=100) String lastName){}
    public record Login(@Email @NotBlank String email,@NotBlank String password){}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> register(@Valid @RequestBody Register request){
        if(users.existsByEmailIgnoreCase(request.email())) throw new IllegalArgumentException("Email already registered");
        User user=users.save(new User(request.email().toLowerCase(),encoder.encode(request.password()),request.firstName(),request.lastName(),Role.MEMBER));
        return token(user);
    }
    @PostMapping("/login") public Map<String,Object> login(@Valid @RequestBody Login request){auth.authenticate(new UsernamePasswordAuthenticationToken(request.email(),request.password())); return token(users.findByEmailIgnoreCase(request.email()).orElseThrow());}
    private Map<String,Object> token(User user){var principal=org.springframework.security.core.userdetails.User.withUsername(user.getEmail()).password(user.getPasswordHash()).roles(user.getRole().name()).build(); return Map.of("token",jwt.generate(principal),"user",Map.of("id",user.getId(),"email",user.getEmail(),"role",user.getRole()));}
}
