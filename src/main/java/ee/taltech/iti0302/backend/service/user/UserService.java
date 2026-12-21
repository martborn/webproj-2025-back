package ee.taltech.iti0302.backend.service.user;


import ee.taltech.iti0302.backend.dto.user.LoginRequestDto;
import ee.taltech.iti0302.backend.dto.user.LoginResponseDto;
import ee.taltech.iti0302.backend.dto.user.UserDto;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.entity.enums.UserRole;
import ee.taltech.iti0302.backend.exception.ApplicationException;
import ee.taltech.iti0302.backend.mapper.user.UserMapper;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository repo;
    private final UserMapper mapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SecretKey key;

    private static final String USER_NOT_FOUND_MESSAGE = "User not found";

    @Transactional
    public UserDto create(UserDto dto) {
        if (repo.existsByUsername(dto.getUsername())) {
            throw new ApplicationException("Username already exists", 409);
        }
        if (repo.existsByEmail(dto.getEmail())) {
            throw new ApplicationException("Email already exists", 409);
        }

        User entity = mapper.toEntity(dto);
        entity.setRole(UserRole.USER);

        entity.setPassword(passwordEncoder.encode(dto.getPassword()));
        entity.setAccountNumber(generateAccountNumber());
        if (entity.getAccount() == null) {
            entity.setAccount(java.math.BigDecimal.ZERO);
        }

        User saved = repo.save(entity);
        return mapper.toDto(saved);
    }

    private String generateAccountNumber() {
        return "EE" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    public UserDto getById(Long id) {
        return mapper.toDto(repo.findById(id)
                .orElseThrow(() -> new ApplicationException(USER_NOT_FOUND_MESSAGE, 404)));
    }

    public UserDto getByUsername(String username) {
        return mapper.toDto(repo.findByUsername(username)
                .orElseThrow(() -> new ApplicationException(USER_NOT_FOUND_MESSAGE, 404)));
    }

    public List<UserDto> getAll() {
        return mapper.toDto(repo.findAll());
    }

    public LoginResponseDto login(LoginRequestDto request) throws ApplicationException {
        User user = repo.findByUsername(request.getUsername())
                .orElseThrow(() -> new ApplicationException(USER_NOT_FOUND_MESSAGE, 404));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("Incorrect password");
            throw new ApplicationException("Wrong password", 400);
        }

        String token = generateToken(user);

        LoginResponseDto dto = new LoginResponseDto();
        dto.setToken(token);
        return dto;
    }

    private String generateToken(User user) {
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("userId", user.getId())
                .claim("userRole", user.getRole().name())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24)) // 24h
                .signWith(key)
                .compact();
    }

}
