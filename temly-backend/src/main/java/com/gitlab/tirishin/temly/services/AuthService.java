package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.UserEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.exceptions.DuplicateResourceException;
import com.gitlab.tirishin.temly.exceptions.ErrorCode;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.dto.user.AuthResponse;
import com.gitlab.tirishin.temly.models.dto.user.AuthenticateUserRequest;
import com.gitlab.tirishin.temly.models.dto.user.CreateUserRequest;
import com.gitlab.tirishin.temly.models.dto.user.UserProfileResponse;
import com.gitlab.tirishin.temly.repo.UserRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;


    /**
     * Регистрация нового пользователя
     * */
    @Transactional
    public AuthResponse register(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException(USER_ALREADY_EXISTS,
                    "Email tried: " + normalizedEmail);
        }

        UserEntity user = UserEntity.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .build();
        UserEntity savedUser = userRepository.save(user);

        WorkspaceEntity personalWorkspace = WorkspaceEntity.builder()
                .name("Личное пространство")
                .isPersonal(true)
                .build();
        WorkspaceEntity savedWorkspace = workspaceRepository.save(personalWorkspace);

        WorkspaceMemberEntity membership = WorkspaceMemberEntity.builder()
                .workspace(savedWorkspace)
                .user(savedUser)
                .role(WorkspaceRole.OWNER)
                .build();
        workspaceMemberRepository.save(membership);

        String token = jwtService.generateToken(savedUser.getId(), savedUser.getEmail());
        return new AuthResponse(token, savedUser.getId(), savedUser.getEmail(), savedWorkspace.getId());
    }

    /**
     * Аутентификация в системе
     */
    public AuthResponse login(AuthenticateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        // Проверка логина и пароля через Spring Security.
        // Если данные некорректны: BadCredentialsException (401/400).
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        normalizedEmail,
                        request.password()
                )
        );

        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND,
                        "Email tried: " + normalizedEmail));

        Long defaultWorkspaceId = workspaceMemberRepository.findAllByUserId(user.getId())
                .stream()
                .findFirst()
                .map(member -> member.getWorkspace().getId())
                .orElse(null);


        String token = jwtService.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(token, user.getId(), user.getEmail(), defaultWorkspaceId);
    }

    /**
     * Получить данные профиля текущего пользователя
     */
    public UserProfileResponse getCurrentUserProfile(Long userId) {
        return userRepository.findById(userId)
                .map(UserProfileResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND,
                        "User not found with id: " + userId));
    }

}
