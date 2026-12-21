package ee.taltech.iti0302.backend.service.user;

import ee.taltech.iti0302.backend.dto.user.LoginRequestDto;
import ee.taltech.iti0302.backend.dto.user.LoginResponseDto;
import ee.taltech.iti0302.backend.dto.user.UserDto;
import ee.taltech.iti0302.backend.entity.enums.UserRole;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.exception.ApplicationException;
import ee.taltech.iti0302.backend.mapper.user.UserMapper;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository repo;
    @Mock UserMapper mapper;
    @Mock BCryptPasswordEncoder encoder;

    // jwt key needed (real object is fine)
    SecretKey key = new SecretKeySpec("01234567890123456789012345678901".getBytes(), "HmacSHA256");

    @InjectMocks UserService service;

    @Test
    void create_success_sets_role_user_encodes_password_generates_accountNumber_and_defaults_account() {
        UserDto in = new UserDto();
        in.setUsername("bob");
        in.setEmail("bob@x.ee");
        in.setPassword("password123");

        when(repo.existsByUsername("bob")).thenReturn(false);
        when(repo.existsByEmail("bob@x.ee")).thenReturn(false);

        User entity = new User();
        entity.setUsername("bob");
        entity.setEmail("bob@x.ee");
        entity.setPassword("password123");
        entity.setAccount(null); // important: should default to 0
        when(mapper.toEntity(any(UserDto.class))).thenReturn(entity);

        when(encoder.encode("password123")).thenReturn("ENC");

        when(repo.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        when(mapper.toDto(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            UserDto out = new UserDto();
            out.setId(u.getId());
            out.setUsername(u.getUsername());
            out.setEmail(u.getEmail());
            out.setRole(u.getRole());
            out.setAccount(u.getAccount());
            out.setAccountNumber(u.getAccountNumber());
            return out;
        });

        UserDto out = service.create(in);

        assertEquals(1L, out.getId());
        assertEquals(UserRole.USER, out.getRole());

        // password is WRITE_ONLY in DTO, so mapper may not include it — test entity passed to save
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repo).save(captor.capture());
        User saved = captor.getValue();

        assertEquals("ENC", saved.getPassword());
        assertNotNull(saved.getAccountNumber());
        assertTrue(saved.getAccountNumber().startsWith("EE"));
        assertEquals(new BigDecimal("0.00"), saved.getAccount().setScale(2));
    }

    @Test
    void create_username_exists_throws_409() {
        UserDto in = new UserDto();
        in.setUsername("bob");
        in.setEmail("bob@x.ee");
        in.setPassword("password123");

        when(repo.existsByUsername("bob")).thenReturn(true);

        ApplicationException ex = assertThrows(ApplicationException.class, () -> service.create(in));
        assertEquals(409, ex.getStatusCode());
    }

    @Test
    void create_email_exists_throws_409() {
        UserDto in = new UserDto();
        in.setUsername("bob");
        in.setEmail("bob@x.ee");
        in.setPassword("password123");

        when(repo.existsByUsername("bob")).thenReturn(false);
        when(repo.existsByEmail("bob@x.ee")).thenReturn(true);

        ApplicationException ex = assertThrows(ApplicationException.class, () -> service.create(in));
        assertEquals(409, ex.getStatusCode());
    }

    @Test
    void getAll_returns_list() {
        when(repo.findAll()).thenReturn(List.of(new User()));
        when(mapper.toDto(anyList())).thenReturn(List.of(new UserDto()));

        List<UserDto> out = service.getAll();
        assertEquals(1, out.size());
    }

    @Test
    void login_success_returns_token() throws Exception {
        User user = new User();
        user.setId(5L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);
        user.setPassword("HASH");

        when(repo.findByUsername("alice")).thenReturn(Optional.of(user));
        when(encoder.matches("pw", "HASH")).thenReturn(true);

        // service uses @InjectMocks, but key is not injected automatically here.
        // easiest: construct service manually for login tests
        UserService s = new UserService(repo, mapper, encoder, key);

        LoginResponseDto resp = s.login(new LoginRequestDto() {{
            setUsername("alice");
            setPassword("pw");
        }});

        assertNotNull(resp.getToken());
        assertFalse(resp.getToken().isBlank());
    }

    @Test
    void login_wrong_password_throws_400() {
        User user = new User();
        user.setId(5L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);
        user.setPassword("HASH");

        when(repo.findByUsername("alice")).thenReturn(Optional.of(user));
        when(encoder.matches("bad", "HASH")).thenReturn(false);

        UserService s = new UserService(repo, mapper, encoder, key);

        ApplicationException ex = assertThrows(ApplicationException.class,
                () -> s.login(new LoginRequestDto() {{
                    setUsername("alice");
                    setPassword("bad");
                }}));

        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void login_user_not_found_throws_404() {
        when(repo.findByUsername("missing")).thenReturn(Optional.empty());

        UserService s = new UserService(repo, mapper, encoder, key);

        ApplicationException ex = assertThrows(ApplicationException.class,
                () -> s.login(new LoginRequestDto() {{
                    setUsername("missing");
                    setPassword("pw");
                }}));

        assertEquals(404, ex.getStatusCode());
    }
}
